package se.swedsoft.bookkeeping.data;


import se.swedsoft.bookkeeping.calc.math.SSSupplierInvoiceMath;
import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.calc.util.SSAutoIncrement;
import se.swedsoft.bookkeeping.data.common.SSCurrency;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.common.SSPaymentTerm;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSearchable;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.Optional;


/**
 * User: Andreas Lago
 * Date: 2006-jun-09
 * Time: 14:06:08
 *
 * Leverantörsfaktura
 */
public class SSSupplierInvoice implements SSTableSearchable {
    // Constant for serialization versioning.
    static final long serialVersionUID = 1L;

    // Nummer
    protected Integer iNumber;
    // Datum
    protected LocalDate iDate;
    // Förfallodatum
    protected LocalDate iDueDate;
    // Betalningsvillkor
    protected SSPaymentTerm iPaymentTerm;
    // Leverantörsnummer
    private String iSupplierNr;
    // Leverantörsnamn
    private String iSupplierName;
    // OCR/ referensnummer
    private String iReferencenumber;
    // Valuta
    protected SSCurrency iCurrency;
    // Valutakurs
    protected BigDecimal iCurrencyRate;
    // Total Moms
    protected BigDecimal iTaxSum;
    // Öresavrunding
    protected BigDecimal iRoundingSum;
    // Kontering
    protected SSVoucher iVoucher;
    // manuell kontering
    protected SSVoucher iCorrection;
    // Bokförd
    protected boolean iEntered;
    // Makulerad
    protected boolean iCancelled;
    // Lagerför
    private boolean iStockInfluencing;
    // Om leverantörsfakturan har fakturerats via bangirocentralen
    private boolean iBGCEntered;
    // Journalnummer
    protected String iJournalNumbers;

    // The rows
    protected List<SSSupplierInvoiceRow> iRows;
    // Standard konton
    protected Map<SSDefaultAccount, Integer> iDefaultAccounts;

    // The supplier
    protected transient SSSupplier iSupplier;

    /**
     *
     */
    public SSSupplierInvoice() {
        this(false);
    }

    /**
     * Internal constructor used by persistence/trigger paths that only need a lightweight
     * holder object and must avoid expensive date/voucher initialization.
     *
     * @param lightweightInit {@code true} to skip last-date lookup and auto voucher init
     */
    public SSSupplierInvoice(boolean lightweightInit) {
        iRows = new LinkedList<>();
        if (lightweightInit) {
            iDate = null;
            iDueDate = null;
        } else {
            iDate = getLastLocalDate();
            iDueDate = getLastLocalDate();
        }
        iCurrencyRate = new BigDecimal(1);
        iVoucher = lightweightInit ? new SSVoucher(0, true) : new SSVoucher();
        iCorrection = lightweightInit ? new SSVoucher(0, true) : new SSVoucher();
        iTaxSum = new BigDecimal(0);
        iRoundingSum = new BigDecimal(0);
        iEntered = false;
        iCancelled = false;
        iStockInfluencing = true;
        iDefaultAccounts = new HashMap<>();
        SSNewCompany iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();
        if (iCompany != null && iCompany.getDefaultAccounts() != null) {
            iDefaultAccounts.putAll(iCompany.getDefaultAccounts());
        }

        if (iCompany != null) {
            iCurrency = iCompany.getCurrency();
        }
    }

    /**
     *
     * @param iSupplierInvoice
     */
    public SSSupplierInvoice(SSSupplierInvoice iSupplierInvoice) {
        copyFrom(iSupplierInvoice);
    }

    /**
     * Create a supplierinvoice based on a purchase order
     *
     * @param iPurchaseOrder
     */
    public SSSupplierInvoice(SSPurchaseOrder iPurchaseOrder) {
        iDate = getLastLocalDate();
        iSupplier = iPurchaseOrder.iSupplier;
        iNumber = iPurchaseOrder.iNumber;
        iSupplier = iPurchaseOrder.iSupplier;
        iSupplierNr = iPurchaseOrder.iSupplierNr;
        iSupplierName = iPurchaseOrder.iSupplierName;
        iCurrency = iPurchaseOrder.iCurrency;
        iCurrencyRate = iPurchaseOrder.getCurrencyRate();
        iVoucher = new SSVoucher();
        iCorrection = new SSVoucher();
        iDefaultAccounts = new HashMap<>();
        iRows = new LinkedList<>();
        iRoundingSum = new BigDecimal(0);

        // Copy all default accounts
        for (SSDefaultAccount iDefaultAccount : iPurchaseOrder.getDefaultAccounts().keySet()) {
            iDefaultAccounts.put(iDefaultAccount,
                    iPurchaseOrder.getDefaultAccounts().get(iDefaultAccount));
        }

        generateVoucher();
    }

    // //////////////////////////////////////////////////

    /**
     *
     * @param iSupplierInvoice
     */
    public void copyFrom(SSSupplierInvoice iSupplierInvoice) {
        iNumber = iSupplierInvoice.iNumber;
        iDate = iSupplierInvoice.iDate;
        iPaymentTerm = iSupplierInvoice.iPaymentTerm;
        iDueDate = iSupplierInvoice.iDueDate;
        iSupplierNr = iSupplierInvoice.iSupplierNr;
        iSupplierName = iSupplierInvoice.iSupplierName;
        iReferencenumber = iSupplierInvoice.iReferencenumber;
        iCurrency = iSupplierInvoice.iCurrency;
        iCurrencyRate = iSupplierInvoice.iCurrencyRate;
        iTaxSum = iSupplierInvoice.iTaxSum;
        iRoundingSum = iSupplierInvoice.iRoundingSum;
        iStockInfluencing = iSupplierInvoice.iStockInfluencing;
        iEntered = iSupplierInvoice.iEntered;
        iCancelled = iSupplierInvoice.iCancelled;
        iBGCEntered = iSupplierInvoice.iBGCEntered;
        iJournalNumbers = iSupplierInvoice.iJournalNumbers;

        iVoucher = new SSVoucher(iSupplierInvoice.iVoucher);
        iCorrection = new SSVoucher(iSupplierInvoice.iCorrection);

        iSupplier = iSupplierInvoice.iSupplier;
        iDefaultAccounts = new HashMap<>();

        // Copy all default accounts
        for (SSDefaultAccount iDefaultAccount : iSupplierInvoice.getDefaultAccounts().keySet()) {
            iDefaultAccounts.put(iDefaultAccount,
                    iSupplierInvoice.getDefaultAccounts().get(iDefaultAccount));
        }

        iRows = new LinkedList<>();
        for (SSSupplierInvoiceRow iRow : iSupplierInvoice.iRows) {
            iRows.add(new SSSupplierInvoiceRow(iRow));
        }
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public void doAutoIncrecement() {
        SSNewCompany iCurrentCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();
        SSAutoIncrement iAutoIncrement = iCurrentCompany != null && iCurrentCompany.getAutoIncrement() != null
                ? iCurrentCompany.getAutoIncrement()
                : new SSAutoIncrement();
        int iMax = iAutoIncrement.getNumber("supplierinvoice");
        int iRepositoryMax = se.swedsoft.bookkeeping.data.system.SSPurchaseContext.getMaxSupplierInvoiceId();
        if (iRepositoryMax > iMax) {
            iMax = iRepositoryMax;
        }
        iNumber = iMax + 1;
    }

    /**
     * Returns the date of the most recent supplier invoice.
     *
     * @return the most recent date, or {@code null} if no invoices exist
     */
    public LocalDate getLastLocalDate() {
        List<SSSupplierInvoice> iSupplierInvoices = Repositories.supplierInvoices().findAll();
        LocalDate iMax = null;

        if (!iSupplierInvoices.isEmpty()) {
            iMax = iSupplierInvoices.get(0).iDate;
            for (SSSupplierInvoice iInvoice : iSupplierInvoices) {
                if (iInvoice.iDate != null && (iMax == null || iInvoice.iDate.isAfter(iMax))) {
                    iMax = iInvoice.iDate;
                }
            }
        }
        return iMax;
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
     * @return the due date as a LocalDate
     */
    public LocalDate getLocalDueDate() {
        return iDueDate;
    }

    /**
     * @param iDueDate the due date as a LocalDate
     */
    public void setLocalDueDate(LocalDate iDueDate) {
        this.iDueDate = iDueDate;
    }

    public void setDueDate() {
        if (iPaymentTerm != null) {
            if (iDate == null) {
                iDate = SSDateUtil.today();
            }
            iDueDate = iDate.plusDays(iPaymentTerm.decodeValue());
        } else {
            iDueDate = iDate;
        }
    }

    public void setPaymentTerm(SSPaymentTerm iPaymentTerm) {
        this.iPaymentTerm = iPaymentTerm;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public String getSupplierNr() {
        return iSupplierNr;
    }

    /**
     *
     * @param iSupplierNr
     */
    public void setSupplierNr(String iSupplierNr) {
        this.iSupplierNr = iSupplierNr;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public String getSupplierName() {
        return iSupplierName;
    }

    /**
     *
     * @param iSupplierName
     */
    public void setSupplierName(String iSupplierName) {
        this.iSupplierName = iSupplierName;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public String getReferencenumber() {
        return iReferencenumber;
    }

    /**
     *
     * @param iReferencenumber
     */
    public void setReferencenumber(String iReferencenumber) {
        this.iReferencenumber = iReferencenumber;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public SSCurrency getCurrency() {
        return iCurrency;
    }

    /**
     *
     * @param iCurrency
     */
    public void setCurrency(SSCurrency iCurrency) {
        this.iCurrency = iCurrency;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public BigDecimal getCurrencyRate() {
        return iCurrencyRate;
    }

    /**
     *
     * @param iCurrencyRate
     */
    public void setCurrencyRate(BigDecimal iCurrencyRate) {
        this.iCurrencyRate = iCurrencyRate;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public BigDecimal getTaxSum() {
        if (iTaxSum == null) {
            iTaxSum = new BigDecimal(0);
        }

        return iTaxSum;
    }

    /**
     *
     * @param iTaxSum
     */
    public void setTaxSum(BigDecimal iTaxSum) {
        this.iTaxSum = iTaxSum;
    }

    public BigDecimal getRoundingSum() {
        if (iRoundingSum == null) {
            iRoundingSum = new BigDecimal(0);
        }

        return iRoundingSum;
    }

    /**
     *
     * @param iRoundingSum
     */
    public void setRoundingSum(BigDecimal iRoundingSum) {
        this.iRoundingSum = iRoundingSum;
    }

    // //////////////////////////////////////////////////

    /**
     *
     * @param iSuppliers
     */
    public SSSupplier getSupplier(List<SSSupplier> iSuppliers) {
        if (iSupplier == null) {
            for (SSSupplier iCurrent : iSuppliers) {
                if (iCurrent.getNumber().equals(iSupplierNr)) {
                    iSupplier = iCurrent;
                }
            }
        }
        return iSupplier;
    }

    public SSSupplier getSupplier() {
        return iSupplier;
    }

    /**
     *
     * @param iSupplier
     */
    public void setSupplier(SSSupplier iSupplier) {
        this.iSupplier = iSupplier;
        iSupplierNr = iSupplier == null ? null : iSupplier.getNumber();

        if (iSupplier != null) {
            iSupplierName = iSupplier.getName();
            iCurrency = iSupplier.getCurrency();
        }
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public List<SSSupplierInvoiceRow> getRows() {
        return iRows;
    }

    /**
     *
     * @param iRows
     */
    public void setRows(List<SSSupplierInvoiceRow> iRows) {
        this.iRows = iRows;
    }

    // //////////////////////////////////////////////////

    /**
     * Adds the rows from an supplierinvoice to this supplierinvoice
     *
     * @param iSupplierInvoice
     */
    public void append(SSSupplierInvoice iSupplierInvoice) {
        for (SSSupplierInvoiceRow iRow : iSupplierInvoice.iRows) {
            iRows.add(new SSSupplierInvoiceRow(iRow));
        }
    }

    /**
     * Adds the rows from an purchaseorder to this supplierinvoice
     *
     * @param iPurchaseOrder
     */
    public void append(SSPurchaseOrder iPurchaseOrder) {
        for (SSPurchaseOrderRow iRow : iPurchaseOrder.getRows()) {

            Optional<SSSupplierInvoiceRow> iMatchingRowOpt = SSSupplierInvoiceMath.getMatchingRow(this,
                    iRow);

            if (iMatchingRowOpt.isPresent()) {
                SSSupplierInvoiceRow iMatchingRow = iMatchingRowOpt.get();
                Integer iQuantity = iMatchingRow.getQuantity();

                if (iQuantity != null) {
                    iMatchingRow.setQuantity(iQuantity + iRow.getQuantity());
                } else {
                    iMatchingRow.setQuantity(iRow.getQuantity());
                }
            } else {
                iRows.add(new SSSupplierInvoiceRow(iRow));
            }
        }
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public Map<SSDefaultAccount, Integer> getDefaultAccounts() {
        if (iDefaultAccounts == null) {
            iDefaultAccounts = new HashMap<>();
            SSNewCompany iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();
            if (iCompany != null && iCompany.getDefaultAccounts() != null) {
                iDefaultAccounts.putAll(iCompany.getDefaultAccounts());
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
        Integer iAccountNumber = getDefaultAccount(iDefaultAccount);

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
        if (iDefaultAccounts != null && iDefaultAccounts.containsKey(iDefaultAccount)) {
            return iDefaultAccounts.get(iDefaultAccount);
        } else {
            return iDefaultAccount == null ? null : iDefaultAccount.getDefaultAccountNumber();
        }
    }

    /**
     *
     * @param iDefaultAccounts
     */
    public void setDefaultAccounts(Map<SSDefaultAccount, Integer> iDefaultAccounts) {
        this.iDefaultAccounts = new HashMap<>();
        if (iDefaultAccounts != null) {
            this.iDefaultAccounts.putAll(iDefaultAccounts);
        }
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
    public SSVoucher getCorrection() {
        return iCorrection;
    }

    /**
     *
     * @param iCorrection
     */
    public void setCorrection(SSVoucher iCorrection) {
        this.iCorrection = iCorrection;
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
    public boolean isCancelled() {
        return iCancelled;
    }

    /**
     *
     * @param iCancelled
     */
    public void setCancelled(boolean iCancelled) {
        this.iCancelled = iCancelled;
    }

    /**
     *
     */
    public void setCancelled() {
        iCancelled = true;
    }

    /**
     *
     */
    public void clearCancelled() {
        iCancelled = false;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public boolean isBGCEntered() {
        return iBGCEntered;
    }

    /**
     *
     * @param iBGCEntered
     */
    public void setBGCEntered(boolean iBGCEntered) {
        this.iBGCEntered = iBGCEntered;
    }

    /**
     *
     */
    public void setBGCEntered() {
        iBGCEntered = true;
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
     */
    public boolean isStockInfluencing() {
        return iStockInfluencing;
    }

    /**
     *
     * @param iStockInfluencing
     */
    public void setStockInfluencing(boolean iStockInfluencing) {
        this.iStockInfluencing = iStockInfluencing;
    }

    // //////////////////////////////////////////////////

    public boolean equals(Object obj) {

        if (iNumber == null) {
            return false;
        }

        if (obj instanceof SSSupplierInvoice) {
            SSSupplierInvoice iSale = (SSSupplierInvoice) obj;

            return iNumber.equals(iSale.iNumber);
        }
        return false;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append(iNumber);
        sb.append(", ");
        sb.append(iDate);

        return sb.toString();
    }

    public int hashCode() {
        return iNumber;
    }

    /**
     * Returns the render string to be shown in the tables
     *
     * @return The searchable string
     */
    public String toRenderString() {
        return iNumber == null ? "" : iNumber.toString();
    }

    /**
     *
     * @param iSupplier
     */
    public boolean hasSupplier(SSSupplier iSupplier) {
        return (iSupplierNr != null) && iSupplierNr.equals(iSupplier.getNumber());
    }

    /**
     *
     * @param iProduct
     */
    public boolean hasProduct(SSProduct iProduct) {
        for (SSSupplierInvoiceRow iRow : iRows) {
            if (iRow.hasProduct(iProduct)) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     */
    public SSVoucher generateVoucher() {
        iVoucher = new SSVoucher();
        String iDescription = SSBundle.getBundle().getString(
                "supplierinvoiceframe.voucherdescription");

        if (iNumber == null) {
            doAutoIncrecement();
        }

        SSNewCompany     iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

        SSAccountPlan iAccountPlan = se.swedsoft.bookkeeping.data.system.SSAccountingContext.getCurrentAccountPlan();

        iVoucher = new SSVoucher();
        iVoucher.setLocalDate(SSDateUtil.today());
        iVoucher.setNumber(0);
        iVoucher.setDescription(String.format(iDescription, iNumber));

        // Get the total sum for the sales
        BigDecimal iTotalSum = SSSupplierInvoiceMath.getTotalSum(this);
        BigDecimal iCorrectionSum = SSVoucherMath.getCreditMinusDebetSum(iCorrection);

        iTotalSum = iTotalSum.subtract(iCorrectionSum);

        // Add the total sum to the voucher
        iVoucher.addVoucherRow(
                getDefaultAccount(iAccountPlan, SSDefaultAccount.SupplierDebt).orElse(null), null,
                convertToLocalRounded(iTotalSum));

        // Add roundingsum
        iVoucher.addVoucherRow(getDefaultAccount(iAccountPlan, SSDefaultAccount.Rounding).orElse(null),
                convertToLocalRounded(iRoundingSum));

        // Add the tax 1
        iVoucher.addVoucherRow(
                getDefaultAccount(iAccountPlan, SSDefaultAccount.IncommingTax).orElse(null),
                convertToLocalRounded(iTaxSum), null);

        addConvertedCorrectionRows(iVoucher);

        // Add all products
        for (SSSupplierInvoiceRow iRow : iRows) {
            SSVoucherRow iVoucherRow = new SSVoucherRow();

            iVoucherRow.setDebet(convertToLocalRounded(iRow.getSum().orElse(null)));
            iVoucherRow.setAccount(iRow.getAccount(iAccountPlan.getAccounts()));
            iVoucherRow.setProject(iRow.getProject(se.swedsoft.bookkeeping.data.system.SSProjectContext.getProjects()));
            iVoucherRow.setResultUnit(
                    iRow.getResultUnit(se.swedsoft.bookkeeping.data.system.SSResultUnitContext.getResultUnits()));

            if (iVoucherRow.getAccountNr() != null) {
                iVoucher.addVoucherRow(iVoucherRow);
            }
        }

        iVoucher = finishLocalVoucher(iVoucher, iAccountPlan);

        return iVoucher;
    }

    /**
     * Returns the rate used to convert amounts to the company currency.
     *
     * @return the currency rate, or 1 when no rate is set
     */
    protected BigDecimal getVoucherCurrencyRate() {
        return iCurrencyRate != null ? iCurrencyRate : BigDecimal.ONE;
    }

    /**
     * Converts an amount in the invoice currency to the company currency and rounds it to two decimals,
     * so that voucher rows only contain amounts that can be stored without further rounding.
     *
     * @param pValue the amount in the invoice currency, may be null
     * @return the converted amount rounded to two decimals, or null if the amount is null
     */
    protected BigDecimal convertToLocalRounded(BigDecimal pValue) {
        if (pValue == null) {
            return null;
        }
        return pValue.multiply(getVoucherCurrencyRate()).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Adds copies of the manual correction rows to the voucher, converted to the company currency
     * and rounded to two decimals per row.
     *
     * @param pVoucher the voucher to add the rows to
     */
    protected void addConvertedCorrectionRows(SSVoucher pVoucher) {
        for (SSVoucherRow iCorrectionRow : iCorrection.getRows()) {
            SSVoucherRow iVoucherRow = new SSVoucherRow(iCorrectionRow);

            iVoucherRow.setDebet(convertToLocalRounded(iCorrectionRow.getDebet()));
            iVoucherRow.setCredit(convertToLocalRounded(iCorrectionRow.getCredit()));
            pVoucher.addVoucherRow(iVoucherRow);
        }
    }

    /**
     * Moves negative amounts to the opposite side, books any remaining currency rounding difference
     * on the rounding account, compresses the voucher and removes rows with zero amounts.
     *
     * @param pVoucher     the voucher with all rows in the company currency
     * @param pAccountPlan the account plan used to resolve the rounding account
     * @return the finished voucher
     */
    protected SSVoucher finishLocalVoucher(SSVoucher pVoucher, SSAccountPlan pAccountPlan) {
        BigDecimal iDebetMinusCredit = BigDecimal.ZERO;

        for (SSVoucherRow iRow : pVoucher.getRows()) {
            if (iRow.getDebet() != null && iRow.getDebet().signum() < 0) {
                iRow.setCredit(iRow.getDebet().negate());
                iRow.setDebet(null);
            } else if (iRow.getDebet() == null && iRow.getCredit() != null && iRow.getCredit().signum() < 0) {
                iRow.setDebet(iRow.getCredit().negate());
                iRow.setCredit(null);
            }
            if (iRow.getDebet() != null) {
                iDebetMinusCredit = iDebetMinusCredit.add(iRow.getDebet());
            }
            if (iRow.getCredit() != null) {
                iDebetMinusCredit = iDebetMinusCredit.subtract(iRow.getCredit());
            }
        }

        // Book the difference caused by converting each row separately on the rounding account
        pVoucher.addVoucherRow(getDefaultAccount(pAccountPlan, SSDefaultAccount.Rounding).orElse(null),
                iDebetMinusCredit.negate());

        SSVoucher iCompressed = SSVoucherMath.compress(pVoucher);

        iCompressed.getRows().removeIf(iRow -> (iRow.getDebet() == null || iRow.getDebet().signum() == 0)
                && (iRow.getCredit() == null || iRow.getCredit().signum() == 0));

        return iCompressed;
    }

}
