package se.swedsoft.bookkeeping.data;


import se.swedsoft.bookkeeping.calc.math.SSInvoiceMath;
import se.swedsoft.bookkeeping.data.common.SSCurrency;
import se.swedsoft.bookkeeping.data.common.SSDeliveryTerm;
import se.swedsoft.bookkeeping.data.common.SSDeliveryWay;
import se.swedsoft.bookkeeping.data.common.SSPaymentTerm;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSearchable;

import java.math.BigDecimal;


/**
 * User: Andreas Lago
 * Date: 2006-mar-22
 * Time: 15:07:47
 */
public class SSCustomer implements SSTableSearchable {

    // Constant for serialization versioning.
    static final long serialVersionUID = 1L;
    private static final Integer[] SUBTEXT_SIZE_OPTIONS = new Integer[] {1, 5, 10, 19};

    /** Maximum number of characters in the customer comment. */
    public static final int COMMENT_MAX_LENGTH = 140;

    /**
     * Counts the characters visible to the user, i.e. all characters except control characters.
     *
     * @param text the text, may be null
     * @return the number of non-control characters
     */
    public static int countVisibleChars(String text) {
        return text == null ? 0 : (int) text.codePoints().filter(cp -> !Character.isISOControl(cp)).count();
    }

    /**
     * Truncates a text so that it contains at most the given number of visible (non-control) characters.
     *
     * @param text the text, may be null
     * @param maxVisible maximum number of visible characters, values below zero are treated as zero
     * @return the truncated text, or null if text is null
     */
    public static String truncateVisible(String text, int maxVisible) {
        if (text == null) {
            return null;
        }
        int budget = Math.max(maxVisible, 0);
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            if (!Character.isISOControl(cp)) {
                if (budget == 0) {
                    break;
                }
                budget--;
            }
            sb.appendCodePoint(cp);
            i += Character.charCount(cp);
        }
        return sb.toString();
    }

    /**
     * Truncates a comment to {@link #COMMENT_MAX_LENGTH} visible characters. Control characters are not counted.
     *
     * @param comment the comment, may be null
     * @return the limited comment, or null if comment is null
     */
    public static String limitComment(String comment) {
        return truncateVisible(comment, COMMENT_MAX_LENGTH);
    }

    // Kund nr:
    private String      iCustomerNr;
    // Namn
    private String      iName;
    // E-post
    private String      iEMail;
    // Telefon
    private String      iPhone;
    // Telefon 2
    private String      iPhone2;
    // Fax
    private String      iTelefax;
    // Orginisationsnummer
    private String      iRegistrationNumber;
    // Vår kontaktperson:
    private String      iOurContactPerson;
    // Er kontaktperson:
    private String      iYourContactPerson;

    // VAT nr:
    private String      iVATNumber;
    // Hemsida:
    private String      iHomepage;
    // Bankgiro nummer:
    private String      iBankAccountNumber;
    // Plusgiro nummer:
    private String      iPlusAccountNumber;
    // Kontonummer:
    private String      iAccountNumber;
    // Clearingnummer:
    private String      iClearingNumber;

    // EU-försäljning varor
    private boolean        iEuSaleCommodity;
    // EU-försäljning trepart varor
    private boolean        iEuSaleYhirdPartCommodity;
    // Momsfri försäljning
    private boolean        iVatFreeSale;
    // Göm enhetspris på följesedel
    private boolean        iHideUnitprice;
    // Skriv ut Swish-referens
    private boolean        iPrintSwish;
    // Skriv ut undertext
    private boolean        iPrintSubtext;
    // Filnamn / referens för undertext
    private String         iFileSubtext;
    // Storlek på undertext
    private int            iSubtextSize;

    // Fakureringsvaluta
    private SSCurrency     iInvoiceCurrency;
    // Betalningsvilkor
    private SSPaymentTerm  iPaymentTerm;
    // Leveransvilkor
    private SSDeliveryTerm iDeliveryTerm;
    // Leveranssätt
    private SSDeliveryWay  iDeliveryWay;

    // Kreditgräns
    private BigDecimal iCreditLimit;
    // Rabatt
    private BigDecimal iDiscount;

    // Fakturaadress
    private SSAddress  iInvoiceAddress;
    // Leveransadress
    private SSAddress  iDeliveryAddress;

    private String iComment;

    // ////////////////////////////////////////////////////

    /**
     * Default constructor
     */
    public SSCustomer() {
        iInvoiceAddress = new SSAddress();
        iDeliveryAddress = new SSAddress();

        SSNewCompany iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

        if (iCompany != null) {
            iOurContactPerson = iCompany.getContactPerson();
            iInvoiceCurrency = iCompany.getCurrency();
            iPaymentTerm = iCompany.getPaymentTerm();
            iDeliveryTerm = iCompany.getDeliveryTerm();
            iDeliveryWay = iCompany.getDeliveryWay();
        }
    }

    /**
     * Copy constructor
     *
     * @param iCustomer
     */
    public SSCustomer(SSCustomer iCustomer) {
        iCustomerNr = iCustomer.iCustomerNr;
        iName = iCustomer.iName;
        iEMail = iCustomer.iEMail;
        iPhone = iCustomer.iPhone;
        iPhone2 = iCustomer.iPhone2;
        iTelefax = iCustomer.iTelefax;
        iRegistrationNumber = iCustomer.iRegistrationNumber;
        iOurContactPerson = iCustomer.iOurContactPerson;
        iYourContactPerson = iCustomer.iYourContactPerson;
        iVATNumber = iCustomer.iVATNumber;
        iHomepage = iCustomer.iHomepage;
        iBankAccountNumber = iCustomer.iBankAccountNumber;
        iPlusAccountNumber = iCustomer.iPlusAccountNumber;
        iAccountNumber = iCustomer.iAccountNumber;
        iClearingNumber = iCustomer.iClearingNumber;
        iEuSaleCommodity = iCustomer.iEuSaleCommodity;
        iEuSaleYhirdPartCommodity = iCustomer.iEuSaleYhirdPartCommodity;
        iVatFreeSale = iCustomer.iVatFreeSale;
        iHideUnitprice = iCustomer.iHideUnitprice;
        iPrintSwish = iCustomer.iPrintSwish;
        iPrintSubtext = iCustomer.iPrintSubtext;
        iFileSubtext = iCustomer.iFileSubtext;
        iSubtextSize = iCustomer.iSubtextSize;
        iInvoiceCurrency = iCustomer.iInvoiceCurrency;
        iPaymentTerm = iCustomer.iPaymentTerm;
        iDeliveryTerm = iCustomer.iDeliveryTerm;
        iDeliveryWay = iCustomer.iDeliveryWay;
        iCreditLimit = iCustomer.iCreditLimit;
        iDiscount = iCustomer.iDiscount;
        iComment = iCustomer.iComment;
        iInvoiceAddress = new SSAddress(iCustomer.iInvoiceAddress);
        iDeliveryAddress = new SSAddress(iCustomer.iDeliveryAddress);
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getNumber() {
        return iCustomerNr;
    }

    /**
     *
     * @param iNumber
     */
    public void setNumber(String iNumber) {
        iCustomerNr = iNumber;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getName() {
        return iName;
    }

    /**
     *
     * @param iName
     */
    public void setName(String iName) {
        this.iName = iName;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getEMail() {
        return iEMail;
    }

    /**
     *
     * @param iEMail
     */
    public void setEMail(String iEMail) {
        this.iEMail = iEMail;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getPhone1() {
        return iPhone;
    }

    /**
     *
     * @param iPhone
     */
    public void setPhone1(String iPhone) {
        this.iPhone = iPhone;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getPhone2() {
        return iPhone2;
    }

    /**
     *
     * @param iPhone2
     */
    public void setPhone2(String iPhone2) {
        this.iPhone2 = iPhone2;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getTelefax() {
        return iTelefax;
    }

    /**
     *
     * @param iTelefax
     */
    public void setTelefax(String iTelefax) {
        this.iTelefax = iTelefax;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getRegistrationNumber() {
        return iRegistrationNumber;
    }

    /**
     *
     * @param iRegistrationNumber
     */
    public void setRegistrationNumber(String iRegistrationNumber) {
        this.iRegistrationNumber = iRegistrationNumber;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getOurContactPerson() {
        return iOurContactPerson;
    }

    /**
     *
     * @param iOurContactPerson
     */
    public void setOurContactPerson(String iOurContactPerson) {
        this.iOurContactPerson = iOurContactPerson;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getYourContactPerson() {
        return iYourContactPerson;
    }

    /**
     *
     * @param iYourContactPerson
     */
    public void setYourContactPerson(String iYourContactPerson) {
        this.iYourContactPerson = iYourContactPerson;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getVATNumber() {
        return iVATNumber;
    }

    /**
     *
     * @param iVATNumber
     */
    public void setVATNumber(String iVATNumber) {
        this.iVATNumber = iVATNumber;
    }

    // ////////////////////////////////////////////////////

    /**
     * @return the homepage
     */
    public String getHomepage() {
        return iHomepage;
    }

    /**
     * @param iHomepage the homepage
     */
    public void setHomepage(String iHomepage) {
        this.iHomepage = iHomepage;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getBankgiro() {
        return iBankAccountNumber;
    }

    /**
     *
     * @param iBankAccountNumber
     */
    public void setBankgiro(String iBankAccountNumber) {
        this.iBankAccountNumber = iBankAccountNumber;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public String getPlusgiro() {
        return iPlusAccountNumber;
    }

    /**
     *
     * @param iPlusAccountNumber
     */
    public void setPlusgiro(String iPlusAccountNumber) {
        this.iPlusAccountNumber = iPlusAccountNumber;
    }

    // ////////////////////////////////////////////////////

    public String getAccountNumber() {
        return iAccountNumber;
    }

    public void setAccountNumber(String iAccountNumber) {
        this.iAccountNumber = iAccountNumber;
    }

    public String getClearingNumber() {
        return iClearingNumber;
    }

    public void setClearingNumber(String iClearingNumber) {
        this.iClearingNumber = iClearingNumber;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public boolean getEuSaleCommodity() {
        return iEuSaleCommodity;
    }

    /**
     *
     * @param iEuSaleCommodity
     */
    public void setEuSaleCommodity(boolean iEuSaleCommodity) {
        this.iEuSaleCommodity = iEuSaleCommodity;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public boolean getEuSaleYhirdPartCommodity() {
        return iEuSaleYhirdPartCommodity;
    }

    /**
     *
     * @param iEuSaleYhirdPartCommodity
     */
    public void setEuSaleYhirdPartCommodity(boolean iEuSaleYhirdPartCommodity) {
        this.iEuSaleYhirdPartCommodity = iEuSaleYhirdPartCommodity;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public boolean getHideUnitprice() {
        return iHideUnitprice;
    }

    /**
     *
     * @param iHideUnitprice
     */
    public void setHideUnitprice(boolean iHideUnitprice) {
        this.iHideUnitprice = iHideUnitprice;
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

    public static Integer[] getSubtextSizeOptions() {
        return SUBTEXT_SIZE_OPTIONS.clone();
    }

    public Integer[] getAvailableSubtextSizeOptions() {
        return getSubtextSizeOptions();
    }

    public static boolean isSubtextSizeOption(int iSubtextSize) {
        for (Integer option : SUBTEXT_SIZE_OPTIONS) {
            if (option == iSubtextSize) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     */
    public boolean getTaxFree() {
        return iVatFreeSale;
    }

    /**
     *
     * @param iTaxFree
     */
    public void setTaxFree(boolean iTaxFree) {
        iVatFreeSale = iTaxFree;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public SSCurrency getInvoiceCurrency() {
        return se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getCurrency(iInvoiceCurrency).orElse(null);
    }

    /**
     *
     * @param iInvoiceCurrency
     */
    public void setInvoiceCurrency(SSCurrency iInvoiceCurrency) {
        this.iInvoiceCurrency = iInvoiceCurrency;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public SSPaymentTerm getPaymentTerm() {
        return iPaymentTerm;
    }

    /**
     *
     * @param iPaymentTerm
     */
    public void setPaymentTerm(SSPaymentTerm iPaymentTerm) {
        this.iPaymentTerm = iPaymentTerm;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public SSDeliveryTerm getDeliveryTerm() {
        return iDeliveryTerm;
    }

    /**
     *
     * @param iDeliveryTerm
     */
    public void setDeliveryTerm(SSDeliveryTerm iDeliveryTerm) {
        this.iDeliveryTerm = iDeliveryTerm;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public SSDeliveryWay getDeliveryWay() {
        return iDeliveryWay;
    }

    /**
     *
     * @param iDeliveryWay
     */
    public void setDeliveryWay(SSDeliveryWay iDeliveryWay) {
        this.iDeliveryWay = iDeliveryWay;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public BigDecimal getCreditLimit() {
        return iCreditLimit;
    }

    /**
     *
     * @param iCreditLimit
     */
    public void setCreditLimit(BigDecimal iCreditLimit) {
        this.iCreditLimit = iCreditLimit;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public BigDecimal getDiscount() {
        return iDiscount;
    }

    /**
     *
     * @param iDiscount
     */
    public void setDiscount(BigDecimal iDiscount) {
        this.iDiscount = iDiscount;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public SSAddress getInvoiceAddress() {
        return iInvoiceAddress;
    }

    /**
     *
     * @param iInvoiceAddress
     */
    public void setInvoiceAddress(SSAddress iInvoiceAddress) {
        this.iInvoiceAddress = iInvoiceAddress;
    }

    // ////////////////////////////////////////////////////

    /**
     *
     */
    public SSAddress getDeliveryAddress() {
        return iDeliveryAddress;
    }

    public String getComment() {
        return iComment;
    }

    public void setComment(String iComment) {
        this.iComment = iComment;
    }

    /**
     *
     * @param iDeliveryAddress
     */
    public void setDeliveryAddress(SSAddress iDeliveryAddress) {
        this.iDeliveryAddress = iDeliveryAddress;
    }

    // ////////////////////////////////////////////////////

    public boolean equals(Object obj) {
        if (iCustomerNr == null) {
            return false;
        }
        if (obj instanceof SSCustomer) {
            SSCustomer iCustomer = (SSCustomer) obj;

            return iCustomerNr.equals(iCustomer.iCustomerNr);
        }
        return false;
    }

    /**
     * Returns the render string to be shown in the tables
     *
     * @return The searchable string
     */
    public String toRenderString() {
        return iCustomerNr;
    }

    public int hashCode() {
        return iCustomerNr == null ? super.hashCode() : iCustomerNr.hashCode();
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append(iCustomerNr);
        sb.append(", ");
        sb.append(iName);

        return sb.toString();
    }

    public BigDecimal getCustomerRevenueForMonth(SSMonth iMonth) {
        Double iInvoiceSum = 0.0;

        for (SSInvoice iInvoice : se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices()) {
            if (iMonth.isDateInMonth(iInvoice.getLocalDate())) {
                if (iInvoice.getCustomerNr() != null) {
                    if (iInvoice.getCustomerNr().equals(iCustomerNr)) {
                        iInvoiceSum += SSInvoiceMath.getNetSum(iInvoice).doubleValue()
                                * iInvoice.getCurrencyRate().doubleValue();
                    }
                }

            }
        }

        Double iCreditInvoiceSum = 0.0;

        for (SSCreditInvoice iCreditInvoice : se.swedsoft.bookkeeping.data.system.SSSalesContext.getCreditInvoices()) {
            if (iMonth.isDateInMonth(iCreditInvoice.getLocalDate())) {
                if (iCreditInvoice.getCustomerNr() != null) {
                    if (iCreditInvoice.getCustomerNr().equals(iCustomerNr)) {
                        iCreditInvoiceSum += SSInvoiceMath.getNetSum(iCreditInvoice).doubleValue()
                                * iCreditInvoice.getCurrencyRate().doubleValue();
                    }
                }
            }
        }
        return new BigDecimal(iInvoiceSum - iCreditInvoiceSum);
    }

}
