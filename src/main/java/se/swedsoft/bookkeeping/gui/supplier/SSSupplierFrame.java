package se.swedsoft.bookkeeping.gui.supplier;


import se.swedsoft.bookkeeping.data.SSSupplier;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSPurchaseContext;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.supplier.panel.SSSupplierSearchPanel;
import se.swedsoft.bookkeeping.gui.supplier.util.SSSupplierTableModel;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSMenuButton;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSProgressDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.filechooser.SSExcelFileChooser;
import se.swedsoft.bookkeeping.gui.util.filechooser.SSXMLFileChooser;
import se.swedsoft.bookkeeping.gui.util.frame.SSDefaultTableFrame;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.importexport.excel.SSSupplierExporter;
import se.swedsoft.bookkeeping.importexport.excel.SSSupplierImporter;
import se.swedsoft.bookkeeping.importexport.util.SSExportException;
import se.swedsoft.bookkeeping.importexport.util.SSImportException;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.print.dialog.SSPeriodSelectionDialog;
import se.swedsoft.bookkeeping.print.report.SSSupplierListPrinter;
import se.swedsoft.bookkeeping.print.report.SSSupplierRevenuePrinter;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:47:21
 */
public class SSSupplierFrame extends SSDefaultTableFrame {

    private static SSSupplierFrame cInstance;

    /**
     *
     * @param pMainFrame
     * @param pWidth
     * @param pHeight
     */
    public static void showFrame(SSMainFrame pMainFrame, int pWidth, int pHeight) {
        if (cInstance == null || SSSupplierFrame.cInstance.isClosed()) {
            cInstance = new SSSupplierFrame(pMainFrame, pWidth, pHeight);
        }
        SSSupplierFrame.cInstance.setVisible(true);
        SSSupplierFrame.cInstance.deIconize();
    }

    /**
     *
     * @return The SSNewCompanyFrame
     */
    public static SSSupplierFrame getInstance() {
        return cInstance;
    }

    private SSTable iTable;

    private SSSupplierTableModel iModel;

    private SSSupplierSearchPanel iSearchPanel;

    /**
     * Constructor.
     *
     * @param pMainFrame The main frame.
     * @param width     The width of the frame.
     * @param height    The height of the frame.
     */
    private SSSupplierFrame(SSMainFrame pMainFrame, int width, int height) {
        super(pMainFrame, SSBundle.getBundle().getString("supplierframe.title"), width,
                height);
    }

    /**
     * This method should return a toolbar if the sub-class wants one.
     * Otherwise, it may return null.
     *
     * @return A JToolBar or null.
     */
    @Override
    public JToolBar getToolBar() {
        JToolBar iToolBar = new JToolBar();

        // New
        // ***************************
        SSButton iButton = new SSButton("ICON_NEWITEM", "supplierframe.newbutton",
                e -> SSSupplierDialog.newDialog(getMainFrame(), iModel));

        iToolBar.add(iButton);

        // Edit
        // ***************************
        iButton = new SSButton("ICON_EDITITEM", "supplierframe.editbutton",
                e -> {

                        SSSupplier iSelected = iModel.getSelectedRow(iTable);
                        String iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplier(iSelected);
                        }
                        if (iSelected != null) {
                            SSSupplierDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(), "supplierframe.suppliergone",
                                    iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Copy
        // ***************************
        iButton = new SSButton("ICON_COPYITEM", "supplierframe.copybutton",
                e -> {

                        SSSupplier iSelected = iModel.getSelectedRow(iTable);
                        String iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplier(iSelected);
                        }
                        if (iSelected != null) {
                            SSSupplierDialog.copyDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(), "supplierframe.suppliergone",
                                    iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Delete
        // ***************************
        iButton = new SSButton("ICON_DELETEITEM", "supplierframe.deletebutton",
                e -> {

                        int[] selected = iTable.getSelectedRows();
                        List<SSSupplier> toDelete = iModel.getObjects(selected);

                        deleteSelectedSuppliers(toDelete);

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Importera
        // ***************************
        SSMenuButton iButton2 = new SSMenuButton("ICON_IMPORT", "supplierframe.importbutton");

        iButton2.add("supplierframe.import.excel",
                e -> {

                        SSExcelFileChooser iFilechooser = SSExcelFileChooser.getInstance();

                        if (iFilechooser.showOpenDialog(getMainFrame())
                                == JFileChooser.APPROVE_OPTION) {
                            SSSupplierImporter iImporter = new SSSupplierImporter(
                                    iFilechooser.getSelectedFile());

                            try {
                                iImporter.Import();

                            } catch (IOException ex) {
                                SSErrorDialog.showDialog(getMainFrame(), "",
                                        ex.getLocalizedMessage());
                            } catch (SSImportException ex) {
                                SSErrorDialog.showDialog(getMainFrame(), "",
                                        ex.getLocalizedMessage());
                            }
                            iModel.fireTableDataChanged();
                        }

                    });
        iButton2.add("supplierframe.import.xml",
                e -> {

                        SSXMLFileChooser iFilechooser = SSXMLFileChooser.getInstance();

                        iFilechooser.setSelectedFile(new File("Leverantörslista.xml"));

                        if (iFilechooser.showOpenDialog(getMainFrame())
                                == JFileChooser.APPROVE_OPTION) {
                            SSSupplierImporter iImporter = new SSSupplierImporter(
                                    iFilechooser.getSelectedFile());

                            try {
                                iImporter.doImport();
                            } catch (SSImportException ex) {
                                SSErrorDialog.showDialog(getMainFrame(), "",
                                        ex.getLocalizedMessage());
                            }
                            iModel.fireTableDataChanged();
                        }

                    });
        iToolBar.add(iButton2);
        // Exportera
        // ***************************
        iButton2 = new SSMenuButton("ICON_EXPORT", "supplierframe.exportbutton");
        iButton2.add("supplierframe.export.excel",
                e -> {

                        SSExcelFileChooser iFilechooser = SSExcelFileChooser.getInstance();
                        List<SSSupplier> iItems = selectSuppliersToExport();

                        if (iItems == null) {
                            return;
                        }

                        iFilechooser.setSelectedFile(new File("Leverantörslista.xlsx"));

                        if (iFilechooser.showSaveDialog(getMainFrame())
                                == JFileChooser.APPROVE_OPTION) {

                            try {
                                SSSupplierExporter iExporter = new SSSupplierExporter(
                                        iFilechooser.getSelectedFile(), iItems);

                                iExporter.export();
                            } catch (IOException ex) {
                                SSErrorDialog.showDialog(getMainFrame(), "",
                                        ex.getLocalizedMessage());
                            } catch (SSExportException ex) {
                                SSErrorDialog.showDialog(getMainFrame(), "",
                                        ex.getLocalizedMessage());
                            }
                        }

                    });
        iButton2.add("supplierframe.export.xml",
                e -> {

                        List<SSSupplier> iItems = selectSuppliersToExport();

                        if (iItems == null || iItems.isEmpty()) {
                            return;
                        }

                        SSXMLFileChooser iFilechooser = SSXMLFileChooser.getInstance();

                        iFilechooser.setSelectedFile(new File("Leverantörslista.xml"));

                        if (iFilechooser.showSaveDialog(getMainFrame())
                                == JFileChooser.APPROVE_OPTION) {
                            new SSSupplierExporter(iFilechooser.getSelectedFile(), iItems).doXMLExport();
                        }

                    });
        iToolBar.add(iButton2);
        iToolBar.addSeparator();
        // Print
        // ***************************
        iButton2 = new SSMenuButton("ICON_PRINT", "supplierframe.printbutton");

        iButton2.add("supplierframe.print.supplierrevenue", e -> SupplierRevenueReport());
        iButton2.add("supplierframe.print.supplierlist", e -> SupplierListReport());
        iToolBar.add(iButton2);

        return iToolBar;
    }

    /**
     * Asks whether all or only selected suppliers should be exported.
     *
     * @return the suppliers to export, or null if the user cancelled
     */
    private List<SSSupplier> selectSuppliersToExport() {
        List<SSSupplier> iSelected = iModel.getSelectedRows(iTable);

        if (iSelected == null) {
            return Repositories.suppliers().findAll();
        }
        int select = SSQueryDialog.showDialog(getMainFrame(),
                JOptionPane.YES_NO_CANCEL_OPTION, getTitle(),
                SSBundle.getBundle().getString("supplierframe.import.allorselected"));

        switch (select) {
        case JOptionPane.YES_OPTION:
            return getSuppliers(iSelected);

        case JOptionPane.NO_OPTION:
            return Repositories.suppliers().findAll();

        default:
            return null;
        }
    }

    /**
     * This method should return the main content for the frame.
     * Such as an object table.
     *
     * @return The main content for this frame.
     */
    @Override
    public JComponent getMainContent() {
        iModel = new SSSupplierTableModel();
        iModel.addColumn(SSSupplierTableModel.COLUMN_NUMBER);
        iModel.addColumn(SSSupplierTableModel.COLUMN_NAME);
        iModel.addColumn(SSSupplierTableModel.COLUMN_PHONE);
        iModel.addColumn(SSSupplierTableModel.COLUMN_OUR_CUSTOMER_NR);
        iModel.addColumn(SSSupplierTableModel.COLUMN_YOUR_CONTACT);
        iModel.addColumn(SSSupplierTableModel.COLUMN_SUPPLIERDEBT);

        iTable = new SSTable();

        iModel.setupTable(iTable);

        iTable.addDblClickListener(
                e -> {

                        SSSupplier iSelected = iModel.getSelectedRow(iTable);
                        String iNumber;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplier(iSelected);
                        } else {
                            return;
                        }
                        if (iSelected != null) {
                            SSSupplierDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(), "supplierframe.suppliergone",
                                    iNumber);
                        }

                    });
        iSearchPanel = new SSSupplierSearchPanel(iModel);

        JPanel iPanel = new JPanel();

        iPanel.setLayout(new BorderLayout());
        iPanel.add(iSearchPanel, BorderLayout.NORTH);
        iPanel.add(new JScrollPane(iTable), BorderLayout.CENTER);
        iPanel.setBorder(BorderFactory.createEmptyBorder(2, 2, 4, 2));

        return iPanel;
    }

    /**
     * This method should return the status bar content, if any.
     *
     * @return The content for the status bar or null if none is wanted.
     */
    @Override
    public JComponent getStatusBar() {
        return null;
    }

    /**
     * Indicates whether this frame is a company data related frame.
     *
     * @return A boolean value.
     */
    @Override
    public boolean isCompanyFrame() {
        return true;
    }

    /**
     * Indicates whether this frame is a year data related frame.
     *
     * @return A boolean value.
     */
    @Override
    public boolean isYearDataFrame() {
        return false;
    }

    /**
     *
     * @param delete
     */
    private void deleteSelectedSuppliers(List<SSSupplier> delete) {
        if (delete.isEmpty()) {
            return;
        }

        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(), "supplierframe.delete");
        int iResponce = iDialog.getResponce();

        if (iResponce == JOptionPane.YES_OPTION) {
            for (SSSupplier iSupplier : delete) {
                Repositories.suppliers().delete(iSupplier);
            }
        }
    }

    private void SupplierRevenueReport() {
        List<SSSupplier> iSuppliers;

        if (iTable.getSelectedRowCount() > 0) {

            int iOption = SSQueryDialog.showDialog(getMainFrame(),
                    JOptionPane.YES_NO_CANCEL_OPTION, "supplierframe.printallorselected");

            switch (iOption) {
            case JOptionPane.YES_OPTION:
                iSuppliers = iModel.getObjects(iTable.getSelectedRows());
                iSuppliers = getSuppliers(iSuppliers);
                break;

            case JOptionPane.NO_OPTION:
                iSuppliers = Repositories.suppliers().findAll();
                break;

            default:
                return;
            }
        } else {
            iSuppliers = Repositories.suppliers().findAll();
        }

        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(getMainFrame(),
                SSBundle.getBundle().getString("supplierrevenue.perioddialog.title"));

        if (SSCompanyYearContext.getCurrentYear() != null) {
            iDialog.setLocalFrom(SSCompanyYearContext.getCurrentYear().getLocalFrom());
            iDialog.setLocalTo(SSCompanyYearContext.getCurrentYear().getLocalTo());
        } else {
            LocalDate now = LocalDate.now();
            iDialog.setLocalFrom(now);
            iDialog.setLocalTo(now.plusMonths(1));
        }
        iDialog.setLocationRelativeTo(getMainFrame());
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        final SSSupplierRevenuePrinter iPrinter = new SSSupplierRevenuePrinter(iSuppliers,
                se.swedsoft.bookkeeping.util.SSDateUtil.toDate(iFrom),
                se.swedsoft.bookkeeping.util.SSDateUtil.toDate(iTo));

        SSProgressDialog.runProgress(getMainFrame(), () -> iPrinter.preview(getMainFrame()));
    }

    /**
     *
     */
    private void SupplierListReport() {
        final SSSupplierListPrinter iPrinter;
        List<SSSupplier> iSuppliers;

        if (iTable.getSelectedRowCount() > 0) {

            int iOption = SSQueryDialog.showDialog(getMainFrame(),
                    JOptionPane.YES_NO_CANCEL_OPTION, "supplierframe.printallorselected");

            switch (iOption) {
            case JOptionPane.YES_OPTION:
                iSuppliers = iModel.getObjects(iTable.getSelectedRows());
                iSuppliers = getSuppliers(iSuppliers);
                iPrinter = new SSSupplierListPrinter(iSuppliers);
                break;

            case JOptionPane.NO_OPTION:
                iSuppliers = iModel.getObjects();
                iSuppliers = getSuppliers(iSuppliers);
                iPrinter = new SSSupplierListPrinter(iSuppliers);
                break;

            default:
                return;
            }
        } else {
            iSuppliers = iModel.getObjects();
            iSuppliers = getSuppliers(iSuppliers);
            iPrinter = new SSSupplierListPrinter(iSuppliers);
        }

        SSProgressDialog.runProgress(getMainFrame(), () -> iPrinter.preview(getMainFrame()));

    }

    private SSSupplier getSupplier(SSSupplier iSupplier) {
        return Repositories.suppliers().findBySupplier(iSupplier).orElse(null);
    }

    private List<SSSupplier> getSuppliers(List<SSSupplier> iSuppliers) {
        return Repositories.suppliers().findAll(iSuppliers);
    }

    public static void fireTableDataChanged() {
        if (cInstance != null) {
            cInstance.updateFrame();
        }
    }

    public void updateFrame() {
        iModel.setObjects(Repositories.suppliers().findAll());
        iSearchPanel.ApplyFilter();
    }

    public void actionPerformed(ActionEvent e) {
        iTable = null;
        iModel = null;
        iSearchPanel = null;
        cInstance = null;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.gui.supplier.SSSupplierFrame");
        sb.append("{iModel=").append(iModel);
        sb.append(", iSearchPanel=").append(iSearchPanel);
        sb.append(", iTable=").append(iTable);
        sb.append('}');
        return sb.toString();
    }
}
