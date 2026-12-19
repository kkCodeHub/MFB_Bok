package se.swedsoft.bookkeeping.data;


import se.swedsoft.bookkeeping.calc.math.SSInpaymentMath;
import se.swedsoft.bookkeeping.calc.math.SSInvoiceMath;
import se.swedsoft.bookkeeping.data.common.SSCurrency;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSearchable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;


/**
 * User: Andreas Lago
 * Date: 2006-apr-07
 * Time: 10:57:04
 */
public class SSInpaymentRow implements SSTableSearchable {

    // Constant for serialization versioning.
    static final long serialVersionUID = 1L;

    // Fakturanummer
    private Integer iInvoiceNr;
    // Fakturans valuta
    private SSCurrency iInvoiceCurrency;
    // Fakturans kurs
    private BigDecimal iInvoiceCurrencyRate;

    // Inbetalt belopp
    private BigDecimal iValue;
    // Valutakursen för inbetalt belopp
    private BigDecimal iCurrencyRate;
    // The transistient invoice
    private transient SSInvoice iInvoice;

    // //////////////////////////////////////////////////

    /**
     * Default constructor
     */
    public SSInpaymentRow() {}

    /**
     * Default constructor
     * @param iInvoice
     */
    public SSInpaymentRow(SSInvoice iInvoice) {
        setInvoice(iInvoice);
    }

    /**
     * Copy constructor
     *
     * @param iRow
     */
    public SSInpaymentRow(SSInpaymentRow iRow) {
        copyFrom(iRow);
    }

    // //////////////////////////////////////////////////

    /**
     *
     * @param iInpaymentRow
     */
    public void copyFrom(SSInpaymentRow iInpaymentRow) {
        iInvoiceNr = iInpaymentRow.iInvoiceNr;
        iInvoiceCurrency = iInpaymentRow.iInvoiceCurrency;
        iInvoiceCurrencyRate = iInpaymentRow.iInvoiceCurrencyRate;
        iValue = iInpaymentRow.iValue;
        iCurrencyRate = iInpaymentRow.iCurrencyRate;

        iInvoice = iInpaymentRow.iInvoice;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public Integer getInvoiceNr() {
        return iInvoiceNr;
    }

    /**
     *
     * @param iInvoiceNr
     */
    public void setInvoiceNr(Integer iInvoiceNr) {
        this.iInvoiceNr = iInvoiceNr;
        iInvoice = null;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public SSCurrency getInvoiceCurrency() {
        return iInvoiceCurrency;
    }

    /**
     *
     * @param iInvoiceCurrency
     */
    public void setInvoiceCurrency(SSCurrency iInvoiceCurrency) {
        this.iInvoiceCurrency = iInvoiceCurrency;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public BigDecimal getInvoiceCurrencyRate() {
        return iInvoiceCurrencyRate;
    }

    /**
     *
     * @param iInvoiceExchangerate
     */
    public void setInvoiceCurrencyRate(BigDecimal iInvoiceExchangerate) {
        iInvoiceCurrencyRate = iInvoiceExchangerate;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public BigDecimal getValue() {
        return iValue;
    }

    /**
     *
     * @param iValue
     */
    public void setValue(BigDecimal iValue) {
        this.iValue = iValue;
    }

    // //////////////////////////////////////////////////

    /**
     *
     * @param iCurrencyRate
     */
    public void setCurrencyRate(BigDecimal iCurrencyRate) {
        this.iCurrencyRate = iCurrencyRate;
    }

    /**
     *
     */
    public BigDecimal getCurrencyRate() {
        return iCurrencyRate;
    }

    // //////////////////////////////////////////////////
    /**
     * Returns the value in the company currency as
     *
     * iValue * iCurrencyRate
     *
     */
    public Optional<BigDecimal> getLocalValue() {
        if (iValue == null) {
            return Optional.empty();
        }
        return Optional.of(SSInpaymentMath.convertToLocal(this, iValue));
    }

    /**
     * Set value in the company currency such as
     *
     * iValue * iCurrencyRate = iLocalValue
     *
     * @param iLocalValue
     */
    public void setLocalValue(BigDecimal iLocalValue) {
        if (iLocalValue != null && iCurrencyRate != null && iCurrencyRate.signum() != 0) {
            iValue = iLocalValue.divide(iCurrencyRate, 10, java.math.RoundingMode.HALF_UP);
        } else {
            iValue = iLocalValue;
        }
    }

    // //////////////////////////////////////////////////

    /**
     *
     * @param iInvoices
     */
    public SSInvoice getInvoice(List<SSInvoice> iInvoices) {
        if (iInvoice == null && iInvoiceNr != null) {
            for (SSInvoice iCurrent: iInvoices) {
                if (iInvoiceNr.equals(iCurrent.getNumber())) {
                    iInvoice = iCurrent;
                }
            }
        }
        return iInvoice;
    }

    public SSInvoice getInvoice() {
        return iInvoice;
    }

    /**
     *
     * @param iInvoice
     */
    public void setInvoice(SSInvoice iInvoice) {
        this.iInvoice = iInvoice;
        iInvoiceNr = iInvoice == null ? null : iInvoice.getNumber();

        if (iInvoice != null) {
            BigDecimal iInvoiceAmount = SSInpaymentMath.getInpaymentAmountForInvoice(iInvoice);

            iInvoiceCurrency = iInvoice.getCurrency();
            iInvoiceCurrencyRate = iInvoice.getCurrencyRate();
            iValue = iInvoiceAmount;
            iCurrencyRate = iInvoice.getCurrencyRate();
        }
    }

    /**
     * Sets the invoice for a debt refund (outpayment) row, i.e. a payment against
     * an invoice with a negative saldo. Behaves like {@link #setInvoice(SSInvoice)}
     * except the proposed value is the invoice's actual (negative) saldo instead
     * of the clamped inpayment amount.
     *
     * @param iInvoice the invoice to refund
     */
    public void setInvoiceForDebtRefund(SSInvoice iInvoice) {
        this.iInvoice = iInvoice;
        iInvoiceNr = iInvoice == null ? null : iInvoice.getNumber();

        if (iInvoice != null) {
            BigDecimal iInvoiceAmount = SSInpaymentMath.getOutpaymentAmountForInvoice(iInvoice);

            iInvoiceCurrency = iInvoice.getCurrency();
            iInvoiceCurrencyRate = iInvoice.getCurrencyRate();
            iValue = iInvoiceAmount;
            iCurrencyRate = iInvoice.getCurrencyRate();
        }
    }

    // //////////////////////////////////////////////////

    /**
     * Returns if this row is paying the selected sales
     *
     * <p>Credit invoices are never a valid inpayment target (they live in a separate
     * number series and can coincidentally share a number with a regular invoice), so
     * they are explicitly excluded here to avoid cross-matching a payment intended for
     * a regular invoice with a credit invoice of the same number.</p>
     *
     * @param pInvoice
     * @return if the row is paying the sales
     */
    public boolean isPaying(SSInvoice pInvoice) {
        boolean answer = false;

        if (pInvoice != null && !(pInvoice instanceof SSCreditInvoice)) {
            answer = pInvoice.getNumber().equals(iInvoiceNr);
        }
        return answer;
    }

    /**
     * Returns if this row is paying the selected sales
     *
     * @param iInvoice
     * @return if the row is paying the sales
     */
    public boolean isPaying(Integer iInvoice) {
        return iInvoice != null && iInvoice.equals(iInvoiceNr);
    }

    // //////////////////////////////////////////////////

    /**
     * Returns the render string to be shown in the tables
     *
     * @return The searchable string
     */
    public String toRenderString() {
        return String.valueOf(iInvoiceNr);
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.data.SSInpaymentRow");
        sb.append("{iCurrencyRate=").append(iCurrencyRate);
        sb.append(", iInvoice=").append(iInvoice);
        sb.append(", iInvoiceCurrency=").append(iInvoiceCurrency);
        sb.append(", iInvoiceCurrencyRate=").append(iInvoiceCurrencyRate);
        sb.append(", iInvoiceNr=").append(iInvoiceNr);
        sb.append(", iValue=").append(iValue);
        sb.append('}');
        return sb.toString();
    }
}
