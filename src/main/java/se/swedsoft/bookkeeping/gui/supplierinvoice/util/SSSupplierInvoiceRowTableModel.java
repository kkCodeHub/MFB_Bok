package se.swedsoft.bookkeeping.gui.supplierinvoice.util;


import se.swedsoft.bookkeeping.calc.math.SSDefaultAccountMath;
import se.swedsoft.bookkeeping.calc.math.SSProductQuantityValidator;
import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.common.SSUnit;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSProjectContext;
import se.swedsoft.bookkeeping.data.system.SSProductContext;
import se.swedsoft.bookkeeping.data.system.SSResultUnitContext;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.SSQuantityPresentationUtil;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSBigDecimalCellEditor;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSBigDecimalCellRenderer;
import se.swedsoft.bookkeeping.gui.util.table.model.SSEditableTableModel;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableColumn;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Supplier;


/**
 * User: Andreas Lago
 * Date: 2006-mar-21
 * Time: 10:34:35
 */
public class SSSupplierInvoiceRowTableModel extends SSEditableTableModel<SSSupplierInvoiceRow> {

    // Hårdkodad fallback om varken produkten, det öppna dokumentets egen
    // inköpskontoinställning eller företagsinställningarnas standardkonto
    // har ett inköpskonto konfigurerat.
    private static final int FALLBACK_PURCHASE_ACCOUNT_NR = 4000;

    // Live-källa till det öppna dokumentets (leverantörsfaktura/leverantörs-
    // kreditfaktura) egna standardkonton, flik "Konton" -> Inköp.
    private static Supplier<Map<SSDefaultAccount, Integer>> iDocumentDefaultAccounts;

    /**
     * Sets the live source for the currently edited document's own default
     * accounts. Used as a fallback for rows whose product has no purchase
     * account of its own.
     *
     * @param iSupplier supplier that always returns the document's current default accounts
     */
    public static void setDocumentDefaultAccounts(Supplier<Map<SSDefaultAccount, Integer>> iSupplier) {
        iDocumentDefaultAccounts = iSupplier;
    }

    /**
     * Resolves the purchase account to use for a row whose product has no
     * account of its own: dokumentets egen flik -> Inköp, därefter
     * Företagsinställningar sida 5 "Konton" -> Inköp, därefter 4000.
     *
     * @param iObject the row to resolve and set the account number for
     */
    private static void resolveAccountFromProduct(SSSupplierInvoiceRow iObject) {
        iObject.setAccountNr(
                SSDefaultAccountMath.resolveAccountNr(
                        iObject.getAccountNr(),
                        iDocumentDefaultAccounts,
                        SSDefaultAccount.Purchases,
                        FALLBACK_PURCHASE_ACCOUNT_NR));
    }

    /**
     *
     */
    @Override
    public SSSupplierInvoiceRow newObject() {
        return new SSSupplierInvoiceRow();
    }

    /**
     * Returns the type of data in this model.
     *
     * @return The current data type.
     */
    @Override
    public Class<?> getType() {
        return SSSupplierInvoiceRow.class;
    }

    /**
     * Product column
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_PRODUCT = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.1")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            SSProduct iProduct = iObject.getProduct(SSProductContext.getProducts());

            return iProduct != null ? iProduct : iObject.getProductNr();
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            if (iValue instanceof SSProduct) {
                iObject.setProduct((SSProduct) iValue);
                if (iObject.getProduct() != null
                        && iObject.getProduct().getResultUnitNr() != null) {
                    iObject.setResultUnit(
                            iObject.getProduct().getResultUnit(
                                    iObject.getProduct().getResultUnitNr()).orElse(null));
                }
                if (iObject.getProduct() != null
                        && iObject.getProduct().getProjectNr() != null) {
                    iObject.setProject(
                            iObject.getProduct().getProject(
                                    iObject.getProduct().getProjectNr()).orElse(null));
                }
                resolveAccountFromProduct(iObject);

            } else {
                iObject.setProductNr((String) iValue);

                SSNewCompany iCompany = SSCompanyYearContext.getCurrentCompany();

                if (iObject.getUnit() == null) {
                    iObject.setUnit(iCompany.getStandardUnit());
                }

                if (iObject.getProduct() != null
                        && iObject.getProduct().getResultUnitNr() != null) {
                    iObject.setResultUnit(
                            iObject.getProduct().getResultUnit(
                                    iObject.getProduct().getResultUnitNr()).orElse(null));
                }
                if (iObject.getProduct() != null
                        && iObject.getProduct().getProjectNr() != null) {
                    iObject.setProject(
                            iObject.getProduct().getProject(
                                    iObject.getProduct().getProjectNr()).orElse(null));
                }
                if (iObject.getProduct() != null) {
                    resolveAccountFromProduct(iObject);
                }

            }
        }

        @Override
        public Class getColumnClass() {
            return SSProduct.class;
        }

        @Override
        public int getDefaultWidth() {
            return 150;
        }
    };

    /**
     * Description column
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_DESCRIPTION = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.2")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getDescription();
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            iObject.setDescription((String) iValue);

            SSNewCompany iCompany = SSCompanyYearContext.getCurrentCompany();

            if (iObject.getUnit() == null) {
                iObject.setUnit(iCompany.getStandardUnit());
            }
        }

        @Override
        public Class getColumnClass() {
            return String.class;
        }

        @Override
        public int getDefaultWidth() {
            return 150;
        }
    };

    /**
     * Unit price
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_UNITPRICE = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.3")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getUnitprice();
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            iObject.setUnitprice((BigDecimal) iValue);
        }

        @Override
        public Class getColumnClass() {
            return BigDecimal.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    };

    /**
     * Unit freight
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_UNITFREIGHT = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.4")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getUnitFreight();
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            iObject.setUnitFreight((BigDecimal) iValue);
        }

        @Override
        public Class getColumnClass() {
            return BigDecimal.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    };

    /**
     * Quantity
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_QUANTITY = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.5")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return SSQuantityPresentationUtil.toDisplayQuantity(iObject.getQuantity());
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            Integer iQuantityTenths = SSQuantityPresentationUtil.toStoredTenths(iValue);
            SSProduct iProduct = iObject.getProduct(SSProductContext.getProducts());

            if (!SSProductQuantityValidator.isValidQuantity(iProduct, iQuantityTenths)) {
                return;
            }

            iObject.setQuantity(iQuantityTenths);
        }

        @Override
        public Class getColumnClass() {
            return BigDecimal.class;
        }

        @Override
        public SSBigDecimalCellRenderer getCellRenderer() {
            return new SSBigDecimalCellRenderer(1);
        }

        @Override
        public SSBigDecimalCellEditor getCellEditor() {
            return new SSBigDecimalCellEditor(1);
        }

        @Override
        public int getDefaultWidth() {
            return 60;
        }
    };

    /**
     * Quantity
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_UNIT = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.6")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getUnit();
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            iObject.setUnit((SSUnit) iValue);
        }

        @Override
        public Class getColumnClass() {
            return SSUnit.class;
        }

        @Override
        public int getDefaultWidth() {
            return 40;
        }
    };

    /**
     * Sum
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_SUM = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.7")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getSum().orElse(null);
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {}

        @Override
        public Class getColumnClass() {
            return BigDecimal.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    };

    /**
     * Account
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_ACCOUNT = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.8")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getAccount(SSAccountingContext.getAccounts());
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            iObject.setAccount((SSAccount) iValue);
        }

        @Override
        public Class getColumnClass() {
            return SSAccount.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    };

    /**
     * Account
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_RESULTUNIT = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.9")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getResultUnit(SSResultUnitContext.getResultUnits());
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            iObject.setResultUnit((SSNewResultUnit) iValue);
        }

        @Override
        public Class getColumnClass() {
            return SSNewResultUnit.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    };

    /**
     * Project
     */
    public static SSTableColumn<SSSupplierInvoiceRow> COLUMN_PROJECT = new SSTableColumn<>(
            SSBundle.getBundle().getString("supplierinvoicerowtable.column.10")) {
        @Override
        public Object getValue(SSSupplierInvoiceRow iObject) {
            return iObject.getProject(SSProjectContext.getProjects());
        }

        @Override
        public void setValue(SSSupplierInvoiceRow iObject, Object iValue) {
            iObject.setProject((SSNewProject) iValue);
        }

        @Override
        public Class getColumnClass() {
            return SSNewProject.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    };
}
