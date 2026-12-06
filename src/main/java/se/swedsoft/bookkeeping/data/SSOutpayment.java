package se.swedsoft.bookkeeping.data;


import se.swedsoft.bookkeeping.calc.math.SSOutpaymentMath;
import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.calc.util.SSAutoIncrement;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSearchable;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;


/**
 * User: Andreas Lago
 * Date: 2006-apr-07
 * Time: 10:43:47
 */
public class SSOutpayment implements SSTableSearchable {

    // Constant for serialization versioning.
    static final long serialVersionUID = 1L;

    // Inbetalningsnummer
    private Integer iNumber;
    // Inbetalningsdatum
    private LocalDate iDate;
    // Text
    private String iText;
    // Rader
    private List<SSOutpaymentRow> iRows;
    // Verifikation
    private SSVoucher iVoucher;
    // Differensverifikation
    private SSVoucher iDifference;
    // Bokförd
    private boolean iEntered;

    // Journalnummer
    private String iJournalNumbers;

    // Standard konton
    protected Map<SSDefaultAccount, Integer> iDefaultAccounts;

    // //////////////////////////////////////////////////

    /**
     * Default constructor
     */
    public SSOutpayment() {
        iRows = new LinkedList<>();
        iVoucher = new SSVoucher();
        iDifference = new SSVoucher();
        iEntered = false;
        iDefaultAccounts = new HashMap<>();
        iDefaultAccounts.putAll(
                se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getDefaultAccounts());

    }

    /**
     * Copy constructor
     *
     * @param iOutpayment
     */
    public SSOutpayment(SSOutpayment iOutpayment) {
        copyFrom(iOutpayment);
    }

    /**
     * Clone constructor
     *
     * @param iOutpayment
     * @param iNumber
     */
    public SSOutpayment(SSOutpayment iOutpayment, Integer iNumber) {
        copyFrom(iOutpayment);

        this.iNumber = iNumber;
    }

    // //////////////////////////////////////////////////

    /**
     *
     * @param iOutpayment
     */
    public void copyFrom(SSOutpayment iOutpayment) {
        iNumber = iOutpayment.iNumber;
        iDate = iOutpayment.iDate;
        iText = iOutpayment.iText;
        iEntered = iOutpayment.iEntered;
        iJournalNumbers = iOutpayment.iJournalNumbers;
        iVoucher = new SSVoucher(iOutpayment.iVoucher);
        iDifference = new SSVoucher(iOutpayment.iDifference);
        iRows = new LinkedList<>();
        iDefaultAccounts = new HashMap<>();

        // Copy all rows
        for (SSOutpaymentRow iRow : iOutpayment.iRows) {
            iRows.add(new SSOutpaymentRow(iRow));
        }

        // Copy all default accounts
        iDefaultAccounts.putAll(iOutpayment.getDefaultAccounts());
    }

    // //////////////////////////////////////////////////

    /**
     * Sets the number of this voucher as the maxinum mumber + 1
     */
    public void doAutoIncrecement() {
        List<SSOutpayment> iOutpayments = Repositories.outpayments().findAll();

        SSNewCompany iCurrentCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();
        SSAutoIncrement iAutoIncrement = iCurrentCompany != null && iCurrentCompany.getAutoIncrement() != null
                ? iCurrentCompany.getAutoIncrement()
                : new SSAutoIncrement();
        int iNumber = iAutoIncrement.getNumber("outpayment");

        for (SSOutpayment iOutpayment: iOutpayments) {
            if (iOutpayment.iNumber != null && iOutpayment.iNumber > iNumber) {
                iNumber = iOutpayment.iNumber;
            }
        }
        this.iNumber = iNumber + 1;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public Integer getNumber() {
        return iNumber;
    }

    /**
     *
     * @param iNumber
     */
    public void setNumber(Integer iNumber) {
        this.iNumber = iNumber;
    }

    // //////////////////////////////////////////////////

    /**
     * @return the date as a LocalDate
     */
    public LocalDate getLocalDate() {
        return iDate;
    }

    /**
     * @param iDate the date as a LocalDate
     */
    public void setLocalDate(LocalDate iDate) {
        this.iDate = iDate;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public String getText() {
        return iText;
    }

    /**
     *
     * @param iText
     */
    public void setText(String iText) {
        this.iText = iText;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public Map<SSDefaultAccount, Integer> getDefaultAccounts() {
        if (iDefaultAccounts == null) {
            SSNewCompany iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

            if (iCompany != null) {
                iDefaultAccounts = iCompany.getDefaultAccounts();
                iCompany = null;
            }
        }
        return iDefaultAccounts;
    }

    /**
     *
     * @param iAccountPlan
     * @param iDefaultAccount
     */
    public Optional<SSAccount> getDefaultAccount(SSAccountPlan iAccountPlan, SSDefaultAccount iDefaultAccount) {
        Map<SSDefaultAccount, Integer> iAccounts = getDefaultAccounts();
        Integer iAccountNumber = iAccounts == null ? null : iAccounts.get(iDefaultAccount);

        if (iAccountNumber == null) {
            iAccountNumber = iDefaultAccount.getDefaultAccountNumber();
        }
        if (iAccountNumber == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(iAccountPlan.getAccount(iAccountNumber));
    }

    /**
     *
     * @param iDefaultAccount
     */
    public Integer getDefaultAccount(SSDefaultAccount iDefaultAccount) {
        return iDefaultAccounts.get(iDefaultAccount);
    }

    /**
     *
     * @param iDefaultAccounts
     */
    public void setDefaultAccounts(Map<SSDefaultAccount, Integer> iDefaultAccounts) {
        this.iDefaultAccounts = iDefaultAccounts;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public List<SSOutpaymentRow> getRows() {
        if (iRows == null) {
            iRows = new LinkedList<>();
        }
        return iRows;
    }

    /**
     *
     * @param iRows
     */
    public void setRows(List<SSOutpaymentRow> iRows) {
        this.iRows = iRows;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public SSVoucher getVoucher() {
        return iVoucher;
    }

    /**
     *
     * @param iVoucher
     */
    public void setVoucher(SSVoucher iVoucher) {
        this.iVoucher = iVoucher;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public SSVoucher getDifference() {
        if (iDifference == null) {
            iDifference = new SSVoucher();
        }

        return iDifference;
    }

    /**
     *
     * @param iDifference
     */
    public void setDifference(SSVoucher iDifference) {
        this.iDifference = iDifference;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public boolean isEntered() {
        return iEntered;
    }

    /**
     *
     * @param iEntered
     */
    public void setEntered(boolean iEntered) {
        this.iEntered = iEntered;
    }

    /**
     *
     */
    public void setEntered() {
        iEntered = true;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public String getJournalNumbers() {
        return iJournalNumbers;
    }

    /**
     *
     * @param iJournalNumbers
     */
    public void setJournalNumbers(String iJournalNumbers) {
        this.iJournalNumbers = iJournalNumbers;
    }

    // //////////////////////////////////////////////////

    /**
     *
     * @param iSupplierInvoices
     */
    public void addInvoices(List<SSSupplierInvoice> iSupplierInvoices) {
        for (SSSupplierInvoice iSupplierInvoice : iSupplierInvoices) {
            SSOutpaymentRow iRow = new SSOutpaymentRow();

            iRow.setSupplierInvoice(iSupplierInvoice);

            iRows.add(iRow);
        }
    }

    public List<SSSupplierInvoice> getSupplierInvoices() {
        List<SSSupplierInvoice> iSupplierInvoices = new LinkedList<>();

        for (SSOutpaymentRow iRow : iRows) {
            if (iRow.getSupplierInvoice(Repositories.supplierInvoices().findAll()) != null) {
                iSupplierInvoices.add(
                        iRow.getSupplierInvoice(Repositories.supplierInvoices().findAll()));
            }
        }
        return iSupplierInvoices;
    }

    // //////////////////////////////////////////////////

    /**
     * Returns true if this inpayment contains the sales, false othervise
     *
     * @param iInvoice
     *
     * @return if the inpayment contains the sales
     */
    public boolean isPaying(SSSupplierInvoice iInvoice) {
        for (SSOutpaymentRow iRow: iRows) {
            if (iRow.isPaying(iInvoice)) {
                return true;
            }
        }
        return false;
    }

    public Optional<String> getDefaultDescription() {
        Optional<String> iJoinedInvoiceNumbers = getJoinedInvoiceNumbers();
        if (iJoinedInvoiceNumbers.isEmpty()) {
            return Optional.empty();
        }
        String iTemplate = SSBundle.getBundle().getString("outpaymentframe.defaultdescription");
        return Optional.of(String.format(iTemplate, iJoinedInvoiceNumbers.get()));
    }

    /**
     * Builds the default description for a debt refund (inpayment of a negative
     * supplier invoice saldo), e.g. "Inbetalning skuld leverantörsfaktura X".
     *
     * @return the debt refund description, or empty if no invoice is selected
     */
    public Optional<String> getDebtRefundDescription() {
        Optional<String> iJoinedInvoiceNumbers = getJoinedInvoiceNumbers();
        if (iJoinedInvoiceNumbers.isEmpty()) {
            return Optional.empty();
        }
        String iTemplate = SSBundle.getBundle().getString("outpaymentframe.refund.defaultdescription");
        return Optional.of(String.format(iTemplate, iJoinedInvoiceNumbers.get()));
    }

    // //////////////////////////////////////////////////

    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append(iNumber);
        sb.append(", ");
        sb.append(iText);
        return sb.toString();
    }

    /**
     * Returns the render string to be shown in the tables
     *
     * @return The searchable string
     */
    public String toRenderString() {
        return iNumber == null ? null : iNumber.toString();
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof SSOutpayment)) {
            return false;
        }
        return iNumber.equals(((SSOutpayment) obj).iNumber);
    }

    /**
     *
     */
    public SSVoucher generateVoucher() {
        BigDecimal iSum = SSOutpaymentMath.getSum(this);

        // A negative row sum is a debt refund (inpayment of a negative supplier invoice saldo).
        boolean iIsDebtRefund = iSum.signum() < 0;

        String iDescriptionTemplate = SSBundle.getBundle().getString(
                iIsDebtRefund ? "outpaymentframe.voucherrefunddescription" : "outpaymentframe.voucherdescription");
        String iInvoiceDescriptionTemplate = SSBundle.getBundle().getString(
                iIsDebtRefund ? "outpaymentframe.voucherrefundinvoicedescription"
                        : "outpaymentframe.voucherinvoicedescription");

        SSAccountPlan iAccountPlan = se.swedsoft.bookkeeping.data.system.SSAccountingContext.getCurrentAccountPlan();

        BigDecimal iDifferenceSum = SSVoucherMath.getCreditMinusDebetSum(iDifference);

        iSum = iSum.add(iDifferenceSum);

        iVoucher = new SSVoucher();
        iVoucher.setLocalDate(SSDateUtil.today());
        iVoucher.setNumber(0);
        String iDescription = String.format(iDescriptionTemplate, iNumber);
        Optional<String> iJoinedInvoiceNumbers = getJoinedInvoiceNumbers();
        if (iJoinedInvoiceNumbers.isPresent()) {
            iDescription += ", " + String.format(iInvoiceDescriptionTemplate, iJoinedInvoiceNumbers.get());
        }
        iVoucher.setDescription(iDescription);

        // Add the sum
        iVoucher.addVoucherRow(
                getDefaultAccount(iAccountPlan, SSDefaultAccount.SupplierDebt).orElse(null), iSum);

        // Add all rows from the difference voucher
        for (SSVoucherRow iVoucherRow : iDifference.getRows()) {
            iVoucher.addVoucherRow(new SSVoucherRow(iVoucherRow));
        }

        // Add all sales payments
        for (SSOutpaymentRow iRow : iRows) {
            SSVoucherRow iVoucherRow = new SSVoucherRow();

            BigDecimal iValue = SSOutpaymentMath.convertToLocal(iRow, iRow.getValue());

            iVoucherRow.setValue(iValue.negate());
            iVoucherRow.setAccount(
                    getDefaultAccount(iAccountPlan, SSDefaultAccount.OutPayment).orElse(null));

            iVoucher.addVoucherRow(iVoucherRow);
        }
        iVoucher = SSVoucherMath.compress(iVoucher);

        return iVoucher;
    }

    private Optional<String> getJoinedInvoiceNumbers() {
        Set<Integer> iInvoiceNumbers = new LinkedHashSet<>();
        for (SSOutpaymentRow iRow : getRows()) {
            Integer iInvoiceNumber = iRow.getInvoiceNr();
            if (iInvoiceNumber != null) {
                iInvoiceNumbers.add(iInvoiceNumber);
            }
        }
        if (iInvoiceNumbers.isEmpty()) {
            return Optional.empty();
        }

        StringBuilder iJoinedInvoiceNumbers = new StringBuilder();
        for (Integer iInvoiceNumber : iInvoiceNumbers) {
            if (iJoinedInvoiceNumbers.length() > 0) {
                iJoinedInvoiceNumbers.append(", ");
            }
            iJoinedInvoiceNumbers.append(iInvoiceNumber);
        }
        return Optional.of(iJoinedInvoiceNumbers.toString());
    }

}
