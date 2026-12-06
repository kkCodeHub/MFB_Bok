package se.swedsoft.bookkeeping.gui.suppliercreditinvoice;


import se.swedsoft.bookkeeping.data.SSSupplierCreditInvoice;
import se.swedsoft.bookkeeping.data.system.SSPurchaseContext;
import se.swedsoft.bookkeeping.data.system.SSSupplierInvoiceActionPolicy;
import se.swedsoft.bookkeeping.persistence.Repositories;

import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.suppliercreditinvoice.panel.SSSupplierCreditInvoiceSearchPanel;
import se.swedsoft.bookkeeping.gui.suppliercreditinvoice.util.SSSupplierCreditinvoiceTableModel;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSMenuButton;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.frame.SSDefaultTableFrame;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableModel;
import se.swedsoft.bookkeeping.print.SSReportFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Comparator;
import java.util.List;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:47:21
 */
public class SSSupplierCreditInvoiceFrame extends SSDefaultTableFrame {

    enum DeleteAction {
        DELETE_PHYSICALLY,
        UNCANCEL,
        CANCEL,
        NONE
    }

    private static SSSupplierCreditInvoiceFrame cInstance;

    /**
     *
     * @param pMainFrame
     * @param pWidth
     * @param pHeight
     */
    public static void showFrame(SSMainFrame pMainFrame, int pWidth, int pHeight) {
        if (cInstance == null || SSSupplierCreditInvoiceFrame.cInstance.isClosed()) {
            cInstance = new SSSupplierCreditInvoiceFrame(pMainFrame, pWidth, pHeight);
        }
        SSSupplierCreditInvoiceFrame.cInstance.setVisible(true);
        SSSupplierCreditInvoiceFrame.cInstance.deIconize();
        SSSupplierCreditInvoiceFrame.cInstance.updateFrame();
    }

    /**
     *
     * @return The SSNewCompanyFrame
     */
    public static SSSupplierCreditInvoiceFrame getInstance() {
        return cInstance;
    }

    private SSTable iTable;

    private SSTableModel<SSSupplierCreditInvoice> iModel;

    SSSupplierCreditInvoiceSearchPanel iSearchPanel;

    /**
     * Constructor.
     *
     * @param pMainFrame The main frame.
     * @param width     The width of the frame.
     * @param height    The height of the frame.
     */
    private SSSupplierCreditInvoiceFrame(SSMainFrame pMainFrame, int width, int height) {
        super(pMainFrame,
                SSBundle.getBundle().getString("suppliercreditinvoiceframe.title"), width,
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
        JToolBar toolBar = new JToolBar();

        // New
        // ***************************
        SSButton iButton = new SSButton("ICON_NEWITEM",
                "suppliercreditinvoiceframe.newbutton", e -> SSSupplierCreditInvoiceDialog.newDialog(getMainFrame(), iModel));

        toolBar.add(iButton);

        // Edit
        // ***************************
        iButton = new SSButton("ICON_EDITITEM", "suppliercreditinvoiceframe.editbutton",
                e -> {

                        SSSupplierCreditInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierCreditInvoice(iSelected);
                        }
                        if (iSelected != null) {
                            SSSupplierCreditInvoiceDialog.editDialog(getMainFrame(), iSelected,
                                    iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "suppliercreditinvoiceframe.suppliercreditinvoicegone",
                                    iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        toolBar.add(iButton);
        toolBar.addSeparator();

        // Copy
        // ***************************
        iButton = new SSButton("ICON_COPYITEM", "suppliercreditinvoiceframe.copybutton",
                e -> {

                        SSSupplierCreditInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierCreditInvoice(iSelected);
                        }
                        if (iSelected != null) {
                            SSSupplierCreditInvoiceDialog.copyDialog(getMainFrame(), iSelected,
                                    iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "suppliercreditinvoiceframe.suppliercreditinvoicegone",
                                    iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        toolBar.add(iButton);
        toolBar.addSeparator();

        // Delete
        // ***************************
        iButton = new SSButton("ICON_DELETEITEM",
                "suppliercreditinvoiceframe.deletebutton", e -> {

                        int[] selected = iTable.getSelectedRows();
                        List<SSSupplierCreditInvoice> toDelete = iModel.getObjects(selected);

                        deleteSelected(toDelete);

                    });
        iTable.addSelectionDependentComponent(iButton);
        toolBar.add(iButton);

        // Print
        // ***************************
        SSMenuButton iMenuButton = new SSMenuButton("ICON_PRINT",
                "suppliercreditinvoiceframe.printbutton");

        iMenuButton.add("suppliercreditinvoiceframe.print.list", e -> SSReportFactory.SupplierCreditInvoiceListReport(getMainFrame()));
        toolBar.add(iMenuButton);

        return toolBar;
    }

    /**
     * This method should return the main content for the frame.
     * Such as an object table.
     *
     * @return The main content for this frame.
     */
    @Override
    public JComponent getMainContent() {
        iModel = new SSSupplierCreditinvoiceTableModel();
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_STATE);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_NUMBER);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_JOURNALNR);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_CREDITNING);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_SUPPLIER_NUMBER);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_SUPPLIER_NAME);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_DATE);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_NETSUM);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_CURRENCY);
        iModel.addColumn(SSSupplierCreditinvoiceTableModel.COLUMN_TOTALSUM);

        iTable = new SSTable();

        iModel.setupTable(iTable);

        iTable.addDblClickListener(
                e -> {

                        SSSupplierCreditInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierCreditInvoice(iSelected);
                        } else {
                            return;
                        }
                        if (iSelected != null) {
                            SSSupplierCreditInvoiceDialog.editDialog(getMainFrame(), iSelected,
                                    iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "suppliercreditinvoiceframe.suppliercreditinvoicegone",
                                    iNumber);
                        }

                    });

        iTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                handleJournalPopup(e);
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                handleJournalPopup(e);
            }
        });

        iSearchPanel = new SSSupplierCreditInvoiceSearchPanel(iModel);
        JPanel iMainPanel = new JPanel();

        iMainPanel.setLayout(new BorderLayout());
        iMainPanel.add(iSearchPanel, BorderLayout.NORTH);
        iMainPanel.add(new JScrollPane(iTable), BorderLayout.CENTER);
        iMainPanel.setBorder(BorderFactory.createEmptyBorder(2, 2, 4, 2));

        return iMainPanel;
    }

    private void handleJournalPopup(java.awt.event.MouseEvent e) {
        if (!e.isPopupTrigger()) {
            return;
        }
        int iRow = iTable.rowAtPoint(e.getPoint());
        int iColumn = iTable.columnAtPoint(e.getPoint());

        if (iRow < 0 || iColumn < 0) {
            return;
        }
        String iJournalColumnName = SSSupplierCreditinvoiceTableModel.COLUMN_JOURNALNR.getName();

        if (!iJournalColumnName.equals(iTable.getColumnName(iColumn))) {
            return;
        }
        iTable.setRowSelectionInterval(iRow, iRow);

        SSSupplierCreditInvoice iSelected = iModel.getSelectedRow(iTable);
        Integer iJournalNumber = iSelected == null
                ? null
                : SSReportFactory.parseCustomerJournalNumber(iSelected.getJournalNumbers());

        if (iJournalNumber == null) {
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(), SSBundle.getBundle(),
                "supplierinvoicejournal.dialog.recreate", iJournalNumber);

        if (iDialog.getResponce() == JOptionPane.YES_OPTION) {
            SSReportFactory.reprintSupplierInvoiceJournal(getMainFrame(), iJournalNumber);
        }
    }

    /**
     *
     */
    public SSTableModel<SSSupplierCreditInvoice> getModel() {
        return iModel;
    }

    /**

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
    private void deleteSelected(List<SSSupplierCreditInvoice> delete) {
        if (delete.isEmpty()) {
            return;
        }
        List<SSSupplierCreditInvoice> iCurrentInvoices = SSPurchaseContext.getSupplierCreditInvoices();
        if (!canDeleteSelected(delete, iCurrentInvoices)) {
            new SSErrorDialog(getMainFrame(), "suppliercreditinvoiceframe.delete.notallowed");
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(),
                "suppliercreditinvoiceframe.delete");
        int iResponce = iDialog.getResponce();

        if (iResponce == JOptionPane.YES_OPTION) {
            List<SSSupplierCreditInvoice> iSelectedInvoices = SSPurchaseContext.getSupplierCreditInvoices(delete);
            iSelectedInvoices.sort(Comparator.comparing(SSSupplierCreditInvoice::getNumber,
                            Comparator.nullsLast(Integer::compareTo))
                    .reversed());

            List<SSSupplierCreditInvoice> iAllInvoices = SSPurchaseContext.getSupplierCreditInvoices();

            for (SSSupplierCreditInvoice iSupplierCreditInvoice : iSelectedInvoices) {
                DeleteAction iAction = resolveDeleteAction(iSupplierCreditInvoice, iAllInvoices);
                if (iAction == DeleteAction.DELETE_PHYSICALLY) {
                    SSPurchaseContext.deleteSupplierCreditInvoice(iSupplierCreditInvoice);
                } else if (iAction == DeleteAction.UNCANCEL) {
                    iSupplierCreditInvoice.clearCancelled();
                    SSPurchaseContext.updateSupplierCreditInvoice(iSupplierCreditInvoice);
                } else if (iAction == DeleteAction.CANCEL) {
                    iSupplierCreditInvoice.setCancelled();
                    SSPurchaseContext.updateSupplierCreditInvoice(iSupplierCreditInvoice);
                }
            }
            updateFrame();
        }
    }

    private boolean canDeleteSelected(List<SSSupplierCreditInvoice> delete,
                                      List<SSSupplierCreditInvoice> currentInvoices) {
        for (SSSupplierCreditInvoice iSupplierCreditInvoice : delete) {
            if (resolveDeleteAction(iSupplierCreditInvoice, currentInvoices) == DeleteAction.NONE) {
                return false;
            }
        }
        return true;
    }

    static DeleteAction resolveDeleteAction(SSSupplierCreditInvoice pInvoice,
                                            List<SSSupplierCreditInvoice> pAllInvoices) {
        if (SSSupplierInvoiceActionPolicy.canDeletePhysically(pInvoice, pAllInvoices)) {
            return DeleteAction.DELETE_PHYSICALLY;
        }
        if (SSSupplierInvoiceActionPolicy.canUncancel(pInvoice, pAllInvoices)) {
            return DeleteAction.UNCANCEL;
        }
        if (SSSupplierInvoiceActionPolicy.canCancel(pInvoice)) {
            return DeleteAction.CANCEL;
        }
        return DeleteAction.NONE;
    }

    private SSSupplierCreditInvoice getSupplierCreditInvoice(SSSupplierCreditInvoice iSupplierCreditInvoice) {
        return Repositories.supplierCreditInvoices().findBySupplierCreditInvoice(iSupplierCreditInvoice)
                .orElse(null);
    }

    public static void fireTableDataChanged() {
        if (cInstance != null) {
            cInstance.updateFrame();
        }
    }

    public void updateFrame() {
        iSearchPanel.ApplyFilter();
    }

    public void actionPerformed(ActionEvent e) {
        iTable = null;
        iModel = null;
        cInstance = null;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append(
                "se.swedsoft.bookkeeping.gui.suppliercreditinvoice.SSSupplierCreditInvoiceFrame");
        sb.append("{iModel=").append(iModel);
        sb.append(", iSearchPanel=").append(iSearchPanel);
        sb.append(", iTable=").append(iTable);
        sb.append('}');
        return sb.toString();
    }
}
