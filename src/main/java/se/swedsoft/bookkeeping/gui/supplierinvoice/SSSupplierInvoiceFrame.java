package se.swedsoft.bookkeeping.gui.supplierinvoice;


import se.swedsoft.bookkeeping.calc.math.SSSupplierInvoiceMath;
import se.swedsoft.bookkeeping.calc.math.SSSupplierMath;
import se.swedsoft.bookkeeping.data.SSOutpayment;
import se.swedsoft.bookkeeping.data.SSPurchaseOrder;
import se.swedsoft.bookkeeping.data.SSSupplierInvoice;
import se.swedsoft.bookkeeping.data.common.SSCurrency;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSPurchaseContext;
import se.swedsoft.bookkeeping.data.system.SSSupplierInvoiceActionPolicy;

import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.product.SSProductFrame;
import se.swedsoft.bookkeeping.gui.outpayment.SSOutpaymentDialog;
import se.swedsoft.bookkeeping.gui.outpayment.SSOutpaymentFrame;
import se.swedsoft.bookkeeping.gui.suppliercreditinvoice.SSSupplierCreditInvoiceDialog;
import se.swedsoft.bookkeeping.gui.suppliercreditinvoice.SSSupplierCreditInvoiceFrame;
import se.swedsoft.bookkeeping.gui.supplierinvoice.panel.SSSupplierInvoiceSearchPanel;
import se.swedsoft.bookkeeping.gui.supplierinvoice.util.SSSupplierInvoiceTableModel;
import se.swedsoft.bookkeeping.gui.supplierpayments.SSSupplierPaymentDialog;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSMenuButton;
import se.swedsoft.bookkeeping.gui.util.components.SSTabbedPanePanel;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.frame.SSDefaultTableFrame;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableModel;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.print.SSReportFactory;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:47:21
 */
public class SSSupplierInvoiceFrame extends SSDefaultTableFrame {

    private static SSSupplierInvoiceFrame cInstance;

    /**
     *
     * @param pMainFrame
     * @param pWidth
     * @param pHeight
     */
    public static void showFrame(SSMainFrame pMainFrame, int pWidth, int pHeight) {
        if (cInstance == null || SSSupplierInvoiceFrame.cInstance.isClosed()) {
            cInstance = new SSSupplierInvoiceFrame(pMainFrame, pWidth, pHeight);
        }
        SSSupplierInvoiceFrame.cInstance.setVisible(true);
        SSSupplierInvoiceFrame.cInstance.deIconize();
        SSSupplierInvoiceFrame.cInstance.updateFrame();
    }

    /**
     *
     * @return The SSNewCompanyFrame
     */
    public static SSSupplierInvoiceFrame getInstance() {
        return cInstance;
    }

    private SSTable iTable;

    private JScrollPane iTableScrollPane;

    private SSSupplierInvoiceTableModel iModel;

    private SSTable iJournalTable;

    private SSSupplierInvoiceTableModel iJournalModel;

    private JTabbedPane iTabbedPane;

    private SSSupplierInvoiceSearchPanel iSearchPanel;

    private SSButton iCreditInvoiceButton;

    /**
     * Constructor.
     *
     * @param pMainFrame The main frame.
     * @param width     The width of the frame.
     * @param height    The height of the frame.
     */
    private SSSupplierInvoiceFrame(SSMainFrame pMainFrame, int width, int height) {
        super(pMainFrame, SSBundle.getBundle().getString("supplierinvoiceframe.title"),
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
        SSButton iButton = new SSButton("ICON_NEWITEM", "supplierinvoiceframe.newbutton",
                e -> SSSupplierInvoiceDialog.newDialog(getMainFrame(), iModel));

        iToolBar.add(iButton);

        // Edit
        // ***************************
        iButton = new SSButton("ICON_EDITITEM", "supplierinvoiceframe.editbutton",
                e -> {

                        SSSupplierInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierInvoice(iSelected);
                        }
                        if (iSelected != null) {
                            SSSupplierInvoiceDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "supplierinvoiceframe.supplierinvoicegone", iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Copy
        // ***************************
        iButton = new SSButton("ICON_COPYITEM", "supplierinvoiceframe.copybutton",
                e -> {

                        SSSupplierInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierInvoice(iSelected);
                        }
                        if (iSelected != null) {
                            SSSupplierInvoiceDialog.copyDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "supplierinvoiceframe.supplierinvoicegone", iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();
        // Delete
        // ***************************
        iButton = new SSButton("ICON_DELETEITEM", "supplierinvoiceframe.deletebutton",
                e -> {

                        int[] selected = iTable.getSelectedRows();
                        List<SSSupplierInvoice> toDelete = iModel.getObjects(selected);

                        deleteSelected(toDelete);

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Create credit invoice
        // ***************************
        iButton = new SSButton("ICON_INVOICE24",
                "supplierinvoiceframe.suppliercreditinvoicebutton",
                e -> {

                        SSSupplierInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierInvoice(iSelected);
                        }
                        if (iSelected != null) {

                            if (SSSupplierCreditInvoiceFrame.getInstance() != null) {
                                SSSupplierCreditInvoiceDialog.newDialog(getMainFrame(), iSelected,
                                        SSSupplierCreditInvoiceFrame.getInstance().getModel());
                            } else {
                                SSSupplierCreditInvoiceDialog.newDialog(getMainFrame(), iSelected,
                                        null);
                            }
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "supplierinvoiceframe.supplierinvoicegone", iNumber);
                        }

                    });
        iCreditInvoiceButton = iButton;
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);

        // Skapa utbetalning
        // ***************************
        iButton = new SSButton("ICON_COINS24", "supplierinvoiceframe.outpaymentbutton",
                e -> {

                        if (iTable.getSelectedRowCount() > 0) {
                            List<SSSupplierInvoice> iSelected = iModel.getObjects(
                                    iTable.getSelectedRows());

                            iSelected = getSupplierInvoices(iSelected);
                            SSOutpayment iOutpayment = new SSOutpayment();

                            if (!iSelected.isEmpty()) {
                                iOutpayment.addInvoices(iSelected);

                                if (SSOutpaymentFrame.getInstance() != null) {
                                    SSOutpaymentDialog.newDialog(getMainFrame(), iOutpayment,
                                            SSOutpaymentFrame.getInstance().getModel());
                                } else {
                                    SSOutpaymentDialog.newDialog(getMainFrame(), iOutpayment, null);
                                }
                            }
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Skapa leverantörsbetalningar
        // ***************************
        iButton = new SSButton("ICON_TASKLIST24",
                "supplierinvoiceframe.createsupplierpayment",
                e -> {

                        List<SSSupplierInvoice> iSelected = iModel.getSelectedRows(iTable);

                        iSelected = getSupplierInvoices(iSelected);
                        if (iSelected.isEmpty()) {
                            return;
                        }
                        // Filter by currency, only SEK and EUR is supported
                        List<SSSupplierInvoice> iFiltered = new LinkedList<>();

                        for (SSSupplierInvoice iSupplierInvoice : iSelected) {

                            if (iSupplierInvoice.isBGCEntered()) {
                                continue;
                            }

                            SSCurrency iCurrency = iSupplierInvoice.getCurrency();

                            if (iCurrency != null
                                    && ("SEK".equals(iCurrency.getName())
                                            || "EUR".equals(iCurrency.getName()))) {
                                iFiltered.add(iSupplierInvoice);
                            }
                        }
                        SSSupplierPaymentDialog iDialog = new SSSupplierPaymentDialog(
                                getMainFrame(), iFiltered);

                        iDialog.setSize(800, 600);
                        iDialog.setLocationRelativeTo(getMainFrame());
                        iDialog.showDialog();


                    });
        iTable.addSelectionDependentComponent(iButton);
        iToolBar.add(iButton);
        iToolBar.addSeparator();

        // Print
        // ***************************
        SSMenuButton iMenuButton = new SSMenuButton("ICON_PRINT",
                "supplierinvoiceframe.printbutton");

        iMenuButton.add("supplierinvoiceframe.print.list", e -> SSReportFactory.SupplierInvoiceListReport(getMainFrame()));

        iToolBar.add(iMenuButton);

        iTable.addSelectionListener(e -> SwingUtilities.invokeLater(this::updateCreditInvoiceButtonState));
        updateCreditInvoiceButtonState();

        return iToolBar;
    }

    /**
     * Enables the "create credit invoice" button only when exactly one supplier invoice is
     * selected and it is allowed to be credited (entered/konterad and not cancelled/makulerad).
     */
    private void updateCreditInvoiceButtonState() {
        if (iCreditInvoiceButton == null || iModel == null || iTable == null) {
            return;
        }

        List<SSSupplierInvoice> iSelected = iModel.getObjects(iTable.getSelectedRows());
        iCreditInvoiceButton.setEnabled(hasSingleSupplierInvoiceAllowedForCredit(iSelected));
    }

    private boolean hasSingleSupplierInvoiceAllowedForCredit(List<SSSupplierInvoice> iInvoices) {
        if (iInvoices.size() != 1) {
            return false;
        }
        SSSupplierInvoice iCurrent = getSupplierInvoice(iInvoices.get(0));
        return iCurrent != null && SSSupplierInvoiceActionPolicy.canCreateCreditInvoice(iCurrent);
    }

    /**
     * This method should return the main content for the frame.
     * Such as an object table.
     *
     * @return The main content for this frame.
     */
    @Override
    public JComponent getMainContent() {
        iModel = new SSSupplierInvoiceTableModel();
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_STATE);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_NUMBER);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_REFERENCE_NUMBER);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_SUPPLIER_NUMBER);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_SUPPLIER_NAME);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_DATE);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_DUEDATE);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_NETSUM);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_CURRENCY);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_TOTALSUM);
        iModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_SALDO);

        iTable = new SSTable();

        iModel.setupTable(iTable);

        iTableScrollPane = new JScrollPane(iTable);

        iTable.addDblClickListener(
                e -> {

                        SSSupplierInvoice iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierInvoice(iSelected);
                        } else {
                            return;
                        }
                        if (iSelected != null) {
                            SSSupplierInvoiceDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "supplierinvoiceframe.supplierinvoicegone", iNumber);
                        }

                    });

        iTabbedPane = new JTabbedPane();

        iTabbedPane.add(SSBundle.getBundle().getString("supplierinvoiceframe.filter.1"),
                new SSTabbedPanePanel());
        iTabbedPane.add(SSBundle.getBundle().getString("supplierinvoiceframe.filter.2"),
                new SSTabbedPanePanel());
        iTabbedPane.add(SSBundle.getBundle().getString("supplierinvoiceframe.filter.3"),
                new SSTabbedPanePanel());

        // Journalnr-flik: egen tabell/modell eftersom kolumnuppsättningen skiljer sig
        // från de övriga flikarna (som delar iTable/iModel).
        iJournalTable = new SSTable();

        iJournalModel = new SSSupplierInvoiceTableModel();
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_STATE);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_NUMBER);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_JOURNALNR);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_SUPPLIER_NUMBER);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_SUPPLIER_NAME);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_DATE);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_DUEDATE);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_NETSUM);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_CURRENCY);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_TOTALSUM);
        iJournalModel.addColumn(SSSupplierInvoiceTableModel.COLUMN_SALDO);

        iJournalModel.setupTable(iJournalTable);

        iJournalTable.addDblClickListener(
                e -> {

                        SSSupplierInvoice iSelected = iJournalModel.getSelectedRow(iJournalTable);
                        Integer iNumber;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getSupplierInvoice(iSelected);
                        } else {
                            return;
                        }
                        if (iSelected != null) {
                            SSSupplierInvoiceDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(),
                                    "supplierinvoiceframe.supplierinvoicegone", iNumber);
                        }

                    });

        iJournalTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                handleJournalPopup(e);
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                handleJournalPopup(e);
            }
        });

        JPanel iJournalPanel = new JPanel();
        iJournalPanel.setLayout(new BorderLayout());
        iJournalPanel.add(new JScrollPane(iJournalTable), BorderLayout.CENTER);

        iTabbedPane.add(SSBundle.getBundle().getString("supplierinvoiceframe.filter.4"),
                iJournalPanel);

        iTabbedPane.addChangeListener(e -> iSearchPanel.ApplyFilter(SSPurchaseContext.getSupplierInvoices()));

        JPanel iPanel = new JPanel();

        iSearchPanel = new SSSupplierInvoiceSearchPanel(iModel);
        iPanel.setLayout(new BorderLayout());
        iPanel.add(iSearchPanel, BorderLayout.NORTH);
        iPanel.add(iTabbedPane, BorderLayout.CENTER);
        iPanel.setBorder(BorderFactory.createEmptyBorder(2, 2, 4, 2));

        return iPanel;
    }

    private void handleJournalPopup(java.awt.event.MouseEvent e) {
        if (!e.isPopupTrigger()) {
            return;
        }
        int iRow = iJournalTable.rowAtPoint(e.getPoint());
        int iColumn = iJournalTable.columnAtPoint(e.getPoint());

        if (iRow < 0 || iColumn < 0) {
            return;
        }
        String iJournalColumnName = SSSupplierInvoiceTableModel.COLUMN_JOURNALNR.getName();

        if (!iJournalColumnName.equals(iJournalTable.getColumnName(iColumn))) {
            return;
        }
        iJournalTable.setRowSelectionInterval(iRow, iRow);

        SSSupplierInvoice iSelected = iJournalModel.getSelectedRow(iJournalTable);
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
     * @param index
     * @param iInvoices
     */
    public void setFilterIndex(int index, List<SSSupplierInvoice> iInvoices) {
        // The Journalnr tab uses its own table/model and scroll pane, so it is not part
        // of the shared scroll pane relocation logic used by the other tabs.
        if (index == 3) {
            iJournalModel.setObjects(iInvoices);
            iTabbedPane.revalidate();
            iTabbedPane.repaint();
            return;
        }

        JPanel iPanel = (JPanel) iTabbedPane.getComponentAt(index);

        // Move the shared scroll pane to the selected tab panel, if needed.
        if (iTableScrollPane.getParent() != iPanel) {
            Container iOldParent = iTableScrollPane.getParent();

            if (iOldParent != null) {
                iOldParent.remove(iTableScrollPane);
                if (iOldParent instanceof JComponent) {
                    ((JComponent) iOldParent).revalidate();
                }
            }
            iPanel.removeAll();
            iPanel.add(iTableScrollPane, BorderLayout.CENTER);
            iPanel.revalidate();
            iPanel.repaint();
        }

        List<SSSupplierInvoice> iFiltered = Collections.emptyList();

        //

        switch (index) {
        // Alla
        case 0:
            iFiltered = iInvoices;
            break;

        // Obetalda
        case 1:
            iFiltered = new LinkedList<>();
            for (SSSupplierInvoice iInvoice : iInvoices) {
                if (SSSupplierInvoiceMath.getSaldo(iInvoice.getNumber()).signum() != 0) {
                    iFiltered.add(iInvoice);
                }
            }
            break;

        // Förfallna
        case 2:
            iFiltered = new LinkedList<>();
            for (SSSupplierInvoice iInvoice : iInvoices) {
                if (SSSupplierInvoiceMath.getSaldo(iInvoice.getNumber()).signum() != 0
                        && SSSupplierInvoiceMath.expired(iInvoice)) {

                    iFiltered.add(iInvoice);
                }
            }
            break;
        }
        iModel.setObjects(iFiltered);
        iTabbedPane.revalidate();
        iTabbedPane.repaint();
    }

    /**
     *
     */
    public SSTableModel getModel() {
        return iModel;
    }

    public JTabbedPane getTabbedPane() {
        return iTabbedPane;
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
        return true;
    }

    /**
     *
     * @param delete
     */
    private void deleteSelected(List<SSSupplierInvoice> delete) {
        if (delete.isEmpty()) {
            return;
        }
        List<SSSupplierInvoice> iCurrentInvoices = getSupplierInvoices(delete);
        if (!hasProcessableSelected(iCurrentInvoices, SSPurchaseContext.getSupplierInvoices())) {
            new SSErrorDialog(getMainFrame(), "supplierinvoiceframe.delete.notallowed");
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(),
                "supplierinvoiceframe.delete");
        int iResponce = iDialog.getResponce();

        if (iResponce == JOptionPane.YES_OPTION) {
            iCurrentInvoices.sort(Comparator.comparing(SSSupplierInvoice::getNumber,
                    Comparator.nullsLast(Integer::compareTo)).reversed());

            for (SSSupplierInvoice iSupplierInvoice : iCurrentInvoices) {
                for (SSPurchaseOrder iPurchaseOrder : Repositories.purchaseOrders().findAll()) {
                    if (iPurchaseOrder.hasInvoice(iSupplierInvoice)) {
                        iPurchaseOrder.setInvoice(null);
                        Repositories.purchaseOrders().update(iPurchaseOrder);
                    }
                }
                if (SSSupplierInvoiceActionPolicy.canDeletePhysically(iSupplierInvoice, SSPurchaseContext.getSupplierInvoices())) {
                    deleteInvoicePhysically(iSupplierInvoice);
                } else if (SSSupplierInvoiceActionPolicy.canUncancel(iSupplierInvoice, SSPurchaseContext.getSupplierInvoices())) {
                    iSupplierInvoice.clearCancelled();
                    SSPurchaseContext.updateSupplierInvoice(iSupplierInvoice);
                } else if (SSSupplierInvoiceActionPolicy.canCancel(iSupplierInvoice)) {
                    iSupplierInvoice.setCancelled();
                    SSPurchaseContext.updateSupplierInvoice(iSupplierInvoice);
                }
            }
            updateFrame();
        }
    }

    private boolean hasProcessableSelected(List<SSSupplierInvoice> delete, List<SSSupplierInvoice> currentInvoices) {
        for (SSSupplierInvoice iSupplierInvoice : delete) {
            if (SSSupplierInvoiceActionPolicy.canDeletePhysically(iSupplierInvoice, currentInvoices)
                    || SSSupplierInvoiceActionPolicy.canUncancel(iSupplierInvoice, currentInvoices)
                    || SSSupplierInvoiceActionPolicy.canCancel(iSupplierInvoice)) {
                return true;
            }
        }
        return false;
    }

    private void deleteInvoicePhysically(SSSupplierInvoice iSupplierInvoice) {
        for (SSPurchaseOrder iPurchaseOrder : Repositories.purchaseOrders().findAll()) {
            if (iPurchaseOrder.hasInvoice(iSupplierInvoice)) {
                iPurchaseOrder.setInvoice(null);
                Repositories.purchaseOrders().update(iPurchaseOrder);
            }
        }
        int iIndex = SSSupplierMath.iInvoicesForSuppliers.get(iSupplierInvoice.getSupplierNr()).indexOf(
                iSupplierInvoice);

        if (iIndex != -1) {
            SSSupplierMath.iInvoicesForSuppliers.get(iSupplierInvoice.getSupplierNr()).remove(
                    iIndex);
        }
        Repositories.supplierInvoices().delete(iSupplierInvoice);
    }

    private SSSupplierInvoice getSupplierInvoice(SSSupplierInvoice iSupplierInvoice) {
        return Repositories.supplierInvoices().findBySupplierInvoice(iSupplierInvoice).orElse(null);
    }

    private List<SSSupplierInvoice> getSupplierInvoices(List<SSSupplierInvoice> iSupplierInvoices) {
        return Repositories.supplierInvoices().findAll(iSupplierInvoices);
    }

    /**
     * Convenience method that updates the supplier invoice frame if it is currently open.
     * Mirrors {@code SSInvoiceFrame.fireTableDataChanged()}.
     */
    public static void fireTableDataChanged() {
        if (cInstance != null) {
            cInstance.updateFrame();
        }
    }

    public void updateFrame() {
        if (SSSupplierInvoiceMath.iSaldoMap == null) {
            SSSupplierInvoiceMath.calculateSaldos();
        }
        iSearchPanel.ApplyFilter(SSPurchaseContext.getSupplierInvoices());
        updateCreditInvoiceButtonState();
        SSProductFrame.fireTableDataChanged();
    }

    public void actionPerformed(ActionEvent e) {
        iTable = null;
        iModel = null;
        iTabbedPane = null;
        cInstance = null;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.gui.supplierinvoice.SSSupplierInvoiceFrame");
        sb.append("{iModel=").append(iModel);
        sb.append(", iSearchPanel=").append(iSearchPanel);
        sb.append(", iTabbedPane=").append(iTabbedPane);
        sb.append(", iTable=").append(iTable);
        sb.append('}');
        return sb.toString();
    }
}
