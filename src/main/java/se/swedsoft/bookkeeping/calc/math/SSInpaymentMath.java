package se.swedsoft.bookkeeping.calc.math;


import se.swedsoft.bookkeeping.data.SSCustomer;
import se.swedsoft.bookkeeping.data.SSInpayment;
import se.swedsoft.bookkeeping.data.SSInpaymentRow;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.persistence.Repositories;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;


/**
 * User: Andreas Lago
 * Date: 2006-apr-07
 * Time: 15:18:22
 */
public class SSInpaymentMath {
    private SSInpaymentMath() {}

    /**
     * Returns true if the inpayment's date falls within [pFrom, pTo] inclusive.
     *
     * @param iInpayment the inpayment to test
     * @param pFrom      the start of the period
     * @param pTo        the end of the period
     * @return true if within the period
     */
    public static boolean inPeriod(SSInpayment iInpayment, LocalDate pFrom, LocalDate pTo) {
        LocalDate iDate = iInpayment.getLocalDate();

        return iDate != null && pFrom != null && pTo != null
                && !iDate.isBefore(pFrom) && !iDate.isAfter(pTo);
    }

    /**
     * Convers a value from a row currency to the company currency
     *
     * @param iRow
     * @param iValue
     * @return the converted value
     */
    public static BigDecimal convertToLocal(SSInpaymentRow iRow, BigDecimal iValue) {
        BigDecimal iCurrencyRate = iRow.getCurrencyRate();

        if (iCurrencyRate != null && iValue != null) {
            return iValue.multiply(iCurrencyRate);
        }

        return iValue;
    }

    /**
     * Get the sum of the inpayments for the supplied sales in the sales currency
     *
     * @param iInpayment
     * @param iInvoice
     * @return the sum
     */
    public static BigDecimal getSumForInvoice(SSInpayment iInpayment, SSInvoice iInvoice) {

        BigDecimal iSum = new BigDecimal(0);

        for (SSInpaymentRow iRow: iInpayment.getRows()) {
            BigDecimal iRowValue = iRow.getValue();

            if (iRowValue != null && iRow.isPaying(iInvoice)) {
                iSum = iSum.add(iRowValue);
            }
        }

        return iSum;
    }

    /**
     * Get the sum of all inpayments for the supplied sales in the sales currency
     *
     * @param iInvoice
     * @return the sum
     */
    public static BigDecimal getSumForInvoice(SSInvoice iInvoice) {
        // Use SSDB cache instead of Repositories to ensure fresh/updated data
        List<SSInpayment> iInpayments = se.swedsoft.bookkeeping.data.system.SSPaymentContext.getInpayments();

        BigDecimal iSum = new BigDecimal(0);

        for (SSInpayment iInpayment : iInpayments) {
            BigDecimal iRowSum = getSumForInvoice(iInpayment, iInvoice);

            iSum = iSum.add(iRowSum);
        }

        return iSum;
    }

    public static HashMap<Integer, BigDecimal> getSumsForInvoices() {
        HashMap<Integer, BigDecimal> iSums = new HashMap<>();

        // Use SSDB cache instead of Repositories to ensure fresh/updated data
        List<SSInpayment> iInpayments = se.swedsoft.bookkeeping.data.system.SSPaymentContext.getInpayments();

        for (SSInpayment iInpayment : iInpayments) {
            for (SSInpaymentRow iRow : iInpayment.getRows()) {
                if (iRow.getValue() != null) {
                    if (iSums.containsKey(iRow.getInvoiceNr())) {
                        iSums.put(iRow.getInvoiceNr(),
                                iSums.get(iRow.getInvoiceNr()).add(iRow.getValue()));
                    } else {
                        iSums.put(iRow.getInvoiceNr(), iRow.getValue());
                    }
                }
            }
        }
        return iSums;
    }

    public static HashMap<Integer, BigDecimal> getSumsForInvoices(LocalDate localDate) {
        HashMap<Integer, BigDecimal> iSums = new HashMap<>();

        // Use SSDB cache instead of Repositories to ensure fresh/updated data
        List<SSInpayment> iInpayments = se.swedsoft.bookkeeping.data.system.SSPaymentContext.getInpayments();

        for (SSInpayment iInpayment : iInpayments) {
            if (iInpayment.getLocalDate() != null && localDate != null
                    && !iInpayment.getLocalDate().isAfter(localDate)) {
                for (SSInpaymentRow iRow : iInpayment.getRows()) {
                    if (iRow.getValue() != null) {
                        if (iSums.containsKey(iRow.getInvoiceNr())) {
                            iSums.put(iRow.getInvoiceNr(),
                                    iSums.get(iRow.getInvoiceNr()).add(iRow.getValue()));
                        } else {
                            iSums.put(iRow.getInvoiceNr(), iRow.getValue());
                        }
                    }
                }
            }
        }
        return iSums;
    }

    /**
     * Get the sum of all inpayments for the supplied sales in the sales currency up and including to the selected date
     *
     * @param iInvoice
     * @param localDate
     * @return the sum
     */
    public static BigDecimal getSumForInvoice(SSInvoice iInvoice, LocalDate localDate) {
        // Use SSDB cache instead of Repositories to ensure fresh/updated data
        List<SSInpayment> iInpayments = se.swedsoft.bookkeeping.data.system.SSPaymentContext.getInpayments();

        BigDecimal iSum = new BigDecimal(0);

        for (SSInpayment iInpayment : iInpayments) {
            LocalDate iCurrent = iInpayment.getLocalDate();

            BigDecimal iRowSum = getSumForInvoice(iInpayment, iInvoice);

            if (iCurrent != null && localDate != null && !iCurrent.isAfter(localDate)) {
                iSum = iSum.add(iRowSum);
            }
        }

        return iSum;
    }

    /**
     * Get the date of the last inpayment for the supplied sales, or
     *
     * @param iInvoice
     * @return the sum
     */
    public static LocalDate getLastInpaymentForInvoice(SSInvoice iInvoice) {

        // Use SSDB cache instead of Repositories to ensure fresh/updated data
        List<SSInpayment> iInpayments = se.swedsoft.bookkeeping.data.system.SSPaymentContext.getInpayments();

        LocalDate iDate = null;

        for (SSInpayment iInpayment : iInpayments) {
            LocalDate iRowDate = iInpayment.getLocalDate();

            if (iInpayment.isPaying(iInvoice)
                    && iRowDate != null
                    && (iDate == null || iRowDate.isAfter(iDate))) {
                iDate = iRowDate;
            }

        }

        return iDate;
    }

    /**
     * Get the sum for the inpayment in the payment currency
     *
     * @param iInpayment
     * @return the sum
     */
    public static BigDecimal getSum(SSInpayment iInpayment) {

        BigDecimal iSum = new BigDecimal(0);

        for (SSInpaymentRow iRow: iInpayment.getRows()) {
            BigDecimal iValue = iRow.getValue();

            if (iValue != null) {
                // Convert to the local currency
                iValue = convertToLocal(iRow, iValue);

                iSum = iSum.add(iValue);
            }
        }

        return iSum;

    }

    /**
     * Get the saldo for the sales of the current row in the sales currency, returns empty if no sales
     *
     * @param iInpaymentRow
     * @return the saldo
     */
    public static Optional<BigDecimal> getSaldo(SSInpaymentRow iInpaymentRow) {
        SSInvoice iInvoice = iInpaymentRow.getInvoice(se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices());

        if (iInvoice == null) {
            return Optional.empty();
        }

        return Optional.of(SSInvoiceMath.getSaldo(iInvoice.getNumber()));
    }

    /**
     * Resolve default inpayment amount from invoice saldo.
     * Negative saldo is clamped to zero.
     *
     * @param iInvoice the invoice
     * @return default inpayment amount
     */
    public static BigDecimal getInpaymentAmountForInvoice(SSInvoice iInvoice) {
        if (iInvoice == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal iSaldo = SSInvoiceMath.getSaldo(iInvoice);
        if (iSaldo.signum() < 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return iSaldo;
    }

    /**
     * Resolve default outpayment amount from invoice saldo.
     * Returns the invoice's actual (negative) saldo if it is negative,
     * otherwise zero. This is the mirrored counterpart of
     * {@link #getInpaymentAmountForInvoice(SSInvoice)}, which clamps negative
     * saldo to zero.
     *
     * @param iInvoice the invoice
     * @return default outpayment amount
     */
    public static BigDecimal getOutpaymentAmountForInvoice(SSInvoice iInvoice) {
        if (iInvoice == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal iSaldo = SSInvoiceMath.getSaldo(iInvoice);
        if (iSaldo.signum() < 0) {
            return iSaldo;
        }
        return BigDecimal.ZERO.setScale(2);
    }

    /**
     * Get the difference between the value of the sales in the sales currency and the payed value, in the company currency such as
     *
     * return (Value of row) * (payment currency rate - sales currency rate)
     *
     * @param iInpaymentRow
     * @return the currency rate difference
     */
    public static Optional<BigDecimal> getCurrencyRateDifference(SSInpaymentRow iInpaymentRow) {
        Optional<BigDecimal> iInvoiceSaldo = getSaldo(iInpaymentRow);
        BigDecimal iPaymentValue = iInpaymentRow.getValue();

        if (iInvoiceSaldo.isEmpty() || iPaymentValue == null) {
            return Optional.empty();
        }
        return Optional.of(iInvoiceSaldo.get().subtract(iPaymentValue));
    }

    /**
     * Get the currency rate difference for the whole inpayment, in the company currency
     *
     * @param iInpayment
     * @return the currency rate difference
     */
    public static BigDecimal getCurrencyRateDifference(SSInpayment iInpayment) {
        BigDecimal iSum = new BigDecimal(0);

        for (SSInpaymentRow iRow: iInpayment.getRows()) {
            Optional<BigDecimal> iRowSum = getCurrencyRateDifference(iRow);

            if (iRowSum.isPresent()) {
                iSum = iSum.add(iRowSum.get());
            }
        }

        return iSum;

    }

    /**
     *
     * @param iInpayment
     * @param iCustomer
     */
    public static boolean hasCustomer(SSInpayment iInpayment, SSCustomer iCustomer) {
        List<SSInvoice> iInvoices = se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices();

        for (SSInpaymentRow iRow : iInpayment.getRows()) {
            SSInvoice iInvoice = iRow.getInvoice(iInvoices);

            if (iInvoice != null && iInvoice.hasCustomer(iCustomer)) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     * @param iInpayment
     * @param iInvoice
     */
    public static boolean hasInvoice(SSInpayment iInpayment, SSInvoice iInvoice) {

        for (SSInpaymentRow iRow : iInpayment.getRows()) {
            if (iRow.isPaying(iInvoice)) {
                return true;
            }
        }
        return false;
    }
}
