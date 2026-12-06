package se.swedsoft.bookkeeping.gui.creditinvoice;


import se.swedsoft.bookkeeping.data.SSCreditInvoice;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSInvoiceActionPolicy;
import se.swedsoft.bookkeeping.data.system.SSSalesContext;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.creditinvoice.panel.SSCreditInvoiceSearchPanel;
import se.swedsoft.bookkeeping.gui.creditinvoice.util.SSCreditInvoiceTableModel;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSMenuButton;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.frame.SSDefaultTableFrame;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.print.SSReportFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:47:21
 */
public class SSCreditInvoiceFrame extends SSDefaultTableFrame {

    private static SSCreditInvoiceFrame cInstance;

    /**
     *
     * @param pMainFrame
     * @param pWidth
     * @param pHeight
     */
    public static void showFrame(SSMainFrame pMainFrame, int pWidth, int pHeight) {
        if (cInstance == null || SSCreditInvoiceFrame.cInstance.isClosed()) {
            cInstance = new SSCreditInvoiceFrame(pMainFrame, pWidth, pHeight);
        }
        SSCreditInvoiceFrame.cInstance.setVisible(true);
        SSCreditInvoiceFrame.cInstance.deIconize();
        SSCreditInvoiceFrame.cInstance.updateFrame();
    }

    /**
     *
     * @return The SSNewCompanyFrame
     */
    public static SSCreditInvoiceFrame getInstance() {
        return cInstance;
    }

    private SSTable iTable;

    private SSCreditInvoiceTableModel iModel;

    private SSCreditInvoiceSearchPanel iSearchPanel;

    /**
     * Constructor.
     *
     * @param pMainFrame The main frame.
     * @param width     The width of the frame.
     * @param height    The height of the frame.
     */
    private SSCreditInvoiceFrame(SSMainFrame pMainFrame, int width, int height) {
        super(pMainFrame, SSBundle.getBundle().getString("creditinvoiceframe.title"),
                width, height);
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
        SSButton iButton = new SSButton("ICON_NEWITEM", "creditinvoiceframe.newbutton",
                e -> SSCreditInvoiceDialog.newDialog(getMainFrame(), iModel));

        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Edit
        // ***************************
        iButton = new SSButton("ICON_EDITITEM", "creditinvoiceframe.editbutton",
                e -> {

                        SSCreditInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getCreditInvoice(iSelected);
                        }
                        if (iSelected != null) {
                            SSCreditInvoiceDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "creditinvoiceframe.creditinvoicegone", iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Kopiera
        // ***************************
        iButton = new SSButton("ICON_COPYITEM", "creditinvoiceframe.copybutton",
                e -> {

                        SSCreditInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getCreditInvoice(iSelected);
                        }
                        if (iSelected != null) {
                            SSCreditInvoiceDialog.copyDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "creditinvoiceframe.creditinvoicegone", iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Delete
        // ***************************
        iButton = new SSButton("ICON_DELETEITEM", "creditinvoiceframe.deletebutton",
                e -> {

                        int[] selected = iTable.getSelectedRows();
                        List<SSCreditInvoice> toDelete = iModel.getObjects(selected);

                        deleteSelectedInvoice(toDelete);

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Print
        // ***************************
        SSMenuButton iButton2 = new SSMenuButton("ICON_PRINT",
                "creditinvoiceframe.printbutton");
        JMenuItem iMenuItem = iButton2.add("creditinvoiceframe.print.creditinvoice",
                e -> {

                        List<SSCreditInvoice> iSelected = iModel.getSelectedRows(iTable);

                        iSelected = getCreditInvoices(iSelected);
                        if (!iSelected.isEmpty()) {
                            SSReportFactory.CreditInvoiceReport(getMainFrame(), iSelected);
                        }

                    });

        iTable.addSelectionDependentComponent(iMenuItem);
        iButton2.addSeparator();
        iButton2.add("creditinvoiceframe.print.creditinvoicelist", e -> SSReportFactory.CreditInvoiceListReport(getMainFrame()));
        iToolBar.add(iButton2);

        return iToolBar;
    }

    /**
     * This method should return the main content for the frame.
     * Such as an object table.
     *
     * @return The main content for this frame.
     */
    @Override
    public JComponent getMainContent() {
        iModel = new SSCreditInvoiceTableModel();
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_PRINTED);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_NUMBER);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_JOURNALNR);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_CUSTOMER_NR);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_CUSTOMER_NAME);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_DATE);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_NET_SUM);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_CURRENCY);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_TOTAL_SUM);
        iModel.addColumn(SSCreditInvoiceTableModel.COLUMN_CREDITING);

        iTable = new SSTable();
        iTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        iModel.setupTable(iTable);

        iTable.addDblClickListener(
                e -> {

                        SSCreditInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getCreditInvoice(iSelected);
                        } else {
                            return;
                        }
                        if (iSelected != null) {
                            SSCreditInvoiceDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "creditinvoiceframe.creditinvoicegone", iNumber);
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

        iSearchPanel = new SSCreditInvoiceSearchPanel(iModel);
        JPanel iPanel = new JPanel();

        iPanel.setLayout(new BorderLayout());
        iPanel.add(iSearchPanel, BorderLayout.NORTH);
        iPanel.add(new JScrollPane(iTable), BorderLayout.CENTER);
        iPanel.setBorder(BorderFactory.createEmptyBorder(2, 2, 4, 2));

        return iPanel;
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
        String iJournalColumnName = SSCreditInvoiceTableModel.COLUMN_JOURNALNR.getName();

        if (!iJournalColumnName.equals(iTable.getColumnName(iColumn))) {
            return;
        }
        iTable.setRowSelectionInterval(iRow, iRow);

        SSCreditInvoice iSelected = iModel.getSelectedRow(iTable);
        Integer iJournalNumber = iSelected == null
                ? null
                : SSReportFactory.parseCustomerJournalNumber(iSelected.getJournalNumbers());

        if (iJournalNumber == null) {
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(), SSBundle.getBundle(),
                "invoicejournal.dialog.recreate", iJournalNumber);

        if (iDialog.getResponce() == JOptionPane.YES_OPTION) {
            SSReportFactory.reprintCustomerInvoiceJournal(getMainFrame(), iJournalNumber);
        }
    }

    /**
     *
     */
    public SSCreditInvoiceTableModel getModel() {
        return iModel;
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


    private void deleteSelectedInvoice(List<SSCreditInvoice> delete) {
        if (delete.isEmpty()) {
            return;
        }

        List<SSInvoice> iCurrentInvoices = SSSalesContext.getCreditInvoices()
                .stream()
                .map(iInvoice -> (SSInvoice) iInvoice)
                .collect(Collectors.toList());
        if (!canDeleteSelected(delete, iCurrentInvoices)) {
            new SSErrorDialog(getMainFrame(), "creditinvoiceframe.delete.notallowed");
            return;
        }

        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(),
                "creditinvoiceframe.delete");
        int iResponce = iDialog.getResponce();

        if (iResponce == JOptionPane.YES_OPTION) {
            List<SSCreditInvoice> iSelectedInvoices = getCreditInvoices(delete);
            iSelectedInvoices.sort(Comparator.comparing(SSCreditInvoice::getNumber, Comparator.nullsLast(Integer::compareTo))
                    .reversed());

            List<SSInvoice> iAllInvoices = SSSalesContext.getCreditInvoices()
                    .stream()
                    .map(iInvoice -> (SSInvoice) iInvoice)
                    .collect(Collectors.toList());

            for (SSCreditInvoice iCreditInvoice : iSelectedInvoices) {
                if (SSInvoiceActionPolicy.canDeletePhysically(iCreditInvoice, iAllInvoices)) {
                    deleteCreditInvoicePhysically(iCreditInvoice);
                } else if (SSInvoiceActionPolicy.canUncancel(iCreditInvoice, iAllInvoices)) {
                    iCreditInvoice.clearCancelled();
                    SSSalesContext.updateCreditInvoice(iCreditInvoice);
                } else if (SSInvoiceActionPolicy.canCancel(iCreditInvoice)) {
                    iCreditInvoice.setCancelled();
                    SSSalesContext.updateCreditInvoice(iCreditInvoice);
                }
            }
            updateFrame();
        }

    }

    private boolean canDeleteSelected(List<SSCreditInvoice> delete, List<SSInvoice> currentInvoices) {
        for (SSCreditInvoice iCreditInvoice : delete) {
            boolean iCanDelete = SSInvoiceActionPolicy.canDeletePhysically(iCreditInvoice, currentInvoices)
                    || SSInvoiceActionPolicy.canUncancel(iCreditInvoice, currentInvoices)
                    || SSInvoiceActionPolicy.canCancel(iCreditInvoice);
            if (!iCanDelete) {
                return false;
            }
        }
        return true;
    }

    private void deleteCreditInvoicePhysically(SSCreditInvoice iCreditInvoice) {
        decrementCreditInvoiceCounter();
        SSSalesContext.deleteCreditInvoice(iCreditInvoice);
    }

    private void decrementCreditInvoiceCounter() {
        SSNewCompany iCurrentCompany = SSCompanyYearContext.getCurrentCompany();
        if (iCurrentCompany == null) {
            return;
        }
        int iCurrentCounter = iCurrentCompany.getAutoIncrement().getNumber("creditinvoice");
        if (iCurrentCounter <= 0) {
            return;
        }
        iCurrentCompany.getAutoIncrement().setNumber("creditinvoice", iCurrentCounter - 1);
        SSCompanyYearContext.updateCompany(iCurrentCompany);
    }

    private SSCreditInvoice getCreditInvoice(SSCreditInvoice iCreditInvoice) {
        return SSSalesContext.getCreditInvoice(iCreditInvoice).orElse(null);
    }

    private List<SSCreditInvoice> getCreditInvoices(List<SSCreditInvoice> iCreditInvoices) {
        return SSSalesContext.getCreditInvoices(iCreditInvoices);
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

        sb.append("se.swedsoft.bookkeeping.gui.creditinvoice.SSCreditInvoiceFrame");
        sb.append("{iModel=").append(iModel);
        sb.append(", iSearchPanel=").append(iSearchPanel);
        sb.append(", iTable=").append(iTable);
        sb.append('}');
        return sb.toString();
    }
}
