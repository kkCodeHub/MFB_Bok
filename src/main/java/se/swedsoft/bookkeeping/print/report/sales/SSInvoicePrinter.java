package se.swedsoft.bookkeeping.print.report.sales;

import org.fribok.bookkeeping.app.Path;
import se.swedsoft.bookkeeping.calc.math.SSInvoiceMath;
import se.swedsoft.bookkeeping.data.SSCustomer;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.base.SSSaleRow;
import se.swedsoft.bookkeeping.data.common.SSInvoiceType;
import se.swedsoft.bookkeeping.data.common.SSTaxCode;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSSalesContext;
import se.swedsoft.bookkeeping.gui.util.model.SSDefaultTableModel;
import se.swedsoft.bookkeeping.print.SSPrinter;
import se.swedsoft.bookkeeping.print.util.SSPrintFileName;
import se.swedsoft.bookkeeping.print.util.SSQuantityPrintUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.File;
import java.awt.Image;

import se.swedsoft.bookkeeping.util.SSDateUtil;


/**
 *
 */
public class SSInvoicePrinter extends SSPrinter {
    private static final Logger LOG = LoggerFactory.getLogger(SSInvoicePrinter.class);
    private static final String INVOICE_TEXT_DIRECTORY = "invoiceText";
    private static final String LEGACY_INVOICE_TEXT_FILE = "HavbergText.txt";
    private static final String DEFAULT_ROWS_REPORT = "sales/invoice.rows.jrxml";

    protected SSInvoice iInvoice;

    protected Locale iLocale;

    /**
     *
     */
    protected SSInvoicePrinter() {}

    /**
     *
     * @param iInvoice
     * @param iLocale
     */
    public SSInvoicePrinter(SSInvoice iInvoice, Locale iLocale) {
        this.iInvoice = iInvoice;
        this.iLocale = iLocale;

        ResourceBundle iBundle = ResourceBundle.getBundle("reports.invoicereport", iLocale);

        setBundle(iBundle);
        setLocale(iLocale);

        setMargins(0, 0, 0, 0);

        setPageHeader("sales/sale.header.jrxml");
        setPageFooter("sales/sale.footer.jrxml");

        setDetail("sales/invoice.jrxml");
        setColumnHeader("sales/invoice.jrxml");

        addParameters();
    }

    /**
     * Gets the title file for this repport
     *
     */
    @Override
    public String getTitle() {
        addParameter("title.date", iBundle.getString("invoicereport.title.date"));
        addParameter("title.number", iBundle.getString("invoicereport.title.number"));

        if (iInvoice.getType() == SSInvoiceType.NORMAL) {
            addParameter("invoicereport.totalsum",
                    iBundle.getString("invoicereport.totalsum.normal"));

            return iBundle.getString("invoicereport.title.normal");
        } else if (iInvoice.getType() == SSInvoiceType.INTEREST) {
            addParameter("invoicereport.totalsum",
                    iBundle.getString("invoicereport.totalsum.normal"));

            return iBundle.getString("invoicereport.title.interest");
        } else {
            addParameter("invoicereport.totalsum",
                    iBundle.getString("invoicereport.totalsum.cash"));

            return iBundle.getString("invoicereport.title.cash");
        }
    }

    /**
     * Gets the suggested file name: document type, number, customer number and year.
     *
     * @return file name without extension
     */
    @Override
    public String getFileName() {
        String iKey;
        if (iInvoice.getType() == SSInvoiceType.NORMAL) {
            iKey = "invoicereport.filename.normal";
        } else if (iInvoice.getType() == SSInvoiceType.INTEREST) {
            iKey = "invoicereport.filename.interest";
        } else {
            iKey = "invoicereport.filename.cash";
        }

        return SSPrintFileName.build(iBundle.getString(iKey), iInvoice.getNumber(), iInvoice.getCustomerNr(),
                iInvoice.getLocalDate());
    }

    /**
     *
     */
    protected void addParameters() {
        SSNewCompany iCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

        SSCustomer iCustomer = iInvoice.getCustomer(SSSalesContext.getCustomers());

        SSSalePrinterUtils.addParametersForCompany(iCompany, this);

        // Sale parameters
        addParameter("number", iInvoice.getNumber());
        addParameter("date", SSDateUtil.toDate(iInvoice.getLocalDate()));
        addParameter("text", iInvoice.getText());
        addParameter("invoice.text", getInvoiceTextForReport());
        if (getClass().equals(SSInvoicePrinter.class)) {
            int iCustomerInvoiceTextbox = iCompany.getCustomerInvoiceTextbox();
            boolean iLiten = iCustomerInvoiceTextbox == 0;
            boolean iMellan = iCustomerInvoiceTextbox == 1;
            boolean iStor = iCustomerInvoiceTextbox == 2;
            addParameter("Liten", iLiten);
            addParameter("Mellan", iMellan);
            addParameter("Stor", iStor);
        }

        addParameter("invoice.hasdiscount", SSInvoiceMath.hasDiscount(iInvoice));

        addParameter("invoice.deliveryadress.name",
                iInvoice.getDeliveryAddress().getName());
        addParameter("invoice.deliveryadress.address1",
                iInvoice.getDeliveryAddress().getAddress1());
        addParameter("invoice.deliveryadress.address2",
                iInvoice.getDeliveryAddress().getAddress2());
        addParameter("invoice.deliveryadress.zipcode",
                iInvoice.getDeliveryAddress().getZipCode());
        addParameter("invoice.deliveryadress.city",
                iInvoice.getDeliveryAddress().getCity());
        addParameter("invoice.deliveryadress.country",
                iInvoice.getDeliveryAddress().getCountry());

        addParameter("invoice.invoiceadress.name", iInvoice.getInvoiceAddress().getName());
        addParameter("invoice.invoiceadress.address1",
                iInvoice.getInvoiceAddress().getAddress1());
        addParameter("invoice.invoiceadress.address2",
                iInvoice.getInvoiceAddress().getAddress2());
        addParameter("invoice.invoiceadress.zipcode",
                iInvoice.getInvoiceAddress().getZipCode());
        addParameter("invoice.invoiceadress.city", iInvoice.getInvoiceAddress().getCity());
        addParameter("invoice.invoiceadress.country",
                iInvoice.getInvoiceAddress().getCountry());

        addParameter("invoice.ourcontact", iInvoice.getOurContactPerson());
        addParameter("invoice.deliveryterm", iInvoice.getDeliveryTerm(), true);
        addParameter("invoice.deliveryway", iInvoice.getDeliveryWay(), true);
        addParameter("invoice.paymentterm", iInvoice.getPaymentTerm(), true);
        addParameter("invoice.delayinterest", iInvoice.getDelayInterest(), true);
        addParameter("invoice.currency", iInvoice.getCurrency(), true);

        addParameter("invoice.customernr", iInvoice.getCustomerNr());
        addParameter("invoice.yourcontact", iInvoice.getYourContactPerson());
        addParameter("invoice.yourordernumber", iInvoice.getYourOrderNumber());
        addParameter("invoice.paymentday", SSDateUtil.toDate(iInvoice.getLocalDueDate()));

        addParameter("invoice.taxrate1", iInvoice.getTaxRate1().toString());
        addParameter("invoice.taxrate2", iInvoice.getTaxRate2().toString());
        addParameter("invoice.taxrate3", iInvoice.getTaxRate3().toString());

        if (iCustomer != null) {
            addParameter("invoice.vatnumber", iCustomer.getVATNumber());
        }

        // Calculate the sum fields...
        BigDecimal                 iNetSum = SSInvoiceMath.getNetSum(iInvoice);
        Map<SSTaxCode, BigDecimal> iTaxSum = SSInvoiceMath.getTaxSum(iInvoice);
        BigDecimal                 iTotalSum = SSInvoiceMath.getTotalSum(iInvoice);
        BigDecimal                 iRounding = SSInvoiceMath.getRounding(iInvoice);

        // ... add them to the report
        addParameter("invoice.netsum", iNetSum);
        addParameter("invoice.taxsum1", iTaxSum.get(SSTaxCode.TAXRATE_1));
        addParameter("invoice.taxsum2", iTaxSum.get(SSTaxCode.TAXRATE_2));
        addParameter("invoice.taxsum3", iTaxSum.get(SSTaxCode.TAXRATE_3));
        addParameter("invoice.rounding", iRounding);
        addParameter("invoice.totalsum", iTotalSum);


        // QR-code
        DateTimeFormatter iFormat = DateTimeFormatter.ofPattern("yyyyMMdd");
        final StringBuilder uqrData = new StringBuilder();

        uqrData.append("{\"uqr\": 2, \"tp\": 1, ");
        uqrData.append("\"nme\": \"");
        uqrData.append(iCompany.getName());
        // fixme! - cc: iCompany.getAddress().getCountry() -> CountyCode
        uqrData.append("\", \"cc\": \"SE\"");
        uqrData.append(", \"cid\": \"");
        uqrData.append(iCompany.getCorporateID());
        uqrData.append("\", \"iref\": \"");
        uqrData.append(iInvoice.hasOCRNumber() ? iInvoice.getOCRNumber() : iInvoice.getNumber());
        uqrData.append("\", \"idt\": \"");
        uqrData.append(iInvoice.getLocalDate() != null ? iInvoice.getLocalDate().format(iFormat) : "");
        uqrData.append("\", \"ddt\": \"");
        uqrData.append(iInvoice.getLocalDueDate() != null ? iInvoice.getLocalDueDate().format(iFormat) : "");
        uqrData.append("\", \"due\": ");
        uqrData.append(iTotalSum);
        uqrData.append(", \"vat\": ");
        uqrData.append(iTotalSum.subtract(iNetSum).subtract(iRounding).setScale(2, RoundingMode.HALF_UP));
        uqrData.append(", \"vh\": ");
        uqrData.append(iTaxSum.get(SSTaxCode.TAXRATE_1).setScale(2, RoundingMode.HALF_UP));
        uqrData.append(", \"vm\": ");
        uqrData.append(iTaxSum.get(SSTaxCode.TAXRATE_2).setScale(2, RoundingMode.HALF_UP));
        uqrData.append(", \"vl\": ");
        uqrData.append(iTaxSum.get(SSTaxCode.TAXRATE_3).setScale(2, RoundingMode.HALF_UP));
        uqrData.append(", \"cur\": \"");
        uqrData.append(iInvoice.getCurrency());
        uqrData.append("\", \"pt\": \"");
        uqrData.append(SSSalePrinterUtils.getPrimaryPaymentMethod(iCompany));
        uqrData.append("\", \"acc\": \"");
        uqrData.append(SSSalePrinterUtils.getPrimaryPaymentAccount(iCompany));
        uqrData.append("\"");
        if (SSSalePrinterUtils.getPrimaryPaymentMethod(iCompany).equals("IBAN") || SSSalePrinterUtils.getPrimaryPaymentMethod(iCompany).equals("BBAN")) {
            if (iCompany.getBIC() != null && !iCompany.getBIC().isEmpty()) {
                uqrData.append("\", \"bc\": \"");
                uqrData.append(iCompany.getBIC());
                uqrData.append("\",");
            }
            uqrData.append("\"adr\": \"");
            uqrData.append(iCompany.getAddress().getZipCode());
            uqrData.append(" ");
            uqrData.append(iCompany.getAddress().getCity());
            uqrData.append("\"");
        }
        uqrData.append("}");

        addParameter("invoice.swishText", resolveSwishTextForInvoice(iCompany, iInvoice.isPrintSwish()));
        addParameter("invoice.swishImage", resolveSwishImageForInvoice(iCompany, iInvoice.isPrintSwish()));

    }

    private String getInvoiceTextForReport() {
        if (usesStandardInvoiceSubtextBehavior(getClass())) {
            return resolveStandardInvoiceSubtextText(iInvoice);
        }

        String iInvoiceText = iInvoice.getText();
        if (iInvoiceText == null || iInvoiceText.trim().isEmpty()) {
            return null;
        }

        File iInvoiceTextFile = new File(Path.get(Path.APP_DATA),
                INVOICE_TEXT_DIRECTORY + File.separator + LEGACY_INVOICE_TEXT_FILE);
        try {
            return Files.readString(iInvoiceTextFile.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            String iMessage = "Kunde inte läsa fakturatextfilen: " + iInvoiceTextFile.getAbsolutePath();
            LOG.error(iMessage, e);
            throw new IllegalStateException(iMessage, e);
        }
    }

    static String resolveRowsTemplateForSubtextSize(int iSubtextSize) {
        switch (iSubtextSize) {
        case 1:
            return "sales/invoice.rows01.jrxml";
        case 5:
            return "sales/invoice.rows05.jrxml";
        case 10:
            return "sales/invoice.rows10.jrxml";
        case 19:
            return "sales/invoice.rows19.jrxml";
        default:
            return DEFAULT_ROWS_REPORT;
        }
    }

    static boolean usesStandardInvoiceSubtextBehavior(Class<?> iPrinterClass) {
        return SSInvoicePrinter.class.equals(iPrinterClass);
    }

    static String resolveRowsTemplateForPrinter(Class<?> iPrinterClass, int iSubtextSize) {
        return usesStandardInvoiceSubtextBehavior(iPrinterClass)
                ? resolveRowsTemplateForSubtextSize(iSubtextSize)
                : DEFAULT_ROWS_REPORT;
    }

    static String resolveSwishTextForInvoice(SSNewCompany iCompany, boolean iPrintSwish) {
        return iPrintSwish ? iCompany.getSwishText() : null;
    }

    static Image resolveSwishImageForInvoice(SSNewCompany iCompany, boolean iPrintSwish) {
        return iPrintSwish ? iCompany.getSwishImage().orElse(null) : null;
    }

    static String resolveStandardInvoiceSubtextText(SSInvoice iInvoice) {
        if (iInvoice == null || !iInvoice.isPrintSubtext()) {
            return null;
        }

        String iFileName = iInvoice.getFileSubtext();
        if (iFileName == null || iFileName.trim().isEmpty()) {
            return null;
        }
        if (iFileName.contains("/") || iFileName.contains("\\")) {
            throw new IllegalArgumentException("Ogiltigt filnamn för fakturatext: " + iFileName);
        }

        File iInvoiceTextFile = new File(
                new File(Path.get(Path.APP_DATA), INVOICE_TEXT_DIRECTORY),
                iFileName);
        try {
            return Files.readString(iInvoiceTextFile.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            String iMessage = "Kunde inte läsa fakturatextfilen: " + iInvoiceTextFile.getAbsolutePath();
            LOG.error(iMessage, e);
            throw new IllegalStateException(iMessage, e);
        }
    }

    /**
     *
     */
    @Override
    protected SSDefaultTableModel getModel() {
        final SSPrinter iPrinter = new SSRowReport();

        iPrinter.setBundle(iBundle);
        iPrinter.setLocale(iLocale);
        iPrinter.generateReport();
        iPrinter.getDataSource().reset();

        addParameter("subreport.report", iPrinter.getReport());
        addParameter("subreport.parameters", iPrinter.getParameters());
        addParameter("subreport.datasource", iPrinter.getDataSource());

        SSDefaultTableModel<SSInvoice> iModel = new SSDefaultTableModel<>() {

            @Override
            public Class<?> getType() {
                return SSInvoice.class;
            }

            public Object getValueAt(int rowIndex, int columnIndex) {
                iPrinter.getDataSource().reset();

                return getObject(rowIndex);
            }
        };

        iModel.setObjects(iInvoice);

        return iModel;
    }

    /**
     *
     */
    private class SSRowReport extends SSPrinter {

        /**
         *
         */
        public SSRowReport() {
            setMargins(0, 0, 0, 0);

            String iRowsReport = resolveRowsTemplateForPrinter(SSInvoicePrinter.this.getClass(),
                    iInvoice.getSubtextSize());

            setColumnHeader(iRowsReport);
            setDetail(iRowsReport);

            setPageFooter(iRowsReport);
            setLastPageFooter(iRowsReport);

        }

        /**
         * Gets the data model for this report
         *
         * @return SSDefaultTableModel
         */
        @Override
        protected SSDefaultTableModel getModel() {
            SSDefaultTableModel<SSSaleRow> iModel = new SSDefaultTableModel<>() {

                @Override
                public Class<?> getType() {
                    return SSSaleRow.class;
                }

                public Object getValueAt(int rowIndex, int columnIndex) {
                    Object value = null;

                    SSSaleRow iRow = getObject(rowIndex);

                    switch (columnIndex) {
                    case 0:
                        value = iRow.getProductNr();
                        break;

                    case 1:
                        value = iRow.getDescription(iLocale);
                        break;

                    case 2:
                        value = SSQuantityPrintUtil.toDisplay(iRow.getQuantity());
                        break;

                    case 3:
                        value = iRow.getUnit() == null ? null : iRow.getUnit().getName();
                        break;

                    case 4:
                        value = iRow.getUnitprice();
                        break;

                    case 5:
                        value = iRow.getDiscount();
                        break;

                    case 6:
                        value = iRow.getSum().orElse(null);
                        break;
                    }

                    return value;
                }
            };

            iModel.addColumn("row.number");
            iModel.addColumn("row.description");
            iModel.addColumn("row.count");
            iModel.addColumn("row.unit");
            iModel.addColumn("row.unitprice");
            iModel.addColumn("row.discount");
            iModel.addColumn("row.sum");

            List<SSSaleRow> iRows = new LinkedList<>(iInvoice.getRows());

            if (iInvoice.getOrderNumbers() != null
                    && iInvoice.getOrderNumbers().length() != 0
                    && !iInvoice.getOrderNumbers().equals("Fakturan har inga ordrar")) {
                SSSaleRow iRow = new SSSaleRow();

                iRow.setProductNr(
                        iLocale.getLanguage().equals("en")
                                ? "Contains order:"
                                : "Avser order:");
                iRow.setDescription(iInvoice.getOrderNumbers());
                iRows.add(iRow);
            }
            iModel.setObjects(iRows);

            return iModel;
        }

        /**
         * Gets the title for this report
         *
         * @return The title
         */
        @Override
        public String getTitle() {
            return null;
        }

    }

    @Override
    protected String getPreviewKey() {
        String iInvoiceKey = iInvoice == null || iInvoice.getNumber() == null
                ? "no-number"
                : iInvoice.getNumber().toString();
        String iLocaleKey = iLocale == null ? "no-locale" : iLocale.toLanguageTag();

        return getClass().getName() + ":" + iInvoiceKey + ":" + iLocaleKey;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.print.report.sales.SSInvoicePrinter");
        sb.append("{iInvoice=").append(iInvoice);
        sb.append(", iLocale=").append(iLocale);
        sb.append('}');
        return sb.toString();
    }
}
