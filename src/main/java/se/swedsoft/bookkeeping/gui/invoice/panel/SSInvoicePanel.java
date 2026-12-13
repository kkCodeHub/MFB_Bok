package se.swedsoft.bookkeeping.gui.invoice.panel;


import se.swedsoft.bookkeeping.calc.math.SSInvoiceMath;
import se.swedsoft.bookkeeping.calc.math.SSProductMath;
import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.data.base.SSSaleRow;
import se.swedsoft.bookkeeping.data.common.*;
import se.swedsoft.bookkeeping.data.system.SSMasterdataContext;
import se.swedsoft.bookkeeping.data.system.SSSalesContext;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.company.panel.SSAdressPanel;
import se.swedsoft.bookkeeping.gui.company.panel.SSDefaultAccountPanel;
import se.swedsoft.bookkeeping.gui.customer.util.SSCustomerTableModel;
import se.swedsoft.bookkeeping.gui.invoice.util.SSInvoiceRowTableModel;
import se.swedsoft.bookkeeping.gui.tender.dialog.SSExchangeRateDialog;
import se.swedsoft.bookkeeping.gui.util.*;
import se.swedsoft.bookkeeping.gui.util.components.SSBigDecimalTextField;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSEditableTableComboBox;
import se.swedsoft.bookkeeping.gui.util.components.SSTableComboBox;
import se.swedsoft.bookkeeping.gui.util.datechooser.SSDateChooser;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInformationDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.model.SSCurrencyTableModel;
import se.swedsoft.bookkeeping.gui.util.model.SSDeliveryTermTableModel;
import se.swedsoft.bookkeeping.gui.util.model.SSDeliveryWayTableModel;
import se.swedsoft.bookkeeping.gui.util.model.SSPaymentTermTableModel;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.actions.SSDeleteAction;
import se.swedsoft.bookkeeping.gui.util.table.actions.SSTraversalAction;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSTaxCodeCellEditor;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSTaxCodeCellRenderer;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableColumn;
import se.swedsoft.bookkeeping.gui.voucher.util.SSVoucherRowTableModel;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import java.awt.*;
import java.awt.event.*;
import java.beans.PropertyChangeListener;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;


/**
 * User: Andreas Lago
 * Date: 2006-mar-24
 * Time: 11:21:13
 */
public class SSInvoicePanel {

    private SSInvoice iInvoice;

    private JPanel iPanel;

    private SSButtonPanel iButtonPanel;

    private JFormattedTextField iNumber;

    private JTextField iOrders;

    private SSBigDecimalTextField iCurrencyRate;

    private SSDateChooser iDate;

    private SSTableComboBox<SSCustomer> iCustomer;

    private JTextField iCustomerName;

    private JCheckBox iTaxFree;

    private SSBigDecimalTextField iDelayInterest;

    private SSAdressPanel iDeliveryAddress;

    private SSAdressPanel iInvoiceAddress;

    private JTextArea iText;

    private JTextField iYourContactPerson;

    private JTextField iOurContactPerson;

    private SSBigDecimalTextField iTaxRate1;

    private SSBigDecimalTextField iTaxRate2;

    private SSBigDecimalTextField iTaxRate3;

    private JTextField iYourOrderNumber;

    private JCheckBox iEuSaleCommodity;

    private JCheckBox iEuSaleYhirdPartCommodity;

    private SSEditableTableComboBox<SSDeliveryWay > iDeliveryWay;

    private SSEditableTableComboBox<SSDeliveryTerm> iDeliveryTerm;

    private SSEditableTableComboBox<SSPaymentTerm > iPaymentTerm;

    private SSEditableTableComboBox<SSCurrency    > iCurrency;

    private SSTable iTable;

    private SSDefaultAccountPanel iDefaultAccounts;

    private SSButton iCurrencyCalculatorButton;

    private SSBigDecimalTextField iNetSum;
    private SSBigDecimalTextField iTaxSum1;
    private SSBigDecimalTextField iTaxSum2;
    private SSBigDecimalTextField iTaxSum3;
    private SSBigDecimalTextField iRoundingSum;
    private SSBigDecimalTextField iTotalSum;

    private JLabel iTaxLabel1;
    private JLabel iTaxLabel2;
    private JLabel iTaxLabel3;

    private JCheckBox iSavecustomerandproducts;

    private SSInvoiceRowTableModel  iModel;

    private SSTable iVoucherTable;

    private SSVoucherRowTableModel iVoucherTableModel;

    private SSDateChooser iPaymentDay;

    private JButton iRefreshVoucher;

    private JCheckBox iEntered;
    private JCheckBox iPrinted;
    private JCheckBox isStockInfluencing;
    private JCheckBox iInterestInvoiced;
    private JTextField iOCRNumber;

    private SSInputVerifier iInputVerifier;
    private boolean iReadOnlyMode;
    private boolean iKonteringPossibleMode;
    private boolean iDueDateManuallyOverridden;
    private boolean iUpdatingInvoiceFields;
    private boolean iUpdatingDueDateField;
    private boolean iVoucherGenerated;

    private static final int KONTERING_TAB_INDEX = 3;
    protected JTabbedPane iTabbedPane;
    private ChangeListener iTabbedPaneChangeListener;
    private JCheckBox iUseInvoiceForDelivery;
    private JCheckBox iPrintSwish;
    private JCheckBox iPrintSubtext;
    private JComboBox<String> iFileSubtext;
    private JComboBox<Integer> iSubtextSize;

    /**
     *
     * @param iOwner
     */
    public SSInvoicePanel(final SSDialog iOwner) {
        iNumber.setFormatterFactory(
                new DefaultFormatterFactory(new NumberFormatter(new DecimalFormat("0"))));
        iNumber.setHorizontalAlignment(JTextField.RIGHT);

        iUseInvoiceForDelivery.addActionListener(e -> iDeliveryAddress.setEnabled(!iUseInvoiceForDelivery.isSelected()));

        iTable.setColorReadOnly(true);
        iTable.setColumnSortingEnabled(false);
        iTable.setSelectionForeground(Color.BLACK);

        iModel = new SSInvoiceRowTableModel();
        // Live-källa för flik "Konton och moms" -> Försäljning, används som fallback
        // när en produkt saknar eget försäljningskonto.
        SSInvoiceRowTableModel.setDocumentDefaultAccounts(iDefaultAccounts::getDefaultAccounts);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_PRODUCT, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_DESCRIPTION, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_UNITPRICE, true);
        iModel.addColumn(new ContributionRateColumn(), false);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_QUANTITY, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_UNIT, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_DISCOUNT, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_SUM, false);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_TAX, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_ACCOUNT, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_PROJECT, true);
        iModel.addColumn(SSInvoiceRowTableModel.COLUMN_RESULTUNIT, true);
        iModel.setupTable(iTable);

        iModel.addTableModelListener(e -> updateSumFields());
        iVoucherTableModel = new SSVoucherRowTableModel();
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_ACCOUNT, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_DESCRIPTION, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_DEBET, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_CREDIT, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_PROJECT, true);
        iVoucherTableModel.addColumn(SSVoucherRowTableModel.COLUMN_RESULTUNIT, true);
        iVoucherTableModel.setReadOnlyMode(true);
        iVoucherTableModel.setupTable(iVoucherTable, true);

        iCustomer.setModel(SSCustomerTableModel.getDropDownModel());
        iCustomer.setSearchColumns(0, 1);
        iCustomer.setAllowCustomValues(true);

        iCustomer.addSelectionListener(
                new SSSelectionListener<>() {
            public void selected(SSCustomer selected) {
                if (selected != null) {
                    iModel.setCustomer(selected);
                    iInvoice.setCustomer(selected);
                    iInvoice.setCurrencyRate(
                            selected.getInvoiceCurrency() == null
                                    ? new BigDecimal(1)
                                    : selected.getInvoiceCurrency().getExchangeRate());
                    if (selected.getDiscount() != null) {
                        for (SSSaleRow iRow : iModel.getObjects()) {
                            iRow.setDiscount(
                                    selected.getDiscount().doubleValue()
                                            == new BigDecimal(0).doubleValue()
                                                    ? null
                                                    : selected.getDiscount());
                        }
                    }
                    setInvoice(iInvoice);
                    updateDueDateFromInvoiceDateAndPaymentTerm();
                }
            }
        });

        new SSTraversalAction(iTable) {
            @Override
            protected Point doTraversal(Point iPosition) {
                if (iPosition.x <= 4) {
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
                SSSaleRow iSelected = iModel.getSelectedRow(iTable);

                if (iSelected != null) {

                    SSQueryDialog dialog = new SSQueryDialog(SSMainFrame.getInstance(),
                            SSBundle.getBundle(), "tenderframe.deleterow",
                            iSelected.toString());

                    if (dialog.getResponce() != JOptionPane.YES_OPTION) {
                        return null;
                    }

                    iModel.deleteRow(iSelected);
                }
                return iPosition;
            }
        };

        iCurrency.getComboBox().setModel(SSCurrencyTableModel.getDropDownModel());
        iCurrency.getComboBox().setSearchColumns(0);
        iCurrency.setEditingFactory(SSCurrencyTableModel.getEditingFactory(iOwner));
        setFileSubtextOptionsAndSelection(null, null);
        setSubtextSizeOptionsAndSelection(null, 1);

        iCurrency.getComboBox().addSelectionListener(
                new SSSelectionListener<>() {
            public void selected(SSCurrency selected) {
                if (selected != null) {
                    iCurrencyRate.setValue(selected.getExchangeRate());
                }

                iModel.fireTableDataChanged();
            }
        });

        iCurrencyRate.addPropertyChangeListener("value", e -> {

                iInvoice.setCurrencyRate(iCurrencyRate.getValue());
                updateSumFields();

            });

        iDeliveryWay.getComboBox().setModel(SSDeliveryWayTableModel.getDropDownModel());
        iDeliveryWay.getComboBox().setSearchColumns(0);
        iDeliveryWay.setEditingFactory(SSDeliveryWayTableModel.getEditingFactory(iOwner));

        iDeliveryTerm.getComboBox().setModel(SSDeliveryTermTableModel.getDropDownModel());
        iDeliveryTerm.getComboBox().setSearchColumns(0);
        iDeliveryTerm.setEditingFactory(SSDeliveryTermTableModel.getEditingFactory(iOwner));

        iPaymentTerm.getComboBox().setModel(SSPaymentTermTableModel.getDropDownModel());
        iPaymentTerm.getComboBox().setSearchColumns(0);
        iPaymentTerm.setEditingFactory(SSPaymentTermTableModel.getEditingFactory(iOwner));

        iPaymentTerm.getComboBox().addSelectionListener(
                new SSSelectionListener<>() {
            public void selected(SSPaymentTerm selected) {
                updateDueDateFromInvoiceDateAndPaymentTerm();
            }
        });

        iDate.addChangeListener(e -> updateDueDateFromInvoiceDateAndPaymentTerm());
        iPaymentDay.addChangeListener(e -> handleManualDueDateChange());

        iTaxRate1.addPropertyChangeListener("value", evt -> {

                // Momssats 1
                iInvoice.setTaxRate1(iTaxRate1.getValue());

                updateTaxTexts();
                updateSumFields();

            });
        iTaxRate2.addPropertyChangeListener("value", evt -> {

                // Momssats 2
                iInvoice.setTaxRate2(iTaxRate2.getValue());
                updateTaxTexts();
                updateSumFields();

            });
        iTaxRate3.addPropertyChangeListener("value", evt -> {

                // Momssats
                iInvoice.setTaxRate3(iTaxRate3.getValue());

                updateTaxTexts();
                updateSumFields();

            });

        /**
         *
         */
        iTaxFree.addActionListener(e -> {

                // Momsfritt
                iInvoice.setTaxFree(iTaxFree.isSelected());

                updateSumFields();

            });

        iCurrencyCalculatorButton.addActionListener(
                e -> {

                        SSCurrency iCompanyCurrency = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getCurrency();
                        SSCurrency iCurrentCurrency = iCurrency.getSelected();

                        if (iCompanyCurrency == null || iCurrentCurrency == null) {
                            new SSInformationDialog(iOwner, "invoiceframe.selectcurrency");
                            return;
                        }
                        SSExchangeRateDialog.showDialog(iOwner, iInvoice, iCompanyCurrency,
                                iCurrentCurrency, iModel);

                    });

        iRefreshVoucher.addActionListener(e -> refreshVoucherPreview());
        iTabbedPaneChangeListener = e -> {
            if (iTabbedPane.getSelectedIndex() == KONTERING_TAB_INDEX) {
                refreshVoucherPreview();
            }
        };
        iTabbedPane.addChangeListener(iTabbedPaneChangeListener);
        SSButtonGroup iGroup = new SSButtonGroup(true);

        iGroup.add(iEuSaleCommodity);
        iGroup.add(iEuSaleYhirdPartCommodity);

        iInputVerifier = new SSInputVerifier();
        iInputVerifier.add(iCustomer);
        iInputVerifier.add(iCustomerName);
        iInputVerifier.addListener(new SSInputVerifier.SSVerifierListener() {
            public void updated(SSInputVerifier iVerifier, boolean iValid) {

                iButtonPanel.getOkButton().setEnabled(iValid && !iReadOnlyMode);
            }
        });
        iSavecustomerandproducts.setSelected(true);
        iEntered.setEnabled(false);
        iPrinted.setEnabled(false);
        addKeyListeners();
    }

    private void checkAndDisableUpdateButton() {
        if (iInvoice != null && (iInvoice.isEntered() || iInvoice.isCancelled())) {
            iRefreshVoucher.setEnabled(false);
        } else {
            iRefreshVoucher.setEnabled(true);
        }
    }

    private void refreshVoucherPreview() {
        if (iInvoice == null) {
            return;
        }
        SSVoucher iVoucher = iInvoice.generateVoucher();
        iVoucherTableModel.setVoucher(iVoucher, false);
        iVoucherGenerated = true;
        if (iKonteringPossibleMode) {
            iButtonPanel.getOkButton().setEnabled(true);
        }
    }

    private void updateDueDateFromInvoiceDateAndPaymentTerm() {
        if (iUpdatingInvoiceFields) {
            return;
        }
        iDueDateManuallyOverridden = false;
        setDueDateField(calculateDueDate(iDate.getLocalDate(), getCurrentPaymentTerm()));
    }

    private LocalDate calculateDueDate(LocalDate pInvoiceDate, SSPaymentTerm pPaymentTerm) {
        if (iInvoice != null && iInvoice.getType() == SSInvoiceType.CASH) {
            return SSMasterdataContext.getPaymentTerm("Kontant")
                    .map(iCashTerm -> iCashTerm.addDaysToLocalDate(pInvoiceDate))
                    .orElse(pInvoiceDate);
        }
        if (pPaymentTerm != null) {
            return pPaymentTerm.addDaysToLocalDate(pInvoiceDate);
        }
        return pInvoiceDate;
    }

    private void setDueDateField(LocalDate pDueDate) {
        iUpdatingDueDateField = true;
        try {
            iPaymentDay.setLocalDate(pDueDate);
        } finally {
            iUpdatingDueDateField = false;
        }
    }

    private void handleManualDueDateChange() {
        if (iUpdatingInvoiceFields || iUpdatingDueDateField) {
            return;
        }
        iDueDateManuallyOverridden = true;
    }

    private SSPaymentTerm getCurrentPaymentTerm() {
        Object value = iPaymentTerm.getComboBox().getValue();
        return value instanceof SSPaymentTerm ? (SSPaymentTerm) value : null;
    }

    private void setDisplayedDueDate(SSInvoice pInvoice) {
        LocalDate invoiceDate = iDate.getLocalDate();
        SSPaymentTerm paymentTerm = pInvoice.getPaymentTerm() != null
                ? pInvoice.getPaymentTerm()
                : getCurrentPaymentTerm();
        LocalDate dueDate = pInvoice.getLocalDueDate();
        if (dueDate == null) {
            dueDate = calculateDueDate(invoiceDate, paymentTerm);
        }
        iDueDateManuallyOverridden = false;
        setDueDateField(dueDate);
    }

    public void dispose() {

        iModel.setCustomer(null);
        iPanel.removeAll();
        iPanel = null;
        iButtonPanel.dispose();
        iButtonPanel = null;
        iTable.dispose();
        iTable = null;
        iNumber.removeAll();
        iNumber = null;
        iOrders.removeAll();
        iOrders = null;
        iCurrencyRate.removeAll();
        iCurrencyRate = null;
        iDate.dispose();
        iDate = null;
        iCustomer.dispose();
        iCustomer = null;
        iCustomerName = null;
        iTaxFree = null;
        iDelayInterest = null;

        iDeliveryAddress = null;

        iInvoiceAddress = null;
        iText.removeAll();
        iText = null;
        iYourContactPerson.removeAll();
        iYourContactPerson = null;
        iOurContactPerson.removeAll();
        iOurContactPerson = null;
        PropertyChangeListener[] iPropertyChangeListeners = iTaxRate1.getPropertyChangeListeners();

        for (PropertyChangeListener iPropertyChangeListener : iPropertyChangeListeners) {
            iTaxRate1.removePropertyChangeListener(iPropertyChangeListener);
        }

        iTaxRate1.removeAll();
        iTaxRate1 = null;
        iPropertyChangeListeners = iTaxRate2.getPropertyChangeListeners();
        for (PropertyChangeListener iPropertyChangeListener : iPropertyChangeListeners) {
            iTaxRate2.removePropertyChangeListener(iPropertyChangeListener);
        }
        iTaxRate2.removeAll();
        iTaxRate2 = null;
        iPropertyChangeListeners = iTaxRate3.getPropertyChangeListeners();
        for (PropertyChangeListener iPropertyChangeListener : iPropertyChangeListeners) {
            iTaxRate3.removePropertyChangeListener(iPropertyChangeListener);
        }
        iYourOrderNumber = null;
        iTaxRate3.removeAll();
        iTaxRate3 = null;
        iEuSaleCommodity.removeAll();
        iEuSaleCommodity = null;
        iEuSaleYhirdPartCommodity.removeAll();
        iEuSaleYhirdPartCommodity = null;
        iDeliveryWay.dispose();
        iDeliveryWay = null;
        iDeliveryTerm.dispose();
        iDeliveryTerm = null;
        iPaymentTerm.dispose();
        iPaymentTerm = null;
        iCurrency.dispose();
        iCurrency = null;
        iDefaultAccounts.dispose();
        iDefaultAccounts = null;
        iCurrencyCalculatorButton.dispose();
        iCurrencyCalculatorButton = null;
        iNetSum.removeAll();
        iNetSum = null;
        iTaxSum1.removeAll();
        iTaxSum1 = null;
        iTaxSum2.removeAll();
        iTaxSum2 = null;
        iTaxSum3.removeAll();
        iTaxSum3 = null;
        iRoundingSum.removeAll();
        iRoundingSum = null;
        iTotalSum.removeAll();
        iTotalSum = null;
        iTaxLabel1 = null;
        iTaxLabel2 = null;
        iTaxLabel3 = null;
        iSavecustomerandproducts = null;
        iModel = null;
        iInputVerifier = null;
        iUseInvoiceForDelivery = null;
        iVoucherTable.dispose();
        iVoucherTable = null;
        iPaymentDay.dispose();
        iPaymentDay = null;
        ActionListener[] iActionListeners = iRefreshVoucher.getActionListeners();

        for (ActionListener iActionListener : iActionListeners) {
            iRefreshVoucher.removeActionListener(iActionListener);
        }
        iRefreshVoucher.removeAll();
        iRefreshVoucher = null;
        iModel = null;
        iVoucherTableModel = null;
        iEntered = null;
        iPrinted = null;
        isStockInfluencing = null;
        iInterestInvoiced = null;
        iOCRNumber = null;
        iInputVerifier = null;
        if (iTabbedPane != null && iTabbedPaneChangeListener != null) {
            iTabbedPane.removeChangeListener(iTabbedPaneChangeListener);
        }
        iTabbedPane = null;
        iTabbedPaneChangeListener = null;
        iUseInvoiceForDelivery = null;
    }

    /**
     *
     */
    public boolean isValid() {
        return iInputVerifier.isValid();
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

    public boolean isReadOnlyMode() {
        return iReadOnlyMode;
    }

    public void setReadOnlyMode(boolean pReadOnlyMode) {
        iKonteringPossibleMode = false;
        iReadOnlyMode = pReadOnlyMode;

        setEditableState(iPanel, !pReadOnlyMode);
        iButtonPanel.getCancelButton().setEnabled(true);
        iButtonPanel.getOkButton().setEnabled(!pReadOnlyMode && isValid());
        iEntered.setEnabled(false);
        iPrinted.setEnabled(false);
    }

    public void setKonteringPossibleMode() {
        iKonteringPossibleMode = true;
        iReadOnlyMode = true;

        setEditableState(iPanel, false);
        iButtonPanel.getCancelButton().setEnabled(true);
        iButtonPanel.getOkButton().setEnabled(false);
        checkAndDisableUpdateButton();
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

    /**
     * @param pOrder
     */
    public void setInvoice(SSInvoice pOrder) {
        iUpdatingInvoiceFields = true;
        try {
            iInvoice = pOrder;

            iVoucherTableModel.setVoucher(iInvoice.getVoucher(), false);

            iModel.setObjects(iInvoice.getRows());

            // Fakturatnummer
            iNumber.setValue(iInvoice.getNumber());
            // Ordernummer
            iOrders.setText(getOrderNumbers(iInvoice));
            // Offertdatum
            iDate.setLocalDate(iInvoice.getLocalDate());
            // Erat ordernummer
            iYourOrderNumber.setText(iInvoice.getYourOrderNumber());
            // Kund nummer
            iCustomer.setText(iInvoice.getCustomerNr());
            for (SSCustomer pCustomer : SSSalesContext.getCustomers()) {
                if (pCustomer.getNumber().equals(iCustomer.getText())) {
                    iModel.setCustomer(pCustomer);
                }
            }
            // Kund namn
            iCustomerName.setText(iInvoice.getCustomerName());
            // Vår kontaktperson:
            iOurContactPerson.setText(iInvoice.getOurContactPerson());
            // Er kontaktperson:
            iYourContactPerson.setText(iInvoice.getYourContactPerson());
            // Dröjsmålsränta
            iDelayInterest.setValue(iInvoice.getDelayInterest());
            // OCR Nummer
            iOCRNumber.setText(iInvoice.getOCRNumber());

            // Valuta
            iCurrency.setSelected(iInvoice.getCurrency());
            // Valutakurs
            iCurrencyRate.setValue(iInvoice.getCurrencyRate());
            // Betalningsvilkor
            iPaymentTerm.setSelected(iInvoice.getPaymentTerm(), false);
            // Förfallodag
            setDisplayedDueDate(iInvoice);
            // Leveransvilkor
            iDeliveryTerm.setSelected(iInvoice.getDeliveryTerm());
            // Leveranssätt
            iDeliveryWay.setSelected(iInvoice.getDeliveryWay());

            // Momsfritt
            iTaxFree.setSelected(iInvoice.getTaxFree());
            // Momssats 1
            iTaxRate1.setValue(iInvoice.getTaxRate1());
            // Momssats 2
            iTaxRate2.setValue(iInvoice.getTaxRate2());
            // Momssats 3
            iTaxRate3.setValue(iInvoice.getTaxRate3());
            // EU-försäljning varor
            iEuSaleCommodity.setSelected(iInvoice.getEuSaleCommodity());
            // EU-försäljning trepart varor
            iEuSaleYhirdPartCommodity.setSelected(iInvoice.getEuSaleThirdPartCommodity());
            // Offerttext
            iText.setText(iInvoice.getText());

            // Fakturaadress
            iInvoiceAddress.setAdress(iInvoice.getInvoiceAddress());
            // Leveransadress
            iDeliveryAddress.setAdress(iInvoice.getDeliveryAddress());
            // Standard konton
            iDefaultAccounts.setDefaultAccounts(iInvoice.getDefaultAccounts());
            // Bokförd
            iEntered.setSelected(iInvoice.isEntered());
            // Utskriven
            iPrinted.setSelected(iInvoice.isPrinted());
            iPrintSwish.setSelected(iInvoice.isPrintSwish());
            iPrintSubtext.setSelected(iInvoice.isPrintSubtext());
            setFileSubtextOptionsAndSelection(iInvoice.getCustomer(), iInvoice.getFileSubtext());
            setSubtextSizeOptionsAndSelection(iInvoice.getCustomer(), iInvoice.getSubtextSize());
            // Lagerför
            isStockInfluencing.setSelected(iInvoice.isStockInfluencing());
            // Räntefakturerad
            iInterestInvoiced.setSelected(iInvoice.isInterestInvoiced());

            updateSumFields();
            updateTaxTexts();

            iUseInvoiceForDelivery.setSelected(
                    iInvoice.getDeliveryAddress().equals(iInvoice.getInvoiceAddress()));

            iDeliveryAddress.setEnabled(!iUseInvoiceForDelivery.isSelected());

            iInputVerifier.update();

            iVoucherGenerated = false;
            checkAndDisableUpdateButton();
        } finally {
            iUpdatingInvoiceFields = false;
        }
    }

    /**
     */
    public SSInvoice getInvoice() {

        // Offertdatum
        iInvoice.setLocalDate(iDate.getLocalDate());
        // Kund nummer
        iInvoice.setCustomerNr(iCustomer.getText());
        // Kund namn
        iInvoice.setCustomerName(iCustomerName.getText());
        // Vår kontaktperson:
        iInvoice.setOurContactPerson(iOurContactPerson.getText());
        // Er kontaktperson:
        iInvoice.setYourContactPerson(iYourContactPerson.getText());
        // Dröjsmålsränta
        iInvoice.setDelayInterest(iDelayInterest.getValue());
        // Erat ordernummer
        iInvoice.setYourOrderNumber(iYourOrderNumber.getText());
        // Valutakurs
        iInvoice.setCurrencyRate(iCurrencyRate.getValue());
        // Betalningsvilkor
        iInvoice.setPaymentTerm(iPaymentTerm.getSelected());
        // Förfallodag
        iInvoice.setLocalDueDate(iPaymentDay.getLocalDate());
        // Leveransvilkor
        iInvoice.setDeliveryTerm(iDeliveryTerm.getSelected());
        // Leveranssätt
        iInvoice.setDeliveryWay(iDeliveryWay.getSelected());
        // EU-försäljning varor
        iInvoice.setEuSaleCommodity(iEuSaleCommodity.isSelected());
        // EU-försäljning trepart varor
        iInvoice.setEuSaleYhirdPartCommodity(iEuSaleYhirdPartCommodity.isSelected());
        // Valuta
        iInvoice.setCurrency(iCurrency.getSelected());

        // Momsfritt
        iInvoice.setTaxFree(iTaxFree.isSelected());
        // Momssats 1
        iInvoice.setTaxRate1(iTaxRate1.getValue());
        // Momssats 2
        iInvoice.setTaxRate2(iTaxRate2.getValue());
        // Momssats
        iInvoice.setTaxRate3(iTaxRate3.getValue());

        iInvoice.setOrderNumbers(iOrders.getText());
        // Offerttext
        iInvoice.setText(iText.getText());

        // Standard konton
        iInvoice.setDefaultAccounts(iDefaultAccounts.getDefaultAccounts());
        // Lagerför
        iInvoice.setStockInfluencing(isStockInfluencing.isSelected());
        // Räntefakturerad
        iInvoice.setInterestInvoiced(iInterestInvoiced.isSelected());
        iInvoice.setPrintSwish(iPrintSwish.isSelected());
        iInvoice.setPrintSubtext(iPrintSubtext.isSelected());
        if (iFileSubtext.getSelectedItem() != null) {
            iInvoice.setFileSubtext((String) iFileSubtext.getSelectedItem());
        }
        if (iSubtextSize.getSelectedItem() != null) {
            iInvoice.setSubtextSize((Integer) iSubtextSize.getSelectedItem());
        }

        // Only generate voucher if not already generated (via Update button)
        if (!iVoucherGenerated) {
            iInvoice.generateVoucher();
        }

        // Fakturaadress
        iInvoice.setInvoiceAddress(iInvoiceAddress.getAddress());
        if (iUseInvoiceForDelivery.isSelected()) {
            // Leveransadress
            iInvoice.setDeliveryAddress(iInvoiceAddress.getAddressCloned());
        } else {
            // Leveransadress
            iInvoice.setDeliveryAddress(iDeliveryAddress.getAddress());
        }

        return iInvoice;

    }

    /**
     *
     */
    public boolean doSaveCustomerAndProducts() {
        return iSavecustomerandproducts.isSelected();
    }

    /**
     * @return true if voucher has been generated via the Update button
     */
    public boolean isVoucherGenerated() {
        return iVoucherGenerated;
    }

    /**
     *
     * @param iInvoice
     */
    private String getOrderNumbers(SSInvoice iInvoice) {
        String iOrderNumbers = iInvoice.getOrderNumbers();

        if (iOrderNumbers == null) {
            List<SSOrder> iOrders = SSInvoiceMath.getOrdersForInvoice(iInvoice);

            if (iOrders.isEmpty()) {
                return "Fakturan har inga ordrar";
            }

            Collections.sort(iOrders, (o1, o2) -> o1.getNumber() - o2.getNumber());

            StringBuilder sb = new StringBuilder();

            for (SSOrder iOrder : iOrders) {

                if (sb.length() > 0) {
                    sb.append(", ");
                }

                sb.append(iOrder.getNumber());
            }
            return sb.toString();
        }

        return iOrderNumbers;
    }

    public void setOrderNumbers(List<SSOrder> iOrders) {
        String iOrdersForInvoice = "";

        for (SSOrder iOrder : iOrders) {
            iOrdersForInvoice += iOrder.getNumber() + ", ";
        }
        iOrdersForInvoice = iOrdersForInvoice.substring(0,
                iOrdersForInvoice.lastIndexOf(", "));
        this.iOrders.setText(iOrdersForInvoice);
    }

    private void setSubtextSizeOptionsAndSelection(SSCustomer iCustomer, int iSelectedSubtextSize) {
        LinkedHashSet<Integer> iOptions = new LinkedHashSet<>();
        Integer[] iCustomerOptions = iCustomer == null
                ? SSCustomer.getSubtextSizeOptions()
                : iCustomer.getAvailableSubtextSizeOptions();

        Collections.addAll(iOptions, iCustomerOptions);

        if (iSelectedSubtextSize > 0) {
            iOptions.add(iSelectedSubtextSize);
        }
        if (iOptions.isEmpty()) {
            iOptions.add(1);
        }

        iSubtextSize.setModel(new DefaultComboBoxModel<>(iOptions.toArray(new Integer[0])));
        selectSubtextSize(iSelectedSubtextSize);
    }

    private void selectSubtextSize(int iSubtextSizeValue) {
        ComboBoxModel iModel = iSubtextSize.getModel();
        for (int i = 0; i < iModel.getSize(); i++) {
            Object iCurrent = iModel.getElementAt(i);
            if (iCurrent instanceof Integer && ((Integer) iCurrent) == iSubtextSizeValue) {
                iSubtextSize.setSelectedItem(iCurrent);
                return;
            }
        }
        iSubtextSize.setSelectedIndex(0);
    }

    private void setFileSubtextOptionsAndSelection(SSCustomer iCustomer, String iSelectedFileSubtext) {
        DefaultComboBoxModel<String> iModel = createFileSubtextModel(iCustomer, iSelectedFileSubtext);
        iFileSubtext.setModel(iModel);

        if (iModel.getSize() == 0) {
            return;
        }

        if (iSelectedFileSubtext != null && !iSelectedFileSubtext.trim().isEmpty()) {
            iFileSubtext.setSelectedItem(iSelectedFileSubtext);
            return;
        }
        iFileSubtext.setSelectedIndex(0);
    }

    private DefaultComboBoxModel<String> createFileSubtextModel(SSCustomer iCustomer, String iSelectedFileSubtext) {
        LinkedHashSet<String> iOptions = new LinkedHashSet<>(SSInvoiceTextFileOptions.getInvoiceTextFileNames());

        if (iCustomer != null && iCustomer.getFileSubtext() != null && !iCustomer.getFileSubtext().trim().isEmpty()) {
            iOptions.add(iCustomer.getFileSubtext());
        }
        if (iSelectedFileSubtext != null && !iSelectedFileSubtext.trim().isEmpty()) {
            iOptions.add(iSelectedFileSubtext);
        }

        return new DefaultComboBoxModel<>(iOptions.toArray(new String[0]));
    }

    /**
     *
     */
    private void updateTaxTexts() {
        SSTaxCodeCellEditor   iEditor = new SSTaxCodeCellEditor();
        SSTaxCodeCellRenderer iRenderer = new SSTaxCodeCellRenderer();

        String iTaxText = SSBundle.getBundle().getString("tenderframe.tax");

        BigDecimal iTaxRate1 = this.iTaxRate1.getValue() == null
                ? new BigDecimal(25)
                : this.iTaxRate1.getValue();
        BigDecimal iTaxRate2 = this.iTaxRate2.getValue() == null
                ? new BigDecimal(12)
                : this.iTaxRate2.getValue();
        BigDecimal iTaxRate3 = this.iTaxRate3.getValue() == null
                ? new BigDecimal(6)
                : this.iTaxRate3.getValue();

        NumberFormat iFormat = NumberFormat.getNumberInstance();

        iEditor.setValue(SSTaxCode.TAXRATE_0, new BigDecimal(0));
        iEditor.setValue(SSTaxCode.TAXRATE_1, iTaxRate1);
        iEditor.setValue(SSTaxCode.TAXRATE_2, iTaxRate2);
        iEditor.setValue(SSTaxCode.TAXRATE_3, iTaxRate3);

        iRenderer.setValue(SSTaxCode.TAXRATE_0, new BigDecimal(0));
        iRenderer.setValue(SSTaxCode.TAXRATE_1, iTaxRate1);
        iRenderer.setValue(SSTaxCode.TAXRATE_2, iTaxRate2);
        iRenderer.setValue(SSTaxCode.TAXRATE_3, iTaxRate3);

        iTaxLabel1.setText(iTaxText + ' ' + iFormat.format(iTaxRate1) + '%');
        iTaxLabel2.setText(iTaxText + ' ' + iFormat.format(iTaxRate2) + '%');
        iTaxLabel3.setText(iTaxText + ' ' + iFormat.format(iTaxRate3) + '%');

        iTable.setDefaultEditor(SSTaxCode.class, iEditor);
        iTable.setDefaultRenderer(SSTaxCode.class, iRenderer);
        iModel.fireTableDataChanged();
    }

    /**
     *
     */
    private void updateSumFields() {
        BigDecimal                 iNetSum = SSInvoiceMath.getNetSum(iInvoice);
        Map<SSTaxCode, BigDecimal> iTaxSum = SSInvoiceMath.getTaxSum(iInvoice);
        BigDecimal                 iTotalSum = SSInvoiceMath.getTotalSum(iInvoice);
        BigDecimal                 iRounding = SSInvoiceMath.getRounding(iInvoice);

        this.iNetSum.setValue(iNetSum);
        iTaxSum1.setValue(iTaxSum.get(SSTaxCode.TAXRATE_1));
        iTaxSum2.setValue(iTaxSum.get(SSTaxCode.TAXRATE_2));
        iTaxSum3.setValue(iTaxSum.get(SSTaxCode.TAXRATE_3));
        if (!se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().isRoundingOff()) {
            iRoundingSum.setValue(iRounding);
        }
        this.iTotalSum.setValue(iTotalSum);
    }

    /**
     *
     * @param iSelected
     */
    public void setSavecustomerandproductsSelected(boolean iSelected) {
        iSavecustomerandproducts.setSelected(iSelected);

    }

    public void addKeyListeners() {

        SwingUtilities.invokeLater(() -> iCustomer.getComponent(0).requestFocusInWindow());

        iCustomer.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iCustomerName.requestFocusInWindow());
                }
            }
        });

        iCustomerName.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iOurContactPerson.requestFocusInWindow());
                }
            }
        });

        iOurContactPerson.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iYourContactPerson.requestFocusInWindow());
                }
            }
        });

        iYourContactPerson.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iDate.getEditor().getComponent(0).requestFocusInWindow());
                }
            }
        });

        iDate.getEditor().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(
                            () -> iPaymentDay.getEditor().getComponent(0).requestFocusInWindow());
                }
            }
        });

        iPaymentDay.getEditor().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(
                            () -> iDeliveryTerm.getComboBox().getComponent(0).requestFocusInWindow());
                }
            }
        });

        iDeliveryTerm.getComboBox().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(
                            () -> iPaymentTerm.getComboBox().getComponent(0).requestFocusInWindow());
                }
            }
        });

        iPaymentTerm.getComboBox().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(
                            () -> iDeliveryWay.getComboBox().getComponent(0).requestFocusInWindow());
                }
            }
        });

        iDeliveryWay.getComboBox().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(
                            () -> iCurrency.getComboBox().getComponent(0).requestFocusInWindow());
                }
            }
        });

        iCurrency.getComboBox().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iCurrencyRate.requestFocusInWindow());
                }
            }
        });

        iCurrencyRate.addKeyListener(new KeyAdapter() {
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

        iNumber.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                SwingUtilities.invokeLater(() -> iCustomer.getComponent(0).requestFocusInWindow());
            }
        });

        iInvoiceAddress.addKeyListeners();
        iDeliveryAddress.addKeyListeners();

        iUseInvoiceForDelivery.addActionListener(e -> {

                if (!iUseInvoiceForDelivery.isSelected()) {
                    iDeliveryAddress.setFocus();
                } else {
                    iInvoiceAddress.setFocus();
                }

            });
    }

    /**
     * Contribution Rate
     */
    private class ContributionRateColumn extends SSTableColumn<SSSaleRow> {

        /**
         *
         */
        public ContributionRateColumn() {
            super(SSBundle.getBundle().getString("salerowtable.column.12"));
        }

        /**
         *
         */
        private BigDecimal getExchangeRate() {
            BigDecimal iValue = iCurrencyRate.getValue();

            if (iValue != null) {
                return iValue;
            }

            SSCurrency iSelected = iCurrency.getSelected();

            if (iSelected != null) {
                return iSelected.getExchangeRate();
            }
            return null;
        }

        /**
         *
         * @param iRow
         * @return the value
         */
        @Override
        public Object getValue(SSSaleRow iRow) {
            SSProduct iProduct = iRow.getProduct();

            if (iProduct == null) {
                return null;
            }

            BigDecimal iInprice = SSProductMath.getInprice(iProduct,
                    iDate.getLocalDate()).orElse(null);
            BigDecimal iUnitprice = iRow.getUnitprice();
            BigDecimal iExchangeRate = getExchangeRate();

            if (iInprice == null || iUnitprice == null) {
                return null;
            }

            if (iExchangeRate != null) {
                return iUnitprice.multiply(iExchangeRate).subtract(iInprice);
            } else {
                return iUnitprice.subtract(iInprice);
            }
        }

        @Override
        public void setValue(SSSaleRow iObject, Object iValue) {}

        @Override
        public Class getColumnClass() {
            return BigDecimal.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.gui.invoice.panel.SSInvoicePanel");
        sb.append("{iButtonPanel=").append(iButtonPanel);
        sb.append(", iCurrency=").append(iCurrency);
        sb.append(", iCurrencyCalculatorButton=").append(iCurrencyCalculatorButton);
        sb.append(", iCurrencyRate=").append(iCurrencyRate);
        sb.append(", iCustomer=").append(iCustomer);
        sb.append(", iCustomerName=").append(iCustomerName);
        sb.append(", iDate=").append(iDate);
        sb.append(", iDefaultAccounts=").append(iDefaultAccounts);
        sb.append(", iDelayInterest=").append(iDelayInterest);
        sb.append(", iDeliveryAddress=").append(iDeliveryAddress);
        sb.append(", iDeliveryTerm=").append(iDeliveryTerm);
        sb.append(", iDeliveryWay=").append(iDeliveryWay);
        sb.append(", iEntered=").append(iEntered);
        sb.append(", iEuSaleCommodity=").append(iEuSaleCommodity);
        sb.append(", iEuSaleYhirdPartCommodity=").append(iEuSaleYhirdPartCommodity);
        sb.append(", iInputVerifier=").append(iInputVerifier);
        sb.append(", iInterestInvoiced=").append(iInterestInvoiced);
        sb.append(", iInvoice=").append(iInvoice);
        sb.append(", iInvoiceAddress=").append(iInvoiceAddress);
        sb.append(", iModel=").append(iModel);
        sb.append(", iNetSum=").append(iNetSum);
        sb.append(", iNumber=").append(iNumber);
        sb.append(", iOCRNumber=").append(iOCRNumber);
        sb.append(", iOrders=").append(iOrders);
        sb.append(", iOurContactPerson=").append(iOurContactPerson);
        sb.append(", iPanel=").append(iPanel);
        sb.append(", iPaymentDay=").append(iPaymentDay);
        sb.append(", iPaymentTerm=").append(iPaymentTerm);
        sb.append(", iPrinted=").append(iPrinted);
        sb.append(", iRefreshVoucher=").append(iRefreshVoucher);
        sb.append(", iRoundingSum=").append(iRoundingSum);
        sb.append(", iSavecustomerandproducts=").append(iSavecustomerandproducts);
        sb.append(", isStockInfluencing=").append(isStockInfluencing);
        sb.append(", iTable=").append(iTable);
        sb.append(", iTaxFree=").append(iTaxFree);
        sb.append(", iTaxLabel1=").append(iTaxLabel1);
        sb.append(", iTaxLabel2=").append(iTaxLabel2);
        sb.append(", iTaxLabel3=").append(iTaxLabel3);
        sb.append(", iTaxRate1=").append(iTaxRate1);
        sb.append(", iTaxRate2=").append(iTaxRate2);
        sb.append(", iTaxRate3=").append(iTaxRate3);
        sb.append(", iTaxSum1=").append(iTaxSum1);
        sb.append(", iTaxSum2=").append(iTaxSum2);
        sb.append(", iTaxSum3=").append(iTaxSum3);
        sb.append(", iText=").append(iText);
        sb.append(", iTotalSum=").append(iTotalSum);
        sb.append(", iUseInvoiceForDelivery=").append(iUseInvoiceForDelivery);
        sb.append(", iVoucherTable=").append(iVoucherTable);
        sb.append(", iVoucherTableModel=").append(iVoucherTableModel);
        sb.append(", iYourContactPerson=").append(iYourContactPerson);
        sb.append(", iYourOrderNumber=").append(iYourOrderNumber);
        sb.append('}');
        return sb.toString();
    }
}
