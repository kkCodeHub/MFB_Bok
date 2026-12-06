package se.swedsoft.bookkeeping.gui.inpayment;


import se.swedsoft.bookkeeping.data.SSInpayment;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.inpayment.panel.SSInpaymentSearchPanel;
import se.swedsoft.bookkeeping.gui.inpayment.util.SSInpaymentTableModel;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSMenuButton;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInformationDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.frame.SSDefaultTableFrame;
import se.swedsoft.bookkeeping.gui.util.model.SSDefaultTableModel;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.print.SSReportFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:47:21
 */
public class SSInpaymentFrame extends SSDefaultTableFrame {

    private static SSInpaymentFrame cInstance;

    /**
     *
     * @param pMainFrame
     * @param pWidth
     * @param pHeight
     */
    public static void showFrame(SSMainFrame pMainFrame, int pWidth, int pHeight) {
        if (cInstance == null || SSInpaymentFrame.cInstance.isClosed()) {
            cInstance = new SSInpaymentFrame(pMainFrame, pWidth, pHeight);
        }
        SSInpaymentFrame.cInstance.setVisible(true);
        SSInpaymentFrame.cInstance.deIconize();
    }

    /**
     *
     * @return The SSNewCompanyFrame
     */
    public static SSInpaymentFrame getInstance() {
        return cInstance;
    }

    private SSTable iTable;

    private SSInpaymentTableModel iModel;

    private SSInpaymentSearchPanel iSearchPanel;

    /**
     * Constructor.
     *
     * @param pMainFrame The main frame.
     * @param width     The width of the frame.
     * @param height    The height of the frame.
     */
    private SSInpaymentFrame(SSMainFrame pMainFrame, int width, int height) {
        super(pMainFrame, SSBundle.getBundle().getString("inpaymentframe.title"), width,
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
        SSButton iButton = new SSButton("ICON_NEWITEM", "inpaymentframe.newbutton",
                e -> SSInpaymentDialog.newDialog(getMainFrame(), iModel));

        toolBar.add(iButton);

        // Debt refund (outpayment)
        // ***************************
        iButton = new SSButton("ICON_COINS24", "inpaymentframe.refundbutton",
                e -> SSInpaymentDialog.newDebtRefundDialog(getMainFrame(), iModel));

        toolBar.add(iButton);

        // Edit
        // ***************************
        iButton = new SSButton("ICON_EDITITEM", "inpaymentframe.editbutton",
                e -> {

                        SSInpayment iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber = null;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getInpayment(iSelected);
                        }
                        if (iSelected != null) {
                            SSInpaymentDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(), "inpaymentframe.inpaymentgone",
                                    iNumber);
                        }

                    });
        iTable.addSelectionDependentComponent(iButton);
        toolBar.add(iButton);
        toolBar.addSeparator();

        // Delete
        // ***************************
        iButton = new SSButton("ICON_DELETEITEM", "inpaymentframe.deletebutton",
                e -> {


                        int[] selected = iTable.getSelectedRows();
                        List<SSInpayment> toDelete = iModel.getObjects(selected);

                        deleteSelectedInpayment(toDelete);

                    });
        iTable.addSelectionDependentComponent(iButton);
        toolBar.add(iButton);
        toolBar.addSeparator();

        // Print
        // ***************************
        SSMenuButton<SSButton> iMenuButton = new SSMenuButton<>("ICON_PRINT",
                "inpaymentframe.printbutton");

        iMenuButton.add("inpaymentframe.print.inpaymentlist", e -> SSReportFactory.InpaymentList(getMainFrame()));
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

        iModel = new SSInpaymentTableModel();

        iTable = new SSTable();

        iTable.setModel(iModel);

        SSInpaymentTableModel.setupTable(iTable);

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

                        SSInpayment iSelected = iModel.getSelectedRow(iTable);
                        Integer iNumber;

                        if (iSelected != null) {
                            iNumber = iSelected.getNumber();
                            iSelected = getInpayment(iSelected);
                        } else {
                            return;
                        }
                        if (iSelected != null) {
                            SSInpaymentDialog.editDialog(getMainFrame(), iSelected, iModel);
                        } else {
                            new SSErrorDialog(getMainFrame(), "inpaymentframe.inpaymentgone",
                                    iNumber);
                        }

                    });

        iSearchPanel = new SSInpaymentSearchPanel(iModel);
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
        String iJournalColumnName = SSBundle.getBundle().getString("inpaymenttable.column.5");

        if (!iJournalColumnName.equals(iTable.getColumnName(iColumn))) {
            return;
        }
        iTable.setRowSelectionInterval(iRow, iRow);

        SSInpayment iSelected = iModel.getSelectedRow(iTable);
        Integer iJournalNumber = iSelected == null
                ? null
                : SSReportFactory.parseCustomerJournalNumber(iSelected.getJournalNumbers());

        if (iJournalNumber == null) {
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(), SSBundle.getBundle(),
                "inpaymentjournal.dialog.recreate", iJournalNumber);

        if (iDialog.getResponce() == JOptionPane.YES_OPTION) {
            SSReportFactory.reprintInpaymentJournal(getMainFrame(), iJournalNumber);
        }
    }

    /**
     *
     */
    public SSDefaultTableModel<SSInpayment> getModel() {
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
    private void deleteSelectedInpayment(List<SSInpayment> delete) {
        if (delete.isEmpty()) {
            return;
        }
        SSQueryDialog iDialog = new SSQueryDialog(getMainFrame(), "inpaymentframe.delete");
        int iResponce = iDialog.getResponce();

        if (iResponce == JOptionPane.YES_OPTION) {
            boolean iBlockedDelete = false;
            for (SSInpayment iInpayment : delete) {
                    SSInpayment iCurrentInpayment = getInpayment(iInpayment);

                    if (iCurrentInpayment == null) {
                        // The row may still be visible if trigger refresh has not run yet.
                        iModel.delete(iInpayment);
                        continue;
                    }
                    if (iCurrentInpayment.isEntered()) {
                        iBlockedDelete = true;
                        continue;
                    }

                    Repositories.inpayments().delete(iCurrentInpayment);
                    iModel.delete(iInpayment);
            }
            if (iBlockedDelete) {
                SSInformationDialog.showDialog(getMainFrame(), "inpaymentframe.deletelocked");
            }
        }
    }

    private SSInpayment getInpayment(SSInpayment iInpayment) {
        return Repositories.inpayments().findByInpayment(iInpayment).orElse(null);
    }

    public static void fireTableDataChanged() {
        if (cInstance != null) {
            cInstance.updateFrame();
        }
    }

    public void updateFrame() {
        iSearchPanel.ApplyFilter();
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.gui.inpayment.SSInpaymentFrame");
        sb.append("{iModel=").append(iModel);
        sb.append(", iSearchPanel=").append(iSearchPanel);
        sb.append(", iTable=").append(iTable);
        sb.append('}');
        return sb.toString();
    }
}
