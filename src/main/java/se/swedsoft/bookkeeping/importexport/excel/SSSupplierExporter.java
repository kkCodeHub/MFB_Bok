package se.swedsoft.bookkeeping.importexport.excel;


import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import se.swedsoft.bookkeeping.data.SSAddress;
import se.swedsoft.bookkeeping.data.SSSupplier;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.importexport.excel.util.SSWritableExcelRow;
import se.swedsoft.bookkeeping.importexport.excel.util.SSWritableExcelSheet;
import se.swedsoft.bookkeeping.importexport.util.SSExportException;
import se.swedsoft.bookkeeping.importexport.util.SSImportException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


/**
 * User: Andreas Lago
 * Date: 2006-aug-01
 * Time: 11:32:25
 */
public class SSSupplierExporter {

    private static final Logger LOG = LoggerFactory.getLogger(SSSupplierExporter.class);

    // Column names
    public static final String LEVERANTORSNUMMER = "Leverantörs-id";
    public static final String NAMN = "Namn";
    public static final String TELEFON1 = "Telefon1";
    public static final String TELEFON2 = "Telefon2";
    public static final String FAX = "Fax";
    public static final String EPOST = "Epost";
    public static final String HEMSIDA = "Hemsida";
    public static final String KONTAKTPERSON = "Kontaktperson";
    public static final String ORGANISATIONSNUMMER = "Organisationsnummer";
    public static final String VAT_NUMMER = "VAT-nummer";
    public static final String VART_KUNDNUMMER = "Vårt kundnummer";
    public static final String UTBETALNINGSNUMMER = "Utbetalningsnummer";
    public static final String BANKGIRO = "Bankgiro";
    public static final String PLUSGIRO = "Plusgiro";
    public static final String VALUTA = "Valuta";
    public static final String BETALNINGSVILLKOR = "Betalningsvillkor";
    public static final String LEVERANSVILLKOR = "Leveransvillkor";
    public static final String LEVERANSSATT = "Leveranssätt";
    public static final String KOMMENTAR = "Kommentar";
    public static final String ADRESS_NAMN = "Adress.Namn";
    public static final String ADRESS_ADRESS1 = "Adress.Adress1";
    public static final String ADRESS_ADRESS2 = "Adress.Adress2";
    public static final String ADRESS_POSTNUMMER = "Adress.Postnummer";
    public static final String ADRESS_POSTORT = "Adress.Postort";
    public static final String ADRESS_LAND = "Adress.Land";

    private final File iFile;
    private final List<SSSupplier> iSuppliers;

    /**
     * Creates an exporter that uses all suppliers from the database.
     *
     * @param iFile destination Excel file
     */
    public SSSupplierExporter(File iFile) {
        this.iFile = iFile;
        iSuppliers = se.swedsoft.bookkeeping.data.system.SSPurchaseContext.getSuppliers();
    }

    /**
     * Creates an exporter with an explicit supplier list.
     *
     * @param iFile destination Excel file
     * @param iSuppliers suppliers to export
     */
    public SSSupplierExporter(File iFile, List<SSSupplier> iSuppliers) {
        this.iFile = iFile;
        this.iSuppliers = iSuppliers;
    }

    /**
     * Exports suppliers to Excel format.
     *
     * @throws IOException if writing to disk fails
     * @throws SSExportException if workbook export fails
     */
    public void export()  throws IOException, SSExportException {
        try {
            Workbook iWorkbook = new XSSFWorkbook();

            Sheet iSheet = iWorkbook.createSheet("Leverantörer");

            writeSuppliers(new SSWritableExcelSheet(iSheet));

            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(iFile)) {
                iWorkbook.write(fos);
            }
            iWorkbook.close();

        } catch (IOException | RuntimeException e) {
            throw new SSExportException(e.getLocalizedMessage());
        }

    }

    /**
     * Writes all suppliers to the worksheet.
     *
     * @param pSheet writable destination sheet
     */
    private void writeSuppliers(SSWritableExcelSheet pSheet) {

        List<SSWritableExcelRow> iRows = pSheet.getRows(iSuppliers.size() + 1);

        // Write the column names
        SSWritableExcelRow iColumns = iRows.getFirst();

        Workbook iWorkbook = pSheet.getSheet().getWorkbook();
        CellStyle iCellFormat = iWorkbook.createCellStyle();
        iCellFormat.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        iCellFormat.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);

        iColumns.setString(0, LEVERANTORSNUMMER, iCellFormat);
        iColumns.setString(1, NAMN, iCellFormat);
        iColumns.setString(2, TELEFON1, iCellFormat);
        iColumns.setString(3, TELEFON2, iCellFormat);
        iColumns.setString(4, FAX, iCellFormat);
        iColumns.setString(5, EPOST, iCellFormat);
        iColumns.setString(6, HEMSIDA, iCellFormat);
        iColumns.setString(7, KONTAKTPERSON, iCellFormat);
        iColumns.setString(8, ORGANISATIONSNUMMER, iCellFormat);
        iColumns.setString(9, VAT_NUMMER, iCellFormat);
        iColumns.setString(10, VART_KUNDNUMMER, iCellFormat);
        iColumns.setString(11, UTBETALNINGSNUMMER, iCellFormat);
        iColumns.setString(12, BANKGIRO, iCellFormat);
        iColumns.setString(13, PLUSGIRO, iCellFormat);
        iColumns.setString(14, VALUTA, iCellFormat);
        iColumns.setString(15, BETALNINGSVILLKOR, iCellFormat);
        iColumns.setString(16, LEVERANSVILLKOR, iCellFormat);
        iColumns.setString(17, LEVERANSSATT, iCellFormat);
        iColumns.setString(18, KOMMENTAR, iCellFormat);
        iColumns.setString(19, ADRESS_NAMN, iCellFormat);
        iColumns.setString(20, ADRESS_ADRESS1, iCellFormat);
        iColumns.setString(21, ADRESS_ADRESS2, iCellFormat);
        iColumns.setString(22, ADRESS_POSTNUMMER, iCellFormat);
        iColumns.setString(23, ADRESS_POSTORT, iCellFormat);
        iColumns.setString(24, ADRESS_LAND, iCellFormat);

        int iRowIndex = 1;

        for (SSSupplier iSupplier : iSuppliers) {
            SSWritableExcelRow iRow = iRows.get(iRowIndex);

            iRow.setString(0, iSupplier.getNumber());
            iRow.setString(1, iSupplier.getName());
            iRow.setString(2, iSupplier.getPhone1());
            iRow.setString(3, iSupplier.getPhone2());
            iRow.setString(4, iSupplier.getTelefax());
            iRow.setString(5, iSupplier.getEMail());
            iRow.setString(6, iSupplier.getHomepage());
            iRow.setString(7, iSupplier.getYourContact());
            iRow.setString(8, iSupplier.getRegistrationNumber());
            iRow.setString(9, iSupplier.getVATNumber());
            iRow.setString(10, iSupplier.getOurCustomerNr());
            iRow.setString(11, iSupplier.getOutpaymentNumber() == null ? null : iSupplier.getOutpaymentNumber().toString());
            iRow.setString(12, iSupplier.getBankgiro());
            iRow.setString(13, iSupplier.getPlusgiro());
            iRow.setString(14, iSupplier.getCurrency() == null ? null : iSupplier.getCurrency().getName());
            iRow.setString(15, iSupplier.getPaymentTerm() == null ? null : iSupplier.getPaymentTerm().getName());
            iRow.setString(16, iSupplier.getDeliveryTerm() == null ? null : iSupplier.getDeliveryTerm().getName());
            iRow.setString(17, iSupplier.getDeliveryWay() == null ? null : iSupplier.getDeliveryWay().getName());
            iRow.setString(18, iSupplier.getComment());
            iRow.setString(19, iSupplier.getAddress().getName());
            iRow.setString(20, iSupplier.getAddress().getAddress1());
            iRow.setString(21, iSupplier.getAddress().getAddress2());
            iRow.setString(22, iSupplier.getAddress().getZipCode());
            iRow.setString(23, iSupplier.getAddress().getCity());
            iRow.setString(24, iSupplier.getAddress().getCountry());

            iRowIndex++;
        }

    }

    /**
     * Exports suppliers to XML format.
     */
    public void doXMLExport() {
        Document iXmlDoc;

        try {
            iXmlDoc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("Could not create XML document", e);
        }
        Element iRoot = iXmlDoc.createElement("Suppliers");

        for (SSSupplier iSupplier : iSuppliers) {
            Element iElement = iXmlDoc.createElementNS(null, "Supplier");
            SSAddress iAddress = iSupplier.getAddress();
            Map<String, String> iFields = new LinkedHashMap<>();

            iFields.put("SupplierNo", iSupplier.getNumber());
            iFields.put("SupplierName", iSupplier.getName());
            iFields.put("OurContactPerson", iSupplier.getOurContact());
            iFields.put("YourContactPerson", iSupplier.getYourContact());
            iFields.put("CurrencyCode",
                    iSupplier.getCurrency() == null ? null : iSupplier.getCurrency().getName());
            iFields.put("PaymentTerms",
                    iSupplier.getPaymentTerm() == null ? null : iSupplier.getPaymentTerm().getName());
            iFields.put("DeliveryTerms",
                    iSupplier.getDeliveryTerm() == null ? null : iSupplier.getDeliveryTerm().getName());
            iFields.put("DeliveryMethod",
                    iSupplier.getDeliveryWay() == null ? null : iSupplier.getDeliveryWay().getName());
            iFields.put("Email", iSupplier.getEMail());
            iFields.put("CompanyNo", iSupplier.getRegistrationNumber());
            iFields.put("VATRegNo", iSupplier.getVATNumber());
            iFields.put("Telefax", iSupplier.getTelefax());
            iFields.put("Telephone", iSupplier.getPhone1());
            iFields.put("Telephone2", iSupplier.getPhone2());
            iFields.put("BgNo", iSupplier.getBankgiro());
            iFields.put("PgNo", iSupplier.getPlusgiro());
            iFields.put("Homepage", iSupplier.getHomepage());
            iFields.put("OurCustomerNo", iSupplier.getOurCustomerNr());
            iFields.put("OutpaymentNumber",
                    iSupplier.getOutpaymentNumber() == null ? null : iSupplier.getOutpaymentNumber().toString());
            iFields.put("AddressName", iAddress == null ? null : iAddress.getName());
            iFields.put("AddressAddress1", iAddress == null ? null : iAddress.getAddress1());
            iFields.put("AddressAddress2", iAddress == null ? null : iAddress.getAddress2());
            iFields.put("AddressPostCode", iAddress == null ? null : iAddress.getZipCode());
            iFields.put("AddressPostOffice", iAddress == null ? null : iAddress.getCity());
            iFields.put("AddressCountry", iAddress == null ? null : iAddress.getCountry());
            iFields.put("Comment", iSupplier.getComment());

            for (Map.Entry<String, String> iField : iFields.entrySet()) {
                Element iSubElement = iXmlDoc.createElementNS(null, iField.getKey());

                iSubElement.appendChild(iXmlDoc.createTextNode(
                        iField.getValue() == null ? "" : iField.getValue()));
                iElement.appendChild(iSubElement);
            }
            iRoot.appendChild(iElement);
        }
        iXmlDoc.appendChild(iRoot);
        try (FileOutputStream fos = new FileOutputStream(iFile.getAbsolutePath())) {
            Transformer transformer = TransformerFactory.newInstance().newTransformer();

            transformer.setOutputProperty(OutputKeys.METHOD, "xml");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "1");
            transformer.transform(new DOMSource(iXmlDoc), new StreamResult(fos));
        } catch (IOException | TransformerException e) {
            LOG.error("Unexpected error", e);
        }
    }

    @Override
    public String toString() {
        return "se.swedsoft.bookkeeping.importexport.excel.SSSupplierExporter"
                + "{iFile=" + iFile
                + ", iSuppliers=" + iSuppliers
                + '}';
    }
}
