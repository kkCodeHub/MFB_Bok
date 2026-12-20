package se.swedsoft.bookkeeping.data;


import se.swedsoft.bookkeeping.calc.math.SSInvoiceMath;
import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.calc.util.SSAutoIncrement;
import se.swedsoft.bookkeeping.data.base.SSSale;
import se.swedsoft.bookkeeping.data.base.SSSaleRow;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.common.SSInvoiceLifecycleStatus;
import se.swedsoft.bookkeeping.data.common.SSInvoiceType;
import se.swedsoft.bookkeeping.data.common.SSPaymentTerm;
import se.swedsoft.bookkeeping.data.common.SSTaxCode;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSMasterdataContext;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;


/**
 * User: Andreas Lago
 * Date: 2006-mar-30
 * Time: 12:24:20
 */
public class SSInvoice extends SSSale {
    // Constant for serialization versioning.
    static final long serialVersionUID = 1L;

    // Typ av faktura
    protected SSInvoiceType iType;
    // Valutakurs
    protected BigDecimal iCurrencyRate;
    // Förfallodag
    protected LocalDate iPaymentDay;
    // Kontering
    protected SSVoucher iVoucher;
    // Ert order/avtalsnummer
    protected String iYourOrderNumber;
    // OCR nummret om fakturan är utskriven som ocr faktura
    protected String iOCRNumber;

    // Bokförd
    protected boolean iEntered;
    // Makulerad
    protected boolean iCancelled;
    // Antal påminnelser
    protected int iNumReminders;
    // Räntefakturerad
    protected boolean iInterestInvoiced;
    // Lagerför
    private boolean iStockInfluencing;
    private boolean iPrintSwish;
    private boolean iPrintSubtext;
    private String iFileSubtext;
    private int iSubtextSize;

    private String iOrderNumbers;
    private String iJournalNumbers;
    private Integer iOriginInvoiceNumber;

    // //////////////////////////////////////////////////

    /**
     * Default constructor
     */
    public SSInvoice() {
        iType = SSInvoiceType.NORMAL;
        iCurrencyRate = new BigDecimal(1);
        iVoucher = new SSVoucher();
        iOCRNumber = null;
        iOrderNumbers = SSBundle.getBundle().getString("invoiceframe.invoiceNoOrders");
        iPrinted = false;
        iCancelled = false;
        iInterestInvoiced = false;
        iStockInfluencing = true;
        iNumReminders = 0;
        if (iPaymentTerm != null) {
            iPaymentDay = iPaymentTerm.addDaysToLocalDate(SSDateUtil.today());
        }
    }

    /**
     * Copy constructor
     *
     * @param iInvoice
     */
    public SSInvoice(SSInvoice iInvoice) {
        copyFrom(iInvoice);
    }

    /**
     * Creates a new sales with the number as the lastest sales number + 1
     *
     * @param iInvoiceType
     */
    public SSInvoice(SSInvoiceType iInvoiceType) {
        this();

        setType(iInvoiceType);
        if (iType == SSInvoiceType.CASH) {
            getCashPaymentTerm().ifPresent(this::setPaymentTerm);
        }

        SSNewCompany iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

        if (iCompany != null) {
            setDelayInterest(iCompany.getDelayInterest());

            setText(iCompany.getStandardText(SSStandardText.Customerinvoice).orElse(null));

            setTaxRate1(iCompany.getTaxRate1());
            setTaxRate2(iCompany.getTaxRate2());
            setTaxRate3(iCompany.getTaxRate3());
            setDefaultAccounts(iCompany.getDefaultAccounts());
            setOurContactPerson(iCompany.getContactPerson());
        }
    }

    /**
     *  Creates an sales based on a order
     *
     * @param iOrder
     */
    public SSInvoice(SSOrder iOrder) {
        this();

        copyFrom(iOrder);

        iCurrencyRate = iOrder.getCurrencyRate();
        iVoucher = new SSVoucher();
        iDate = SSDateUtil.today();
        iRows = new LinkedList<>();

        SSNewCompany iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

        if (iCompany != null) {
            iText = iCompany.getStandardText(SSStandardText.Customerinvoice).orElse(null);
        }
    }

    @Override
    public void setCustomer(SSCustomer iCustomer) {
        super.setCustomer(iCustomer);
        iPrintSwish = iCustomer.isPrintSwish();
        iPrintSubtext = iCustomer.isPrintSubtext();
        iFileSubtext = iCustomer.getFileSubtext();
        iSubtextSize = iCustomer.getSubtextSize();
    }

    // //////////////////////////////////////////////////

    /**
     * @param iInvoice
     */
    public void copyFrom(SSInvoice iInvoice) {
        super.copyFrom(iInvoice);

        iCurrencyRate = iInvoice.getCurrencyRate();
        iPaymentDay = iInvoice.iPaymentDay;
        iYourOrderNumber = iInvoice.iYourOrderNumber;
        iType = iInvoice.iType;
        iEntered = iInvoice.iEntered;
        iCancelled = iInvoice.iCancelled;
        iStockInfluencing = iInvoice.iStockInfluencing;
        iPrintSwish = iInvoice.iPrintSwish;
        iPrintSubtext = iInvoice.iPrintSubtext;
        iFileSubtext = iInvoice.iFileSubtext;
        iSubtextSize = iInvoice.iSubtextSize;
        iInterestInvoiced = iInvoice.iInterestInvoiced;
        iNumReminders = iInvoice.iNumReminders;
        iOCRNumber = iInvoice.iOCRNumber;
        iOrderNumbers = iInvoice.iOrderNumbers;
        iJournalNumbers = iInvoice.iJournalNumbers;
        iOriginInvoiceNumber = iInvoice.iOriginInvoiceNumber;
        iVoucher = new SSVoucher(iInvoice.iVoucher);
    }

    // //////////////////////////////////////////////////

    /**
     * Auto increment the sales number
     */
    @Override
    public void doAutoIncrecement() {
        SSNewCompany iCurrentCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();
        SSAutoIncrement iAutoIncrement = iCurrentCompany != null && iCurrentCompany.getAutoIncrement() != null
                ? iCurrentCompany.getAutoIncrement()
                : new SSAutoIncrement();
        int iNumber = iAutoIncrement.getNumber("invoice");

        for (SSInvoice iInvoice: se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices()) {

            if (iInvoice.getNumber() != null && iInvoice.getNumber() > iNumber) {
                iNumber = iInvoice.getNumber();
            }
        }
        setNumber(iNumber + 1);
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public SSInvoiceType getType() {
        if (iType == null) {
            iType = SSInvoiceType.NORMAL;
        }
        return iType;
    }

    /**
     *
     * @param iType
     */
    public void setType(SSInvoiceType iType) {
        this.iType = iType;
        if (iType == SSInvoiceType.CASH) {
            iInterestInvoiced = true;
        }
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
     * @return the due date as a LocalDate
     */
    public LocalDate getLocalDueDate() {
        return iPaymentDay;
    }

    /**
     * @param iPaymentDay the due date as a LocalDate
     */
    public void setLocalDueDate(LocalDate iPaymentDay) {
        this.iPaymentDay = iPaymentDay;
    }

    /**
     * Set the duedate depending on the invoice date and the payment term
     */
    public void setDueDate() {
        if (getType() == SSInvoiceType.CASH) {
            Optional<SSPaymentTerm> iCashPaymentTerm = getCashPaymentTerm();
            if (iCashPaymentTerm.isPresent()) {
                iPaymentDay = iDate.plusDays(iCashPaymentTerm.get().decodeValue());
            } else {
                iPaymentDay = iDate;
            }
            return;
        }
        if (iPaymentTerm != null) {
            iPaymentDay = iDate.plusDays(iPaymentTerm.decodeValue());
        } else {
            iPaymentDay = iDate;
        }
    }

    private Optional<SSPaymentTerm> getCashPaymentTerm() {
        return SSMasterdataContext.getPaymentTerm("Kontant");
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public String getYourOrderNumber() {
        return iYourOrderNumber;
    }

    /**
     *
     * @param iYourOrderNumber
     */
    public void setYourOrderNumber(String iYourOrderNumber) {
        this.iYourOrderNumber = iYourOrderNumber;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public SSVoucher getVoucher() {
        if (iVoucher == null) {
            generateVoucher();
        }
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
    public boolean hasOCRNumber() {
        return iOCRNumber != null;
    }

    /**
     *
     */
    public String getOCRNumber() {
        return iOCRNumber;
    }

    /**
     *
     * @param iOCRNumber
     */
    public void setOCRNumber(String iOCRNumber) {
        this.iOCRNumber = iOCRNumber;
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

    /**
     * Returns the current persisted invoice lifecycle status.
     *
     * @return the status for the current invoice
     */
    public SSInvoiceLifecycleStatus getLifecycleStatus() {
        return iCancelled ? SSInvoiceLifecycleStatus.CANCELLED : SSInvoiceLifecycleStatus.NORMAL;
    }

    /**
     * Resolves lifecycle status when physical delete state is known by caller logic.
     *
     * @param iPhysicallyDeleted true when invoice is already physically deleted from storage
     * @return lifecycle status including physical deletion state
     */
    public SSInvoiceLifecycleStatus getLifecycleStatus(boolean iPhysicallyDeleted) {
        return iPhysicallyDeleted ? SSInvoiceLifecycleStatus.PHYSICALLY_DELETED : getLifecycleStatus();
    }

    // //////////////////////////////////////////////////

    public String getOrderNumbers() {
        return iOrderNumbers;
    }

    public void setOrderNumbers(String iOrderNumbers) {
        this.iOrderNumbers = iOrderNumbers;
    }

    public void setOrderNumers(List<SSOrder> iOrders) {
        String iOrdersForInvoice = "";

        for (SSOrder iOrder : iOrders) {
            iOrdersForInvoice += iOrder.getNumber() + ", ";
        }
        iOrdersForInvoice = iOrdersForInvoice.substring(0,
                iOrdersForInvoice.lastIndexOf(", "));
        iOrderNumbers = iOrdersForInvoice;
    }

    public String getJournalNumbers() {
        return iJournalNumbers;
    }

    public void setJournalNumbers(String iJournalNumbers) {
        this.iJournalNumbers = iJournalNumbers;
    }

    public Integer getOriginInvoiceNumber() {
        return iOriginInvoiceNumber;
    }

    public void setOriginInvoiceNumber(Integer iOriginInvoiceNumber) {
        this.iOriginInvoiceNumber = iOriginInvoiceNumber;
    }

    /**
     *
     */
    public boolean isInterestInvoiced() {
        return iInterestInvoiced;
    }

    /**
     *
     * @param iInterestInvoiced
     */
    public void setInterestInvoiced(boolean iInterestInvoiced) {
        this.iInterestInvoiced = iInterestInvoiced;
    }

    // //////////////////////////////////////////////////

    /**
     *
     */
    public int getNumReminders() {
        return iNumReminders;
    }

    /**
     *
     * @param iNumReminders
     */
    public void setNumRemainders(int iNumReminders) {
        this.iNumReminders = iNumReminders;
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

    public boolean isPrintSwish() {
       return iPrintSwish;
    }

    public void setPrintSwish(boolean iPrintSwish) {
       this.iPrintSwish = iPrintSwish;
    }

    public boolean isPrintSubtext() {
       return iPrintSubtext;
    }

    public void setPrintSubtext(boolean iPrintSubtext) {
       this.iPrintSubtext = iPrintSubtext;
    }

    public String getFileSubtext() {
       return iFileSubtext;
    }

    public void setFileSubtext(String iFileSubtext) {
       this.iFileSubtext = iFileSubtext;
    }

    public int getSubtextSize() {
       return iSubtextSize;
    }

    public void setSubtextSize(int iSubtextSize) {
       this.iSubtextSize = iSubtextSize;
    }

    // //////////////////////////////////////////////////

    /**
     * Adds the rows from an order to this invoice
     *
     * @param iOrder
     */
    public void append(SSOrder iOrder) {
        for (SSSaleRow iRow : iOrder.getRows()) {

            Optional<SSSaleRow> iMatchingRowOpt = SSInvoiceMath.getMatchingRow(this, iRow);

            if (iMatchingRowOpt.isPresent()) {
                SSSaleRow iMatchingRow = iMatchingRowOpt.get();
                Integer iQuantity = iMatchingRow.getQuantity();

                if (iQuantity != null) {
                    iMatchingRow.setQuantity(iQuantity + iRow.getQuantity());
                } else {
                    iMatchingRow.setQuantity(iRow.getQuantity());

                }
            } else {
                iRows.add(new SSSaleRow(iRow));
            }
        }
    }

    /**
     * Returns true if sales customer is the same customer as the supplied
     *
     * @param iCustomer
     */
    public boolean hasCustomer(SSCustomer iCustomer) {
        return (iCustomerNr != null) && iCustomerNr.equals(iCustomer.getNumber());
    }

    public int hashCode() {
        if (iNumber != null) {
            return iNumber;
        }

        return super.hashCode();
    }

    /**
     * Generates the voucher (kontering) for this invoice in the company currency.
     *
     * Each row net sum is first converted with the invoice currency rate (identity when no rate is set).
     * Tax, rounding and total sums are then recalculated from the converted row sums, so that rounding
     * to whole units is performed in the company currency.
     *
     * @return the generated voucher
     */
    public SSVoucher generateVoucher() {
        String iDescription = SSBundle.getBundle().getString(
                "invoiceframe.voucherdescription");

        SSAccountPlan iAccountPlan = se.swedsoft.bookkeeping.data.system.SSAccountingContext.getCurrentAccountPlan();

        iVoucher = new SSVoucher();
        iVoucher.setLocalDate(SSDateUtil.today());
        iVoucher.setNumber(0);
        iVoucher.setDescription(String.format(iDescription, iNumber));

        BigDecimal iRate = getVoucherCurrencyRate();
        VoucherSums iSums = calculateVoucherSums(iRate);
        Map<SSTaxCode, BigDecimal> iTaxSum = iSums.taxSum();
        BigDecimal iTotalSum = iSums.totalSum();
        BigDecimal iRoundingSum = iSums.roundingSum();
        boolean iRoundingEnabled = iSums.roundingEnabled();

        // Add the total sum to the voucher
        if (iType == SSInvoiceType.NORMAL || iType == SSInvoiceType.INTEREST) {
            SSAccount iCustomerClaimAccount = getDefaultAccount(iAccountPlan, SSDefaultAccount.CustomerClaim)
                    .orElse(null);
            if (iCustomerClaimAccount == null) {
                iCustomerClaimAccount = SSDefaultAccount.CustomerClaim.getAccount(iAccountPlan);
            }
            if (iCustomerClaimAccount == null) {
                iCustomerClaimAccount = new SSAccount(SSDefaultAccount.CustomerClaim.getDefaultAccountNumber());
            }
            iVoucher.addVoucherRow(
                    iCustomerClaimAccount,
                    iTotalSum, null);
        }
        if (iType == SSInvoiceType.CASH) {
            iVoucher.addVoucherRow(getDefaultAccount(iAccountPlan, SSDefaultAccount.Cash).orElse(null),
                    iTotalSum, null);
        }

        // Add the rounding
        if (iRoundingEnabled) {
            iVoucher.addVoucherRow(
                    getDefaultAccount(iAccountPlan, SSDefaultAccount.Rounding).orElse(null),
                    iRoundingSum.negate());
        }

        // Add the tax if not tax free
        if (!iTaxFree) {
            // Add the tax 1
            iVoucher.addVoucherRow(getDefaultAccount(iAccountPlan, SSDefaultAccount.Tax1).orElse(null),
                    null, iTaxSum.get(SSTaxCode.TAXRATE_1));
            // Add the tax 2
            iVoucher.addVoucherRow(getDefaultAccount(iAccountPlan, SSDefaultAccount.Tax2).orElse(null),
                    null, iTaxSum.get(SSTaxCode.TAXRATE_2));
            // Add the tax 3
            iVoucher.addVoucherRow(getDefaultAccount(iAccountPlan, SSDefaultAccount.Tax3).orElse(null),
                    null, iTaxSum.get(SSTaxCode.TAXRATE_3));
        }

        // Add all products
        for (SSSaleRow iRow : iRows) {
            SSVoucherRow iVoucherRow = new SSVoucherRow();

            iVoucherRow.setCredit(convertRowSum(iRow, iRate));
            iVoucherRow.setAccount(iRow.getAccount(iAccountPlan.getAccounts()));
            iVoucherRow.setProject(iRow.getProject(se.swedsoft.bookkeeping.data.system.SSProjectContext.getProjects()));
            iVoucherRow.setResultUnit(
                    iRow.getResultUnit(se.swedsoft.bookkeeping.data.system.SSResultUnitContext.getResultUnits()));
            if (iVoucherRow.getAccountNr() != null) {
                iVoucher.addVoucherRow(iVoucherRow);
            }
        }

        for (SSVoucherRow iRow : iVoucher.getRows()) {
            if (iRow.isDebet()) {
                if (iRow.getDebet().compareTo(new BigDecimal(0)) == -1) {
                    iRow.setCredit(iRow.getDebet().negate());
                    iRow.setDebet(null);
                }
            } else {
                if (iRow.getCredit().compareTo(new BigDecimal(0)) == -1) {
                    iRow.setDebet(iRow.getCredit().negate());
                    iRow.setCredit(null);
                }
            }
        }

        iVoucher = SSVoucherMath.compress(iVoucher);

        // Filter out rows with 0.00 debet and 0.00 credit
        iVoucher.getRows().removeIf(row -> {
            BigDecimal debet = row.getDebet();
            BigDecimal credit = row.getCredit();
            return (debet == null || debet.compareTo(BigDecimal.ZERO) == 0) &&
                   (credit == null || credit.compareTo(BigDecimal.ZERO) == 0);
        });

        return iVoucher;
    }

    /**
     * Tax, total and rounding sums for a voucher, all expressed in the company currency.
     *
     * @param taxSum          converted tax sum per tax code
     * @param totalSum        total sum, rounded to whole units when rounding is enabled
     * @param roundingSum     total sum minus the unrounded total sum
     * @param roundingEnabled true if the total sum is rounded to whole units
     */
    protected record VoucherSums(Map<SSTaxCode, BigDecimal> taxSum, BigDecimal totalSum,
                                 BigDecimal roundingSum, boolean roundingEnabled) {
    }

    /**
     * Returns the rate used to convert row sums to the company currency.
     *
     * @return the currency rate, or 1 when no rate is set
     */
    protected BigDecimal getVoucherCurrencyRate() {
        return iCurrencyRate != null ? iCurrencyRate : BigDecimal.ONE;
    }

    /**
     * Converts a row net sum to the company currency and rounds it to two decimals, so that voucher rows
     * only contain amounts that can be stored without further rounding.
     *
     * @param pRow  the sale row
     * @param pRate the currency rate to apply
     * @return the converted row sum rounded to two decimals, or null if the row has no sum
     */
    protected static BigDecimal convertRowSum(SSSaleRow pRow, BigDecimal pRate) {
        return pRow.getSum().map(iSum -> iSum.multiply(pRate).setScale(2, RoundingMode.HALF_UP)).orElse(null);
    }

    /**
     * Converts each row net sum with the given rate (rounded to two decimals) and recalculates tax
     * (rounded to two decimals per tax code), total and rounding from the rounded amounts.
     *
     * @param pRate the currency rate to apply to each row net sum
     * @return the calculated sums in the company currency
     */
    protected VoucherSums calculateVoucherSums(BigDecimal pRate) {
        Map<SSTaxCode, BigDecimal> iTaxSum = new EnumMap<>(SSTaxCode.class);
        for (SSTaxCode iTaxCode : SSTaxCode.values()) {
            iTaxSum.put(iTaxCode, BigDecimal.ZERO);
        }
        BigDecimal iNetSum = BigDecimal.ZERO;

        for (SSSaleRow iRow : iRows) {
            BigDecimal iConvertedRowSum = convertRowSum(iRow, pRate);
            if (iConvertedRowSum == null) {
                continue;
            }
            iNetSum = iNetSum.add(iConvertedRowSum);

            BigDecimal iRowTaxRate = getNormalizedTaxRate(iRow.getTaxCode());
            if (!iTaxFree && iRowTaxRate != null) {
                iTaxSum.merge(iRow.getTaxCode(), iConvertedRowSum.multiply(iRowTaxRate), BigDecimal::add);
            }
        }

        iTaxSum.replaceAll((iTaxCode, iTax) -> iTax.setScale(2, RoundingMode.HALF_UP));

        BigDecimal iUnroundedTotalSum = iNetSum;
        if (!iTaxFree) {
            iUnroundedTotalSum = iUnroundedTotalSum
                    .add(iTaxSum.get(SSTaxCode.TAXRATE_1))
                    .add(iTaxSum.get(SSTaxCode.TAXRATE_2))
                    .add(iTaxSum.get(SSTaxCode.TAXRATE_3));
        }

        boolean iRoundingEnabled =
                !se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().isRoundingOff();
        BigDecimal iTotalSum = iRoundingEnabled
                ? iUnroundedTotalSum.setScale(0, RoundingMode.HALF_UP)
                : iUnroundedTotalSum;

        return new VoucherSums(iTaxSum, iTotalSum, iTotalSum.subtract(iUnroundedTotalSum), iRoundingEnabled);
    }

    private BigDecimal getNormalizedTaxRate(SSTaxCode pTaxCode) {
        if (pTaxCode == null) {
            return null;
        }
        switch (pTaxCode) {
            case TAXRATE_1:
                return getNormalizedTaxRate1();
            case TAXRATE_2:
                return getNormalizedTaxRate2();
            case TAXRATE_3:
                return getNormalizedTaxRate3();
            default:
                return null;
        }
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof SSInvoice)) {
            return false;
        }
        return iNumber.equals(((SSInvoice) obj).getNumber());
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.data.SSInvoice");
        sb.append("{iCurrencyRate=").append(iCurrencyRate);
        sb.append(", iEntered=").append(iEntered);
        sb.append(", iCancelled=").append(iCancelled);
        sb.append(", iInterestInvoiced=").append(iInterestInvoiced);
        sb.append(", iNumReminders=").append(iNumReminders);
        sb.append(", iOCRNumber='").append(iOCRNumber).append('\'');
        sb.append(", iOrderNumbers='").append(iOrderNumbers).append('\'');
        sb.append(", iJournalNumbers='").append(iJournalNumbers).append('\'');
        sb.append(", iOriginInvoiceNumber=").append(iOriginInvoiceNumber);
        sb.append(", iPaymentDay=").append(iPaymentDay);
        sb.append(", iStockInfluencing=").append(iStockInfluencing);
        sb.append(", iType=").append(iType);
        sb.append(", iVoucher=").append(iVoucher);
        sb.append(", iYourOrderNumber='").append(iYourOrderNumber).append('\'');
        sb.append('}');
        return sb.toString();
    }

}
