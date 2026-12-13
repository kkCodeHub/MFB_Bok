package se.swedsoft.bookkeeping.gui.product.panel;


import se.swedsoft.bookkeeping.calc.math.SSProductMath;
import se.swedsoft.bookkeeping.calc.math.SSProductQuantityValidator;
import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.common.SSTaxCode;
import se.swedsoft.bookkeeping.data.common.SSUnit;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSProjectContext;
import se.swedsoft.bookkeeping.data.system.SSResultUnitContext;
import se.swedsoft.bookkeeping.data.system.SSPurchaseContext;
import se.swedsoft.bookkeeping.gui.product.util.SSProductRowTableModel;
import se.swedsoft.bookkeeping.gui.project.util.SSProjectTableModel;
import se.swedsoft.bookkeeping.gui.resultunit.util.SSResultUnitTableModel;
import se.swedsoft.bookkeeping.gui.supplier.util.SSSupplierTableModel;
import se.swedsoft.bookkeeping.gui.util.SSButtonPanel;
import se.swedsoft.bookkeeping.gui.util.SSInputVerifier;
import se.swedsoft.bookkeeping.gui.util.SSQuantityPresentationUtil;
import se.swedsoft.bookkeeping.gui.util.SSSelectionListener;
import se.swedsoft.bookkeeping.gui.util.components.*;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.model.SSAccountTableModel;
import se.swedsoft.bookkeeping.gui.util.model.SSDefaultTableModel;
import se.swedsoft.bookkeeping.gui.util.model.SSTaxCodeTableModel;
import se.swedsoft.bookkeeping.gui.util.model.SSUnitTableModel;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSearchable;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSProductCellEditor;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:55:12
 */
public class SSProductPanel {

    private JPanel iPanel;

    private SSButtonPanel iButtonPanel;

    private SSProduct iProduct;

    private JTextField iProductNr;

    private JTextField iDescription;

    private SSCurrencyTextField iUnitprice;

    private SSTableComboBox<SSTaxCode> iTax;

    private SSCurrencyTextField iPurchasePrice;

    private SSBigDecimalTextField iWeight;

    private SSBigDecimalTextField iVolume;

    private SSEditableTableComboBox<SSUnit> iUnit;

    private SSTableComboBox<SSAccount> iPurchaseAccount;

    private SSTableComboBox<SSAccount> iSellingAccount;

    private SSTableComboBox<SSNewProject> iProject;

    private SSTableComboBox<SSNewResultUnit> iResultUnit;

    private JCheckBox iExpired;

    private JCheckBox iStockGoods;

    private JCheckBox iOnlyWholeQuantity;

    private SSBigDecimalTextField iOrderpoint;

    private SSBigDecimalTextField iOrdercount;

    private JTextField iWarehouseLocation;

    private SSTableComboBox<SSSupplier> iSupplier;

    private JTextField iSupplierProductNr;

    private SSCurrencyTextField iFreight;

    private JButton iCalculateButton;

    private JTextField iSellingAccountDescription;

    private JTextField iPurchaseAccountDescription;

    private JTextField iProjectDescription;

    private JTextField iResultUnitDescription;

    private SSLocalizedTextField iDescriptions;

    private SSTable iParcel;

    private final SSDefaultTableModel<SSProductRow> iParcelModel;

    private JLabel iVolumeUnit;

    private JLabel iWeightUnit;

    private JButton iDeleteParcelButton;

    private JButton iUpdateContributionButton;

    private SSCurrencyTextField iInprice;

    private SSCurrencyTextField iContribution;

    private SSBigDecimalTextField iContributionRate;

    private final SSInputVerifier iInputVerifier;
    private SSBigDecimalTextField iStockPrice;

    /**
     * Creates a product panel.
     *
     * @param iOwner parent dialog
     * @param iEdit {@code true} when editing an existing product
     */
     public SSProductPanel(final SSDialog iOwner, boolean iEdit) {
         iProductNr.setEnabled(!iEdit);

         iParcelModel = new SSProductRowTableModel();
         iParcelModel.addDeleteAction(iParcel);
         iParcelModel.addTableModelListener(e -> updateCalculateButtonState());

         iParcel.setModel(iParcelModel);
        iParcel.setColorReadOnly(true);
         iParcel.setSelectionForeground(Color.BLACK);

        iParcel.setDefaultEditor(SSProduct.class,
                new SSProductCellEditor(SSProductMath.getNormalProducts(), false));

        SSNewCompany iCompany = SSCompanyYearContext.getCurrentCompany();

        if (iCompany != null) {
            iVolumeUnit.setText(iCompany.getVolumeUnit());
            iWeightUnit.setText(iCompany.getWeightUnit());
        }

        iSupplier.setModel(SSSupplierTableModel.getDropDownModel());
        iSupplier.setSearchColumns(0);

        iOrderpoint.setValue(BigDecimal.ZERO);
        iOrdercount.setValue(BigDecimal.ZERO);

        iSellingAccount.setModel(SSAccountTableModel.getDropDownModel());
        iSellingAccount.setSearchColumns(0);
        iSellingAccount.addSelectionListener(selected -> {
            SSAccount iSelected = iSellingAccount.getSelectedOrNull();
            iSellingAccountDescription.setText(iSelected == null ? "" : iSelected.getDescription());
        });
        // Inget konto ska vara förvalt vid panelskapande (varken för ny eller
        // befintlig produkt) - setProduct() ansvarar för att sätta rätt värde
        // (eller lämna tomt) för den aktuella produkten.
        iSellingAccount.setSelected(null, true);

        iPurchaseAccount.setModel(SSAccountTableModel.getDropDownModel());
        iPurchaseAccount.setSearchColumns(0);
        iPurchaseAccount.addSelectionListener(selected -> {
            SSAccount iSelected = iPurchaseAccount.getSelectedOrNull();
            iPurchaseAccountDescription.setText(iSelected == null ? "" : iSelected.getDescription());
        });
        // Inget konto ska vara förvalt vid panelskapande, se motsvarande
        // kommentar för iSellingAccount ovan.
        iPurchaseAccount.setSelected(null, true);

         iProject.setModel(SSProjectTableModel.getDropDownModel());
         iProject.setSearchColumns(0);
        iProject.addSelectionListener(selected -> {
            SSNewProject iSelected = iProject.getSelected();

            if (iProject.getText() != null && !iProject.getText().isEmpty()) {
                iProjectDescription.setText(iSelected == null ? "" : iSelected.getName());
            } else {
                iProjectDescription.setText(null);
            }
        });

        iProject.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    iProject.cancelCellEditing();
                    iProject.setSelected(null);

                    iProjectDescription.setText(null);
                }
            }
        });
        iResultUnit.setModel(SSResultUnitTableModel.getDropDownModel());
        iResultUnit.setSearchColumns(0);
        iResultUnit.addSelectionListener(selected -> {
            SSNewResultUnit iSelected = iResultUnit.getSelected();

            if (iResultUnit.getText() != null && !iResultUnit.getText().isEmpty()) {
                iResultUnitDescription.setText(iSelected == null ? "" : iSelected.getName());
            } else {
                iResultUnitDescription.setText(null);
            }
        });
        iResultUnit.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    iResultUnit.cancelCellEditing();
                    iResultUnit.setSelected(null);
                    iResultUnitDescription.setText(null);
                }
            }
        });

        iTax.setModel(SSTaxCodeTableModel.getDropDownModel());
        iTax.setSearchColumns(0);

        iUnit.getComboBox().setModel(SSUnitTableModel.getDropDownModel());
        iUnit.getComboBox().setSearchColumns(0);
        iUnit.setEditingFactory(SSUnitTableModel.getEditingFactory(iOwner));

        iCalculateButton.addActionListener(e -> calculateFields());

        iDeleteParcelButton.addActionListener(e -> {

                iProduct.getParcelRows().clear();

                iParcelModel.fireTableDataChanged();
                updateCalculateButtonState();

            });

        iUpdateContributionButton.addActionListener(e -> {

                getProduct();

                updateContribution();

            });

        iInputVerifier = new SSInputVerifier();

        iInputVerifier.add(iProductNr);
        iInputVerifier.add(iUnitprice);
        iInputVerifier.addListener((iVerifier, iValid) -> updateOkButtonState());

        DocumentListener iQuantityListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateOkButtonState();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateOkButtonState();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateOkButtonState();
            }
        };
        iOrderpoint.getDocument().addDocumentListener(iQuantityListener);
        iOrdercount.getDocument().addDocumentListener(iQuantityListener);
        iOnlyWholeQuantity.addActionListener(e -> updateOkButtonState());

        iDescriptions.addLocale(Locale.forLanguageTag("sv"), "Svenska:");
        iDescriptions.addLocale(Locale.forLanguageTag("en"), "Engelska:");

        NumberFormat iFormat = NumberFormat.getNumberInstance();

        iFormat.setMinimumFractionDigits(2);
        iFormat.setMaximumFractionDigits(2);
        iFormat.setGroupingUsed(false);

        NumberFormatter iFormatter = new NumberFormatter(iFormat);

        iFormatter.setFormat(iFormat);

        iContributionRate.setFormatterFactory(new DefaultFormatterFactory(iFormatter));


        addKeyListeners();

    }

    /**
     * Validates required product input fields.
     *
     * @return {@code true} when current input passes validation
     */
    public boolean isValid() {
        return iInputVerifier.isValid() && isQuantityValid(iOrderpoint) && isQuantityValid(iOrdercount);
    }

    /**
     * Checks that a quantity field holds a whole number when the product only accepts whole quantities.
     *
     * @param pField the order point or order count field
     * @return {@code true} when the value is allowed for the product
     */
    private boolean isQuantityValid(SSBigDecimalTextField pField) {
        if (!iOnlyWholeQuantity.isSelected()) {
            return true;
        }
        BigDecimal iValue = pField.getValue();
        return iValue == null
                || SSProductQuantityValidator.isWholeQuantity(SSQuantityPresentationUtil.toStoredTenths(iValue));
    }

    private void updateOkButtonState() {
        boolean iOrderpointValid = isQuantityValid(iOrderpoint);
        boolean iOrdercountValid = isQuantityValid(iOrdercount);

        iOrderpoint.setForeground(iOrderpointValid ? Color.BLACK : Color.RED);
        iOrdercount.setForeground(iOrdercountValid ? Color.BLACK : Color.RED);
        iButtonPanel.getOkButton().setEnabled(
                iInputVerifier.isValid() && iOrderpointValid && iOrdercountValid);
    }

    /**
     *
     */
    private void updateContribution() {
        BigDecimal iInprice = SSProductMath.getInprice(iProduct).orElse(null);
        BigDecimal iContribution = SSProductMath.getContribution(iProduct).orElse(null);
        BigDecimal iContributionRate = SSProductMath.getContributionRate(iProduct).orElse(null);

        if (iInprice != null) {
            this.iInprice.setValue(iInprice);
            this.iContribution.setValue(iContribution);
            this.iContributionRate.setValue(iContributionRate);
        } else {
            this.iInprice.setValue(new BigDecimal(0));
            this.iContribution.setValue(iProduct.getSellingPrice());
            this.iContributionRate.setValue(new BigDecimal(100));
        }
    }

    /**
     * Populates the panel from a product object.
     *
     * @param pProduct product to edit in the panel
     */
    public void setProduct(SSProduct pProduct) {
        iProduct = pProduct;

        iProductNr.setText(iProduct.getNumber());
        iDescription.setText(iProduct.getDescription());
        iUnitprice.setValue(iProduct.getSellingPrice());
        iTax.setSelected(iProduct.getTaxCode());
        iPurchasePrice.setValue(iProduct.getPurchasePrice());
        iStockPrice.setValue(iProduct.getStockPrice());
        iFreight.setValue(iProduct.getUnitFreight());
        iWeight.setValue(iProduct.getWeight());
        iVolume.setValue(iProduct.getVolume());
        iUnit.setSelected(iProduct.getUnit());
        iExpired.setSelected(iProduct.isExpired());
        iStockGoods.setSelected(iProduct.isStockProduct());
        iOnlyWholeQuantity.setSelected(iProduct.isOnlyWholeQuantity());
        iOrderpoint.setValue(SSQuantityPresentationUtil.toDisplayQuantity(iProduct.getOrderpoint()));
        iOrdercount.setValue(SSQuantityPresentationUtil.toDisplayQuantity(iProduct.getOrdercount()));
        iWarehouseLocation.setText(iProduct.getWarehouseLocation());
        iSupplierProductNr.setText(iProduct.getSupplierProductNr());
        iSupplier.setSelected(iProduct.getSupplier(SSPurchaseContext.getSuppliers()));

        // Beskrivningar på alternativa språk
        iDescriptions.setValues(iProduct.getDescriptions());

        SSAccountPlan iAccountPlan = SSAccountingContext.getCurrentAccountPlan();

        // Sätt kontona explicit till null om produkten saknar konto, i stället
        // för att gå via iAccountPlan.getAccount(null) (vilket skulle göra
        // nollställningen beroende av att iAccountPlan inte är null).
        Integer iSellingAccountNr = iProduct.getDefaultAccount(SSDefaultAccount.Sales);
        if (iSellingAccountNr == null) {
            iSellingAccount.setSelected(null, true);
        } else if (iAccountPlan != null) {
            iSellingAccount.setSelected(iAccountPlan.getAccount(iSellingAccountNr), true);
        }

        Integer iPurchaseAccountNr = iProduct.getDefaultAccount(SSDefaultAccount.Purchases);
        if (iPurchaseAccountNr == null) {
            iPurchaseAccount.setSelected(null, true);
        } else if (iAccountPlan != null) {
            iPurchaseAccount.setSelected(iAccountPlan.getAccount(iPurchaseAccountNr), true);
        }
        if (iProduct.getProjectNr() != null) {
            for (SSNewProject pProject : SSProjectContext.getProjects()) {
                if (pProject.getNumber().equals(iProduct.getProjectNr())) {
                    iProject.setSelected(pProject);
                    iProjectDescription.setText(pProject.getName());
                }
            }
        } else {
            iProject.setSelected(null);
            iProject.setText(null);
        }
        if (iProduct.getResultUnitNr() != null) {
            for (SSNewResultUnit pResultUnit : SSResultUnitContext.getResultUnits()) {
                if (pResultUnit.getNumber().equals(iProduct.getResultUnitNr())) {
                    iResultUnit.setSelected(pResultUnit);
                    iResultUnitDescription.setText(pResultUnit.getName());
                }
            }
        } else {
            iResultUnit.setSelected(null);
            iResultUnit.setText(null);
        }

        SSProductRowTableModel.setupTable(iParcel, iProduct);

        iParcelModel.setObjects(iProduct.getParcelRows());

        updateContribution();
        updateCalculateButtonState();
    }

     /**
      * Copies all UI values to the bound product.
      *
      * @return updated product instance
      */
     public SSProduct getProduct() {
         iProduct.setNumber(iProductNr.getText());
         iProduct.setDescription(iDescription.getText());
        iProduct.setSellingPrice(iUnitprice.getValue());
        iProduct.setTaxCode(iTax.getSelected());
        iProduct.setPurchasePrice(iPurchasePrice.getValue());
        iProduct.setStockPrice(iStockPrice.getValue());
        iProduct.setUnitFreight(iFreight.getValue());
        iProduct.setWeight(iWeight.getValue());
        iProduct.setVolume(iVolume.getValue());
        iProduct.setUnit(iUnit.getSelected());
        iProduct.setExpired(iExpired.isSelected());
        iProduct.setStockProduct(iStockGoods.isSelected());
        iProduct.setOnlyWholeQuantity(iOnlyWholeQuantity.isSelected());
        // beställningsantal
        iProduct.setOrdercount(SSQuantityPresentationUtil.toStoredTenths(iOrdercount.getValue()));
        // Beställningspunkt
        iProduct.setOrderpoint(SSQuantityPresentationUtil.toStoredTenths(iOrderpoint.getValue()));
        iProduct.setWarehouseLocation(iWarehouseLocation.getText());
        iProduct.setSupplierProductNr(iSupplierProductNr.getText());
        iProduct.setSupplier(iSupplier.getSelected());

        // Beskrivningar på alternativa språk
        iProduct.setDescriptions(iDescriptions.getValues());

        SSAccount iSelectedPurchaseAccount = iPurchaseAccount.getSelectedOrNull();
        SSAccount iSelectedSellingAccount = iSellingAccount.getSelectedOrNull();

        iProduct.setDefaultAccount(SSDefaultAccount.Purchases,
                iSelectedPurchaseAccount == null ? null : iSelectedPurchaseAccount.getNumber());
        iProduct.setDefaultAccount(SSDefaultAccount.Sales,
                iSelectedSellingAccount == null ? null : iSelectedSellingAccount.getNumber());

        if (iProject.getText() != null && !iProject.getText().isEmpty()) {
            iProduct.setProject(iProject.getSelected());
        } else {
            iProduct.setProject(null);
        }
        if (iResultUnit.getText() != null && !iResultUnit.getText().isEmpty()) {
            iProduct.setResultUnit(iResultUnit.getSelected());
        } else {
            iProduct.setResultUnit(null);
        }

        iProduct.setParcelRows(iParcelModel.getObjects());
        return iProduct;
    }

     /**
      * Returns the root panel component.
      *
      * @return product panel UI
      */
     public JPanel getPanel() {
         return iPanel;
     }

     /**
      * Updates the calculate button enable/disable state based on whether parcel rows exist.
      */
     private void updateCalculateButtonState() {
         boolean hasParcelRows = iProduct != null && !iProduct.getParcelRows().isEmpty();
         iCalculateButton.setEnabled(hasParcelRows);
     }

     /**
      * Registers an OK-button action.
      *
      * @param pActionListener listener invoked for the OK action
      */

     public void addOkAction(ActionListener pActionListener) {
        iButtonPanel.addOkActionListener(pActionListener);
    }

    /**
     * Registers a Cancel-button action.
     *
     * @param pActionListener listener invoked for the cancel action
     */
    public void addCancelAction(ActionListener pActionListener) {
        iButtonPanel.addCancelActionListener(pActionListener);
    }

    /**
     *
     */
    private void calculateFields() {
        BigDecimal iUnitpriceSum = new BigDecimal(0);
        BigDecimal iVolumeSum = new BigDecimal(0);
        BigDecimal iWeightSum = new BigDecimal(0);
        BigDecimal iPurchasePriceSum = new BigDecimal(0);
        BigDecimal iFreightSum = new BigDecimal(0);

        for (SSProductRow iRow : iProduct.getParcelRows()) {
            SSProduct iProduct = iRow.getProduct();
            Integer   iCount = iRow.getQuantity();

            if (iCount == null || iProduct == null) {
                continue;
            }

            BigDecimal iUnitprice = iProduct.getSellingPrice();
            BigDecimal iVolume = iProduct.getVolume();
            BigDecimal iWeight = iProduct.getWeight();
            BigDecimal iPurchasePrice = iProduct.getPurchasePrice();
            BigDecimal iFreightPrice = iProduct.getUnitFreight();

            BigDecimal dCount = SSQuantityPresentationUtil.toDisplayQuantity(iCount);

            if (iUnitprice != null) {
                iUnitpriceSum = iUnitpriceSum.add(iUnitprice.multiply(dCount));
            }
            if (iVolume != null) {
                iVolumeSum = iVolumeSum.add(iVolume.multiply(dCount));
            }
            if (iWeight != null) {
                iWeightSum = iWeightSum.add(iWeight.multiply(dCount));
            }
            if (iPurchasePrice != null) {
                iPurchasePriceSum = iPurchasePriceSum.add(iPurchasePrice.multiply(dCount));
            }
            if (iFreightPrice != null) {
                iFreightSum = iFreightSum.add(iFreightPrice.multiply(dCount));
            }

        }

        iUnitprice.setValue(iUnitpriceSum);
        iVolume.setValue(iVolumeSum);
        iWeight.setValue(iWeightSum);
        iPurchasePrice.setValue(iPurchasePriceSum);
        iFreight.setValue(iFreightSum);

    }

    public void addKeyListeners() {

        SwingUtilities.invokeLater(() -> {

                if (iProductNr.isEnabled()) {
                    iProductNr.requestFocusInWindow();
                } else {
                    iDescription.requestFocusInWindow();
                }

            });

        iProductNr.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iDescription.requestFocusInWindow());
                }
            }
        });

        iDescription.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iUnitprice.requestFocusInWindow());
                }
            }
        });

        iUnitprice.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iTax.getComponent(0).requestFocusInWindow());
                }
            }
        });

        iTax.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iPurchasePrice.requestFocusInWindow());
                }
            }
        });

        iPurchasePrice.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iFreight.requestFocusInWindow());
                }
            }
        });

        iFreight.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iUnit.getComboBox().getComponent(0).requestFocusInWindow());
                }
            }
        });

        iUnit.getComboBox().getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iWeight.requestFocusInWindow());
                }
            }
        });

        iWeight.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iVolume.requestFocusInWindow());
                }
            }
        });

        iVolume.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iSellingAccount.getComponent(0).requestFocusInWindow());
                }
            }
        });

        iSellingAccount.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iPurchaseAccount.getComponent(0).requestFocusInWindow());
                }
            }
        });

        iPurchaseAccount.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iProject.getComponent(0).requestFocusInWindow());
                }
            }
        });

        iProject.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iResultUnit.getComponent(0).requestFocusInWindow());
                }
            }
        });

        iResultUnit.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iExpired.requestFocusInWindow());
                }
            }
        });

        iExpired.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iStockGoods.requestFocusInWindow());
                }
            }
        });

        iStockGoods.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iButtonPanel.getOkButton().requestFocusInWindow());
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

        iWarehouseLocation.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iOrderpoint.requestFocusInWindow());
                }
            }
        });

        iOrderpoint.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iOrdercount.requestFocusInWindow());
                }
            }
        });

        iOrdercount.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iSupplier.getComponent(0).requestFocusInWindow());
                }
            }
        });

        iSupplier.getComponent(0).addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    SwingUtilities.invokeLater(() -> iSupplierProductNr.requestFocusInWindow());
                }
            }
        });
    }

    @Override
    public String toString() {
        return "se.swedsoft.bookkeeping.gui.product.panel.SSProductPanel"
                + "{iButtonPanel=" + iButtonPanel
                + ", iCalculateButton=" + iCalculateButton
                + ", iContribution=" + iContribution
                + ", iContributionRate=" + iContributionRate
                + ", iDeleteParcelButton=" + iDeleteParcelButton
                + ", iDescription=" + iDescription
                + ", iDescriptions=" + iDescriptions
                + ", iExpired=" + iExpired
                + ", iFreight=" + iFreight
                + ", iInprice=" + iInprice
                + ", iInputVerifier=" + iInputVerifier
                + ", iOrdercount=" + iOrdercount
                + ", iOrderpoint=" + iOrderpoint
                + ", iPanel=" + iPanel
                + ", iParcel=" + iParcel
                + ", iParcelModel=" + iParcelModel
                + ", iProduct=" + iProduct
                + ", iProductNr=" + iProductNr
                + ", iProject=" + iProject
                + ", iProjectDescription=" + iProjectDescription
                + ", iPurchaseAccount=" + iPurchaseAccount
                + ", iPurchaseAccountDescription=" + iPurchaseAccountDescription
                + ", iPurchasePrice=" + iPurchasePrice
                + ", iResultUnit=" + iResultUnit
                + ", iResultUnitDescription=" + iResultUnitDescription
                + ", iSellingAccount=" + iSellingAccount
                + ", iSellingAccountDescription=" + iSellingAccountDescription
                + ", iStockGoods=" + iStockGoods
                + ", iStockPrice=" + iStockPrice
                + ", iSupplier=" + iSupplier
                + ", iSupplierProductNr=" + iSupplierProductNr
                + ", iTax=" + iTax
                + ", iUnit=" + iUnit
                + ", iUnitprice=" + iUnitprice
                + ", iUpdateContributionButton=" + iUpdateContributionButton
                + ", iVolume=" + iVolume
                + ", iVolumeUnit=" + iVolumeUnit
                + ", iWarehouseLocation=" + iWarehouseLocation
                + ", iWeight=" + iWeight
                + ", iWeightUnit=" + iWeightUnit
                + '}';
    }
}
