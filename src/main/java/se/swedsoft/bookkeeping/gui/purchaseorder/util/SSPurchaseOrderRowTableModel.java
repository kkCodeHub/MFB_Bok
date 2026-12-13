package se.swedsoft.bookkeeping.gui.purchaseorder.util;


import se.swedsoft.bookkeeping.calc.math.SSDefaultAccountMath;
import se.swedsoft.bookkeeping.calc.math.SSProductQuantityValidator;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSProduct;
import se.swedsoft.bookkeeping.data.SSPurchaseOrderRow;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.common.SSUnit;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSProductContext;
import se.swedsoft.bookkeeping.data.system.SSPurchaseContext;
import se.swedsoft.bookkeeping.gui.util.SSQuantityPresentationUtil;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSBigDecimalCellEditor;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSBigDecimalCellRenderer;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableColumn;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableModel;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Supplier;


/**
 * User: Andreas Lago
 * Date: 2006-jun-15
 * Time: 13:07:54
 */
public class SSPurchaseOrderRowTableModel extends SSTableModel<SSPurchaseOrderRow> {

    // Hårdkodad fallback om varken produkten, det öppna dokumentets egen
    // inköpskontoinställning eller företagsinställningarnas standardkonto
    // har ett inköpskonto konfigurerat.
    private static final int FALLBACK_PURCHASE_ACCOUNT_NR = 4000;

    // Live-källa till det öppna dokumentets (inköpsorder m.fl.) egna
    // standardkonton, flik "Konton" -> Inköp.
    private static Supplier<Map<SSDefaultAccount, Integer>> iDocumentDefaultAccounts;

    private SSPurchaseOrderRow iEditing;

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
    private static void resolveAccountFromProduct(SSPurchaseOrderRow iObject) {
        iObject.setAccountNr(
                SSDefaultAccountMath.resolveAccountNr(
                        iObject.getAccountNr(),
                        iDocumentDefaultAccounts,
                        SSDefaultAccount.Purchases,
                        FALLBACK_PURCHASE_ACCOUNT_NR));
    }

    /**
     * Default constructor.
     */
    public SSPurchaseOrderRowTableModel() {
        iEditing = new SSPurchaseOrderRow();
    }

    @Override
    public Class<?> getType() {
        return SSPurchaseOrderRow.class;
    }

    @Override
    public int getRowCount() {
        return super.getRowCount() + 1;
    }

    @Override
    public SSPurchaseOrderRow getObject(int row) {
        if (row == super.getRowCount()) {
            return iEditing;
        } else {
            return super.getObject(row);
        }
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        super.setValueAt(aValue, rowIndex, columnIndex);

        if (getObject(rowIndex) == iEditing && aValue != null && !"".equals(aValue)) {
            add(iEditing);

            iEditing = new SSPurchaseOrderRow();
        }

    }

    /**
     * Number column
     */
    public static SSTableColumn<SSPurchaseOrderRow> COLUMN_PRODUCT = new SSTableColumn<>(
            "Produkt nr") {
        @Override
        public Object getValue(SSPurchaseOrderRow iObject) {
            SSProduct iProduct = iObject.getProduct(SSProductContext.getProducts());

            return iProduct != null ? iProduct : iObject.getProductNr();

        }

        @Override
        public void setValue(SSPurchaseOrderRow iObject, Object iValue) {
            if (iValue instanceof SSProduct) {
                iObject.setProduct((SSProduct) iValue);
                resolveAccountFromProduct(iObject);
            } else {
                iObject.setProductNr((String) iValue);

                SSNewCompany iCompany = SSCompanyYearContext.getCurrentCompany();

                if (iObject.getUnit() == null) {
                    iObject.setUnit(iCompany.getStandardUnit());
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
     * Date column
     */
    public static SSTableColumn<SSPurchaseOrderRow> COLUMN_DESCRIPTION = new SSTableColumn<>(
            "Beskrivning") {
        @Override
        public Object getValue(SSPurchaseOrderRow iObject) {
            return iObject.getDescription();
        }

        @Override
        public void setValue(SSPurchaseOrderRow iObject, Object iValue) {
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
     * Supplier name
     */
    public static SSTableColumn<SSPurchaseOrderRow> COLUMN_SUPPLIER_ARTICLE_NR = new SSTableColumn<>(
            "Lev art nr") {
        @Override
        public Object getValue(SSPurchaseOrderRow iObject) {
            return iObject.getSupplierArticleNr();
        }

        @Override
        public void setValue(SSPurchaseOrderRow iObject, Object iValue) {
            iObject.setSupplierArticleNr((String) iValue);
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
     * Supplier nr
     */
    public static SSTableColumn<SSPurchaseOrderRow> COLUMN_UNITPRICE = new SSTableColumn<>(
            "Inköpspris") {
        @Override
        public Object getValue(SSPurchaseOrderRow iObject) {
            return iObject.getUnitPrice();
        }

        @Override
        public void setValue(SSPurchaseOrderRow iObject, Object iValue) {
            iObject.setUnitPrice((BigDecimal) iValue);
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
     * Supplier nr
     */
    public static SSTableColumn<SSPurchaseOrderRow> COLUMN_QUANTITY = new SSTableColumn<>(
            "Antal") {
        @Override
        public Object getValue(SSPurchaseOrderRow iObject) {
            return SSQuantityPresentationUtil.toDisplayQuantity(iObject.getQuantity());
        }

        @Override
        public void setValue(SSPurchaseOrderRow iObject, Object iValue) {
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
            return 100;
        }
    };

    /**
     * Supplier nr
     */
    public static SSTableColumn<SSPurchaseOrderRow> COLUMN_UNIT = new SSTableColumn<>(
            "Enhet") {
        @Override
        public Object getValue(SSPurchaseOrderRow iObject) {
            return iObject.getUnit();
        }

        @Override
        public void setValue(SSPurchaseOrderRow iObject, Object iValue) {
            iObject.setUnit((SSUnit) iValue);
        }

        @Override
        public Class getColumnClass() {
            return SSUnit.class;
        }

        @Override
        public int getDefaultWidth() {
            return 60;
        }
    };

    /**
     * Supplier nr
     */
    public static SSTableColumn<SSPurchaseOrderRow> COLUMN_SUM = new SSTableColumn<>(
            "Summa") {
        @Override
        public Object getValue(SSPurchaseOrderRow iObject) {
            return iObject.getSum().orElse(null);
        }

        @Override
        public void setValue(SSPurchaseOrderRow iObject, Object iValue) {}

        @Override
        public Class getColumnClass() {
            return BigDecimal.class;
        }

        @Override
        public int getDefaultWidth() {
            return 100;
        }
    };

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append(
                "se.swedsoft.bookkeeping.gui.purchaseorder.util.SSPurchaseOrderRowTableModel");
        sb.append("{iEditing=").append(iEditing);
        sb.append('}');
        return sb.toString();
    }
}
