package se.swedsoft.bookkeeping.gui.outpayment;


import se.swedsoft.bookkeeping.data.SSOutpayment;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.outpayment.panel.SSOutpaymentSearchPanel;
import se.swedsoft.bookkeeping.gui.outpayment.util.SSOutpaymentTableModel;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSMenuButton;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInformationDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.frame.SSDefaultTableFrame;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableModel;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.print.SSReportFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:47:21
 */
public class SSOutpaymentFrame extends SSDefaultTableFrame {

    private static SSOutpaymentFrame cInstance;

    /**
     *
     * @param pMainFrame
     * @param pWidth
     * @param pHeight
     */
    public static void showFrame(SSMainFrame pMainFrame, int pWidth, int pHeight) {
        if (cInstance == null || SSOutpaymentFrame.cInstance.isClosed()) {
            cInstance = new SSOutpaymentFrame(pMainFrame, pWidth, pHeight);
        }
        SSOutpaymentFrame.cInstance.setVisible(true);
        SSOutpaymentFrame.cInstance.deIconize();
        SSOutpaymentFrame.cInstance.updateFrame();
    }

    /**
     *
     * @return The SSNewCompanyFrame
     */
    public static SSOutpaymentFrame getInstance() {
        return cInstance;
    }

    private SSTable iTable;

    private SSOutpaymentTableModel iModel;

    private SSOutpaymentSearchPanel iSearchPanel;

    /**
     * Constructor.
     *
     * @param pMainFrame The main frame.
     * @param width     The width of the frame.
     * @param height    The height of the frame.
     */
    private SSOutpaymentFrame(SSMainFrame pMainFrame, int width, int height) {
        super(pMainFrame, SSBundle.getBundle().getString("outpaymentframe.title"), width,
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
        SSButton iButton = new SSButton("ICON_NEWITEM", "outpaymentframe.newbutton",
                e -> SSOutpaymentDialog.newDialog(getMainFrame(), iModel));

        toolBar.add(iButton);

        // New debt refund (inpayment of negative supplier invoice saldo)
        // ***************************
        iButton = new SSButton("ICON_COINS24", "outpaymentframe.refundbutton",
                e -> SSOutpaymentDialog.newDebtRefundDialog(getMainFrame(), iModel));

        toolBar.add(iButton);

        // Edit
        // ***************************
        iButton = new SSButton("ICON_EDITITEM", "outpaymentframe.editbutton",
                e -> {

                        SSOutpayment iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getOutpayment(iSelected);
                        }
                        if (iSelected != null) {
                            SSOutpaymentDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(), "outpaymentframe.outpaymentgone",
                                    iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        toolBar.add(iButton);
        toolBar.addSeparator();

        // Delete
        // ***************************
        iButton = new SSButton("ICON_DELETEITEM", "outpaymentframe.deletebutton",
                e -> {

                        int[] selected = iTable.getSelectedRows();
                        List<SSOutpayment> toDelete = iModel.getObjects(selected);

                        deleteSelected(toDelete);

                    });
        iTable.addSelectionDependentComponent(iButton);
        toolBar.add(iButton);

        // Print
        // ***************************
        SSMenuButton<SSButton> iMenuButton = new SSMenuButton<>("ICON_PRINT",
                "outpaymentframe.printbutton");

        iMenuButton.add("outpaymentframe.print.outaymentlist", e -> SSReportFactory.OutpaymentList(getMainFrame()));
        toolBar.add(iMenuButton);

        return toolBar;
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
        String iJournalColumnName = SSBundle.getBundle().getString("outpaymenttable.column.5");

        if (!iJournalColumnName.equals(iTable.getColumnName(iColumn))) {
            return;
        }
        iTable.setRowSelectionInterval(iRow, iRow);

        SSOutpayment iSelected = iModel.getSelectedRow(iTable);
        Integer iJournalNumber = iSelected == null
                ? null
                : SSReportFactory.parseCustomerJournalNumber(iSelected.getJournalNumbers());

        if (iJournalNumber == null) {
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(), SSBundle.getBundle(),
                "outpaymentjournal.dialog.recreate", iJournalNumber);

        if (iDialog.getResponce() == JOptionPane.YES_OPTION) {
            SSReportFactory.reprintOutpaymentJournal(getMainFrame(), iJournalNumber);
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
        iTable = new SSTable();

        iModel = new SSOutpaymentTableModel();
        iModel.addColumn(SSOutpaymentTableModel.COLUMN_ENTERED);
        iModel.addColumn(SSOutpaymentTableModel.COLUMN_NUMBER);
        iModel.addColumn(SSOutpaymentTableModel.COLUMN_JOURNALNR);
        iModel.addColumn(SSOutpaymentTableModel.COLUMN_DATE);
        iModel.addColumn(SSOutpaymentTableModel.COLUMN_TEXT);
        iModel.addColumn(SSOutpaymentTableModel.COLUMN_SUM);
        iModel.setupTable(iTable);
        SSOutpaymentTableModel.setupStatusTable(iTable);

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
        iTable.addDblClickListener(
                e -> {

                        SSOutpayment iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getOutpayment(iSelected);
                        } else {
                            return;
                        }
                        if (iSelected != null) {
                            SSOutpaymentDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(), "outpaymentframe.outpaymentgone",
                                    iNumber);
                        }

                    });

        JPanel iPanel = new JPanel();

        iSearchPanel = new SSOutpaymentSearchPanel(iModel);
        iPanel.setLayout(new BorderLayout());

        iPanel.add(iSearchPanel, BorderLayout.NORTH);
        iPanel.add(new JScrollPane(iTable), BorderLayout.CENTER);
        iPanel.setBorder(BorderFactory.createEmptyBorder(2, 2, 4, 2));

        return iPanel;
    }

    /**
     *
     */
    public SSTableModel<SSOutpayment> getModel() {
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
        return true;
    }

    /**
     *
     * @param delete
     */
    private void deleteSelected(List<SSOutpayment> delete) {
        if (delete.isEmpty()) {
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(), "outpaymentframe.delete");
        int iResponce = iDialog.getResponce();

        if (iResponce == JOptionPane.YES_OPTION) {
            boolean iBlockedDelete = false;
            for (SSOutpayment iOutpayment : delete) {
                SSOutpayment iCurrentOutpayment = getOutpayment(iOutpayment);

                if (iCurrentOutpayment == null) {
                    // The row may still be visible if trigger refresh has not run yet.
                    iModel.delete(iOutpayment);
                    continue;
                }
                if (iCurrentOutpayment.isEntered()) {
                    iBlockedDelete = true;
                    continue;
                }

                Repositories.outpayments().delete(iCurrentOutpayment);
                iModel.delete(iOutpayment);
            }
            if (iBlockedDelete) {
                SSInformationDialog.showDialog(getMainFrame(), "outpaymentframe.deletelocked");
            }
        }
    }

    private SSOutpayment getOutpayment(SSOutpayment iOutpayment) {
        return Repositories.outpayments().findByOutpayment(iOutpayment).orElse(null);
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

        sb.append("se.swedsoft.bookkeeping.gui.outpayment.SSOutpaymentFrame");
        sb.append("{iModel=").append(iModel);
        sb.append(", iSearchPanel=").append(iSearchPanel);
        sb.append(", iTable=").append(iTable);
        sb.append('}');
        return sb.toString();
    }
}
