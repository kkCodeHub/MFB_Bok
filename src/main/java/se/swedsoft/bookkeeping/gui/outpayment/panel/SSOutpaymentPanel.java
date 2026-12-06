package se.swedsoft.bookkeeping.gui.outpayment.panel;


import se.swedsoft.bookkeeping.calc.math.SSOutpaymentMath;
import se.swedsoft.bookkeeping.calc.math.SSSupplierInvoiceMath;
import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.company.panel.SSDefaultAccountPanel;
import se.swedsoft.bookkeeping.gui.outpayment.util.SSOutpaymentRowTableModel;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.SSButtonPanel;
import se.swedsoft.bookkeeping.gui.util.components.SSBigDecimalTextField;
import se.swedsoft.bookkeeping.gui.util.datechooser.SSDateChooser;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.actions.SSDeleteAction;
import se.swedsoft.bookkeeping.gui.util.table.actions.SSTraversalAction;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSSupplierInvoiceCellEditor;
import se.swedsoft.bookkeeping.gui.voucher.util.SSVoucherRowTableModel;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import javax.swing.event.TableModelEvent;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;


/**
 * User: Andreas Lago
 * Date: 2006-apr-07
 * Time: 11:24:03
 */
public class SSOutpaymentPanel {
    private static final int INVOICE_COLUMN_INDEX = 0;
    private static final int KONTERING_TAB_INDEX = 3;

    private SSOutpayment iOutpayment;

    private JPanel iPanel;

    private SSButtonPanel iButtonPanel;

    private SSTable iTable;

    private JFormattedTextField iNumber;

    private SSDateChooser iDate;

    private JTextField iText;

    private JCheckBox iEntered;

    private SSDefaultAccountPanel iDefaultAccounts;

    private SSTable iVoucherTable;

    private JButton iRefreshVoucher;

    private SSBigDecimalTextField iSum;

    private SSTable iDifferenceTable;

    private SSOutpaymentRowTableModel iModel;

    private SSVoucherRowTableModel iVoucherTableModel;

    private SSVoucherRowTableModel iDifferenceTableModel;
    private boolean iVoucherGenerated;
    private boolean iReadOnlyMode;
    private boolean iAutoUpdateDescriptionFromInvoice;
    private final boolean iDebtRefundMode;
    protected JTabbedPane iTabbedPane;
    private ChangeListener iTabbedPaneChangeListener;

    /**
     *
     * @param iDialog
     */
    public SSOutpaymentPanel(SSDialog iDialog) {
        this(iDialog, false);
    }

    /**
     * Creates the panel.
     *
     * @param iDialog         the owning dialog
     * @param pDebtRefundMode true to create an inpayment against supplier invoices with negative saldo
     */
    public SSOutpaymentPanel(SSDialog iDialog, boolean pDebtRefundMode) {
        iDebtRefundMode = pDebtRefundMode;
        iModel = new SSOutpaymentRowTableModel();
        iModel.addColumn(pDebtRefundMode ? SSOutpaymentRowTableModel.COLUMN_SUPPLIERINVOICE_DEBTREFUND
                : SSOutpaymentRowTableModel.COLUMN_SUPPLIERINVOICE, true);
        iModel.addColumn(SSOutpaymentRowTableModel.COLUMN_CURRENCY);
        iModel.addColumn(SSOutpaymentRowTableModel.COLUMN_INVOICE_CURRENCYRATE);
        iModel.addColumn(pDebtRefundMode ? SSOutpaymentRowTableModel.COLUMN_VALUE_DEBTREFUND
                : SSOutpaymentRowTableModel.COLUMN_VALUE);
        iModel.addColumn(SSOutpaymentRowTableModel.COLUMN_CURRENCYRATE, true);
        iModel.addColumn(SSOutpaymentRowTableModel.COLUMN_PAYED, true);
        iModel.addColumn(SSOutpaymentRowTableModel.COLUMN_CURRENCYRATEDIFFERENCE);
        iModel.setupTable(iTable);

        iTable.setDefaultEditor(SSSupplierInvoice.class,
                new SSSupplierInvoiceCellEditor(pDebtRefundMode
                        ? SSSupplierInvoiceMath.getNegativeSaldoInvoices()
                        : SSSupplierInvoiceMath.getInvoicesWithPositiveSaldo()));

        iTable.setColorReadOnly(true);
        iTable.setSingleSelect();
        iTable.setSelectionForeground(Color.BLACK);

        iVoucherTableModel = new SSVoucherRowTableModel();
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_ACCOUNT, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_DESCRIPTION, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_DEBET, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_CREDIT, true);
        iVoucherTableModel.setReadOnlyMode(true);
        iVoucherTableModel.setupTable(iVoucherTable, true);

        iDifferenceTableModel = new SSVoucherRowTableModel();
        iDifferenceTableModel.addColumn(SSVoucherRowTableModel.COLUMN_ACCOUNT, true);
        iDifferenceTableModel.addColumn(SSVoucherRowTableModel.COLUMN_DESCRIPTION, true);
        iDifferenceTableModel.addColumn(SSVoucherRowTableModel.COLUMN_DEBET, true);
        iDifferenceTableModel.addColumn(SSVoucherRowTableModel.COLUMN_CREDIT, true);
        iDifferenceTableModel.setupTable(iDifferenceTable, true);

        new SSTraversalAction(iTable) {
            @Override
            protected Point doTraversal(Point iPosition) {
                if (iPosition.x <= 2) {
                    iPosition.x = 3;
                } else if (iPosition.x <= 4) {
                    iPosition.x = iPosition.x + 1;
                }
                if (iPosition.x == 5) {

                    iPosition.y = iPosition.y + 1;
                    iPosition.x = 0;

                    if (iPosition.y == iModel.getRowCount()) {
                        iButtonPanel.getOkButton().requestFocus();
                        return null;
                    }

                }
                return iPosition;
            }
        };

        new SSDeleteAction(iTable) {
            @Override
            protected Point doDelete(Point iPosition) {
                SSOutpaymentRow iSelected = iModel.getSelectedRow(iTable);

                if (iSelected != null) {

                    SSQueryDialog dialog = new SSQueryDialog(SSMainFrame.getInstance(),
                            SSBundle.getBundle(), "outpaymentframe.deleterow",
                            iSelected.toString());

                    if (dialog.getResponce() != JOptionPane.YES_OPTION) {
                        return null;
                    }

                    iModel.deleteRow(iSelected);
                }
                return iPosition;
            }
        };

        new SSDeleteAction(iDifferenceTable) {
            @Override
            protected Point doDelete(Point iPosition) {
                SSVoucherRow iSelected = iDifferenceTableModel.getSelectedRow(
                        iDifferenceTable);

                if (iSelected != null) {
                    iDifferenceTableModel.deleteRow(iSelected);
                }
                iDifferenceTableModel.fireTableDataChanged();
                return iPosition;
            }
        };

        new SSTraversalAction(iDifferenceTable) {
            @Override
            protected Point doTraversal(Point iPosition) {

                if (iPosition.x == 0) {
                    iPosition.x = iPosition.x + 2;
                } else if (iPosition.x < 3) {
                    iPosition.x = iPosition.x + 1;
                } else if (iPosition.x == 3) {
                    SSVoucherRow iVoucherRow = iDifferenceTableModel.getObject(iPosition.y);

                    iPosition.y = iPosition.y + 1;
                    iPosition.x = 0;

                    setDifferenceToZero(iVoucherRow);

                } else {
                    iPosition.y = iPosition.y + 1;
                    iPosition.x = 0;
                }

                return iPosition;
            }
        };

        iRefreshVoucher.addActionListener(e -> {

                SSVoucher iVoucher = iOutpayment.generateVoucher();

                iVoucherTableModel.setVoucher(iVoucher, false);
                iVoucherGenerated = true;

            });

        iTabbedPaneChangeListener = e -> {
            if (iTabbedPane.getSelectedIndex() == KONTERING_TAB_INDEX) {
                refreshVoucherPreview();
            }
        };
        iTabbedPane.addChangeListener(iTabbedPaneChangeListener);
        iModel.addTableModelListener(this::handleTableModelChange);
        iEntered.setEnabled(false);

        SwingUtilities.invokeLater(() -> iDate.getEditor().getComponent(0).requestFocusInWindow());

        iDate.getEditor().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iText.requestFocusInWindow());
                }
            }
        });

        iText.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> {

                            iTable.requestFocusInWindow();
                            iTable.changeSelection(0, 0, false, false);

                        });
                }
            }
        });

        iButtonPanel.getOkButton().addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_RIGHT) {
                    SwingUtilities.invokeLater(() -> iButtonPanel.getCancelButton().requestFocusInWindow());
                }
            }
        });

        iButtonPanel.getCancelButton().addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_LEFT) {
                    SwingUtilities.invokeLater(() -> iButtonPanel.getOkButton().requestFocusInWindow());
                }
            }
        });

    }

    private void setDifferenceToZero(SSVoucherRow iVoucherRow) {
        BigDecimal iDebet = iVoucherRow.getDebet();
        BigDecimal iCredit = iVoucherRow.getCredit();

        if (iDebet == null && iCredit == null) {
            BigDecimal iDifference = getDifference();

            if (iDifference.signum() < 0) {
                iVoucherRow.setDebet(iDifference.abs());
            } else {
                iVoucherRow.setCredit(iDifference.abs());
            }
        }
        iDifferenceTableModel.fireTableDataChanged();
    }

    /**
     *
     * @return The debet - credit
     */
    private BigDecimal getDifference() {
        BigDecimal iCreditSum = new BigDecimal(0);
        BigDecimal iDebetSum = new BigDecimal(0);

        for (SSVoucherRow iRow : iDifferenceTableModel.getObjects()) {
            if (iRow.getDebet() != null) {
                iDebetSum = iDebetSum.add(iRow.getDebet());
            } else if (iRow.getCredit() != null) {
                iCreditSum = iCreditSum.add(iRow.getCredit());
            }
        }
        return iDebetSum.subtract(iCreditSum);

    }

    /**
     *
     */
    public JPanel getPanel() {
        return iPanel;
    }

    /**
     *
     * @param pActionListener
     */

    public void addOkAction(ActionListener pActionListener) {
        iButtonPanel.addOkActionListener(pActionListener);
    }

    /**
     *
     * @param pActionListener
     */
    public void addCancelAction(ActionListener pActionListener) {
        iButtonPanel.addCancelActionListener(pActionListener);
    }

    /**
     *
     */
    public SSOutpayment getOutpayment() {
        // Inbetalningsdatum
        iOutpayment.setLocalDate(iDate.getLocalDate());
        // Text
        iOutpayment.setText(iText.getText());
        // Standardkonton
        iOutpayment.setDefaultAccounts(iDefaultAccounts.getDefaultAccounts());
        // Bokförd
        iOutpayment.setEntered(iEntered.isSelected());

        // Generate the voucher
        iOutpayment.generateVoucher();

        return iOutpayment;
    }

    /**
     *
     * @param iOutpayment
     */
    public void setOutpayment(SSOutpayment iOutpayment) {
        this.iOutpayment = iOutpayment;

        // Inbetalningsnummer
        iNumber.setValue(iOutpayment.getNumber());
        // Inbetalningsdatum
        iDate.setLocalDate(iOutpayment.getLocalDate());
        // Text
        iText.setText(iOutpayment.getText());
        // Bokförd
        iEntered.setSelected(iOutpayment.isEntered());
        // Standardkonton
        iDefaultAccounts.setDefaultAccounts(iOutpayment.getDefaultAccounts());
        // Kontering
        iVoucherTableModel.setVoucher(iOutpayment.getVoucher(), false);
        // Differens verifikation
        iDifferenceTableModel.setVoucher(iOutpayment.getDifference(), false);

        iModel.setObjects(iOutpayment.getRows());
        iVoucherGenerated = false;

        updateSumFields();
    }

    public boolean isVoucherGenerated() {
        return iVoucherGenerated;
    }

    public boolean isReadOnlyMode() {
        return iReadOnlyMode;
    }

    public void setReadOnlyMode(boolean pReadOnlyMode) {
        iReadOnlyMode = pReadOnlyMode;
        setEditableState(iPanel, !pReadOnlyMode);
        iButtonPanel.getCancelButton().setEnabled(true);
        iButtonPanel.getOkButton().setEnabled(!pReadOnlyMode);
        iEntered.setEnabled(false);
    }

    public void setAutoUpdateDescriptionFromInvoice(boolean pEnableAutoUpdate) {
        iAutoUpdateDescriptionFromInvoice = pEnableAutoUpdate;
        updateDescriptionFromInvoices();
    }

    private void refreshVoucherPreview() {
        if (iOutpayment == null) {
            return;
        }
        SSVoucher iVoucher = iOutpayment.generateVoucher();
        iVoucherTableModel.setVoucher(iVoucher, false);
        iVoucherGenerated = true;
    }

    private void setEditableState(Component pComponent, boolean pEnabled) {
        if (pComponent == null) {
            return;
        }
        if (pComponent instanceof JTextField
                || pComponent instanceof JTextArea
                || pComponent instanceof JCheckBox
                || pComponent instanceof JComboBox
                || pComponent instanceof JTable
                || pComponent instanceof AbstractButton) {
            pComponent.setEnabled(pEnabled);
        }
        if (pComponent instanceof Container) {
            for (Component iChild : ((Container) pComponent).getComponents()) {
                setEditableState(iChild, pEnabled);
            }
        }
    }

    private void handleTableModelChange(TableModelEvent pEvent) {
        updateSumFields();
        if (isInvoiceChange(pEvent)) {
            updateDescriptionFromInvoices();
        }
    }

    private boolean isInvoiceChange(TableModelEvent pEvent) {
        if (!iAutoUpdateDescriptionFromInvoice) {
            return false;
        }
        if (pEvent == null) {
            return true;
        }
        int iEventType = pEvent.getType();
        if (iEventType == TableModelEvent.INSERT || iEventType == TableModelEvent.DELETE) {
            return true;
        }
        if (iEventType == TableModelEvent.UPDATE) {
            int iColumn = pEvent.getColumn();
            return iColumn == INVOICE_COLUMN_INDEX || iColumn == TableModelEvent.ALL_COLUMNS;
        }
        return false;
    }

    private void updateDescriptionFromInvoices() {
        if (!iAutoUpdateDescriptionFromInvoice || iOutpayment == null) {
            return;
        }
        iText.setText((iDebtRefundMode ? iOutpayment.getDebtRefundDescription()
                : iOutpayment.getDefaultDescription()).orElse(""));
    }

    /**
     *
     *
     */
    private void updateSumFields() {
        BigDecimal iSum = iOutpayment == null ? BigDecimal.ZERO : SSOutpaymentMath.getSum(iOutpayment);

        this.iSum.setValue(iSum);
        iButtonPanel.getOkButton().setEnabled(iSum.signum() != 0 && !iReadOnlyMode);
    }

    public void dispose() {

        iPanel.removeAll();
        iPanel = null;
        iButtonPanel.dispose();
        iButtonPanel = null;
        iTable.dispose();
        iTable = null;
        iNumber.removeAll();
        iNumber = null;
        iDate.dispose();
        iDate = null;
        iText.removeAll();
        iText = null;
        iEntered.removeAll();
        iEntered = null;
        iDefaultAccounts.dispose();
        iDefaultAccounts = null;
        iVoucherTable.dispose();
        iVoucherTable = null;
        ActionListener[] iActionListeners = iRefreshVoucher.getActionListeners();

        for (ActionListener iActionListener : iActionListeners) {
            iRefreshVoucher.removeActionListener(iActionListener);
        }
        iRefreshVoucher.removeAll();
        iRefreshVoucher = null;
        if (iTabbedPane != null && iTabbedPaneChangeListener != null) {
            iTabbedPane.removeChangeListener(iTabbedPaneChangeListener);
        }
        iTabbedPane = null;
        iTabbedPaneChangeListener = null;
        iSum = null;
        iDifferenceTable.dispose();
        iDifferenceTable = null;

        iModel = null;
        iVoucherTableModel = null;
        iDifferenceTableModel = null;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.gui.outpayment.panel.SSOutpaymentPanel");
        sb.append("{iButtonPanel=").append(iButtonPanel);
        sb.append(", iDate=").append(iDate);
        sb.append(", iDefaultAccounts=").append(iDefaultAccounts);
        sb.append(", iDifferenceTable=").append(iDifferenceTable);
        sb.append(", iDifferenceTableModel=").append(iDifferenceTableModel);
        sb.append(", iEntered=").append(iEntered);
        sb.append(", iModel=").append(iModel);
        sb.append(", iNumber=").append(iNumber);
        sb.append(", iOutpayment=").append(iOutpayment);
        sb.append(", iPanel=").append(iPanel);
        sb.append(", iRefreshVoucher=").append(iRefreshVoucher);
        sb.append(", iSum=").append(iSum);
        sb.append(", iTable=").append(iTable);
        sb.append(", iText=").append(iText);
        sb.append(", iVoucherTable=").append(iVoucherTable);
        sb.append(", iVoucherTableModel=").append(iVoucherTableModel);
        sb.append('}');
        return sb.toString();
    }
}
