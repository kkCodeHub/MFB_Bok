package se.swedsoft.bookkeeping.importexport.excel;


import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.fribok.bookkeeping.app.Path;
import se.swedsoft.bookkeeping.data.SSAddress;
import se.swedsoft.bookkeeping.data.SSCustomer;
import se.swedsoft.bookkeeping.data.common.SSCurrency;
import se.swedsoft.bookkeeping.data.common.SSDeliveryTerm;
import se.swedsoft.bookkeeping.data.common.SSDeliveryWay;
import se.swedsoft.bookkeeping.data.common.SSPaymentTerm;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInformationDialog;
import se.swedsoft.bookkeeping.importexport.dialog.SSImportReportDialog;
import se.swedsoft.bookkeeping.importexport.excel.util.SSExcelCell;
import se.swedsoft.bookkeeping.importexport.excel.util.SSExcelRow;
import se.swedsoft.bookkeeping.importexport.excel.util.SSExcelSheet;
import se.swedsoft.bookkeeping.importexport.excel.util.SSExcelWorkbookReader;
import se.swedsoft.bookkeeping.importexport.util.SSImportException;

import javax.swing.*;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.*;
import java.math.BigDecimal;
import java.util.*;


/**
 * Date: 2006-feb-13
 * Time: 16:43:09
 */
public class SSCustomerImporter {

    private final File iFile;

    private final Map<String, Integer> iColumns;

    /**
     * Creates a customer importer.
     *
     * @param iFile source Excel file
     */
    public SSCustomerImporter(File iFile) {
        this.iFile = iFile;
        iColumns = new HashMap<>();
    }

    /**
     * Imports customers from the configured file.
     *
     * @throws SSImportException if import content is invalid or the file cannot be read
     */
    public void Import()  throws SSImportException {
        List<SSCustomer> iCustomers;

        try {
            Workbook iWorkbook = SSExcelWorkbookReader.openWorkbook(iFile);

            // Empty workbook, ie nothing to import
            if (iWorkbook.getNumberOfSheets() == 0) {
                throw new SSImportException(SSBundle.getBundle(),
                        "customerframe.import.nosheets");
            }

            Sheet iSheet = iWorkbook.getSheetAt(0);

            iCustomers = importCustomers(new SSExcelSheet(iSheet));

            iWorkbook.close();

        } catch (IOException e) {
            throw new SSImportException(e.getLocalizedMessage());
        }
        boolean iResult = showImportReport(iCustomers);

        if (iResult) {
            for (SSCustomer iCustomer : iCustomers) {
                if (se.swedsoft.bookkeeping.data.system.SSSalesContext.getCustomers().contains(iCustomer)) {
                    se.swedsoft.bookkeeping.data.system.SSSalesContext.updateCustomer(iCustomer);
                } else {
                    se.swedsoft.bookkeeping.data.system.SSSalesContext.addCustomer(iCustomer);
                }

            }
        }
    }

    /**
     * Reads and validates column names from the header row.
     *
     * @param iColumns header row
     */
    private void getColumnIndexes(SSExcelRow iColumns) {

        this.iColumns.clear();
        int iIndex = 0;

        for (SSExcelCell iColumn : iColumns.getCells()) {
            String iName = iColumn.getString();

            if (iName != null && !iName.isEmpty()) {

                if (iName.equalsIgnoreCase(SSCustomerExporter.KUNDNUMMER)) {
                    this.iColumns.put(SSCustomerExporter.KUNDNUMMER, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.NAMN)) {
                    this.iColumns.put(SSCustomerExporter.NAMN, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.TELEFON1)) {
                    this.iColumns.put(SSCustomerExporter.TELEFON1, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.TELEFON2)) {
                    this.iColumns.put(SSCustomerExporter.TELEFON2, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.FAX)) {
                    this.iColumns.put(SSCustomerExporter.FAX, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.EPOST)) {
                    this.iColumns.put(SSCustomerExporter.EPOST, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.HEMSIDA)) {
                    this.iColumns.put(SSCustomerExporter.HEMSIDA, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.KONTAKTPERSON)) {
                    this.iColumns.put(SSCustomerExporter.KONTAKTPERSON, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.ORGANISATIONSNUMMER)) {
                    this.iColumns.put(SSCustomerExporter.ORGANISATIONSNUMMER, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.BANKGIRO)) {
                    this.iColumns.put(SSCustomerExporter.BANKGIRO, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.PLUSGIRO)) {
                    this.iColumns.put(SSCustomerExporter.PLUSGIRO, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.VAT_NUMMER)) {
                    this.iColumns.put(SSCustomerExporter.VAT_NUMMER, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.VALUTA)) {
                    this.iColumns.put(SSCustomerExporter.VALUTA, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.BETALNINGSVILLKOR)) {
                    this.iColumns.put(SSCustomerExporter.BETALNINGSVILLKOR, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.LEVERANSVILLKOR)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSVILLKOR, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.LEVERANSSATT)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSSATT, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.KREDITGRANS)) {
                    this.iColumns.put(SSCustomerExporter.KREDITGRANS, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.RABATT)) {
                    this.iColumns.put(SSCustomerExporter.RABATT, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.KOMMENTAR)) {
                    this.iColumns.put(SSCustomerExporter.KOMMENTAR, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.FAKTURAADRESS_NAMN)) {
                    this.iColumns.put(SSCustomerExporter.FAKTURAADRESS_NAMN, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.FAKTURAADRESS_ADRESS1)) {
                    this.iColumns.put(SSCustomerExporter.FAKTURAADRESS_ADRESS1, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.FAKTURAADRESS_ADRESS2)) {
                    this.iColumns.put(SSCustomerExporter.FAKTURAADRESS_ADRESS2, iIndex);
                } else if (iName.equalsIgnoreCase(
                        SSCustomerExporter.FAKTURAADRESS_POSTNUMMER)) {
                    this.iColumns.put(SSCustomerExporter.FAKTURAADRESS_POSTNUMMER, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.FAKTURAADRESS_POSTORT)) {
                    this.iColumns.put(SSCustomerExporter.FAKTURAADRESS_POSTORT, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.FAKTURAADRESS_LAND)) {
                    this.iColumns.put(SSCustomerExporter.FAKTURAADRESS_LAND, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.LEVERANSADRESS_NAMN)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSADRESS_NAMN, iIndex);
                } else if (iName.equalsIgnoreCase(
                        SSCustomerExporter.LEVERANSADRESS_ADRESS1)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSADRESS_ADRESS1, iIndex);
                } else if (iName.equalsIgnoreCase(
                        SSCustomerExporter.LEVERANSADRESS_ADRESS2)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSADRESS_ADRESS2, iIndex);
                } else if (iName.equalsIgnoreCase(
                        SSCustomerExporter.LEVERANSADRESS_POSTNUMMER)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSADRESS_POSTNUMMER, iIndex);
                } else if (iName.equalsIgnoreCase(
                        SSCustomerExporter.LEVERANSADRESS_POSTORT)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSADRESS_POSTORT, iIndex);
                } else if (iName.equalsIgnoreCase(SSCustomerExporter.LEVERANSADRESS_LAND)) {
                    this.iColumns.put(SSCustomerExporter.LEVERANSADRESS_LAND, iIndex);
                } else {
                    throw new SSImportException("Ogiltigt kolumnnamn i importfilen: %s",
                            iName);
                }

            }
            iIndex++;
        }
    }

    /**
     * Creates the customer for a row; an existing customer with the same number is copied so that
     * columns missing in the file keep their current values.
     */
    private SSCustomer createCustomerForRow(List<SSExcelCell> pCells) {
        Integer iNumberColumn = iColumns.get(SSCustomerExporter.KUNDNUMMER);

        if (iNumberColumn != null && iNumberColumn < pCells.size()) {
            String iNumber = pCells.get(iNumberColumn).getString();

            if (iNumber != null && !iNumber.isBlank()) {
                for (SSCustomer iExisting : se.swedsoft.bookkeeping.data.system.SSSalesContext.getCustomers()) {
                    if (iNumber.trim().equals(iExisting.getNumber())) {
                        return new SSCustomer(iExisting);
                    }
                }
            }
        }
        return new SSCustomer();
    }

    /**
     * Imports customers from the provided worksheet.
     *
     * @param pSheet source sheet
     * @return imported customers
     */
    private List<SSCustomer> importCustomers(SSExcelSheet pSheet) {

        List<SSExcelRow> iRows = pSheet.getRows();

        if (iRows.size() < 2) {
            throw new SSImportException(SSBundle.getBundle(),
                    "customerframe.import.norows");
        }

        getColumnIndexes(iRows.getFirst());

        List<SSCustomer> iCustomers = new LinkedList<>();

        for (int row = 1; row < iRows.size(); row++) {
            SSExcelRow iRow = iRows.get(row);

            // Skip empty rows
            if (iRow.empty()) {
                continue;
            }

            List<SSExcelCell> iCells = iRow.getCells();

            SSCustomer iCustomer = createCustomerForRow(iCells);

            // Get the cell
            for (int col = 0; col < iCells.size(); col++) {
                SSExcelCell iCell = iCells.get(col);

                String iValue = iCell.getString();

                if (iColumns.containsKey(SSCustomerExporter.KUNDNUMMER)
                        && iColumns.get(SSCustomerExporter.KUNDNUMMER) == col) {
                    iCustomer.setNumber(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.NAMN)
                        && iColumns.get(SSCustomerExporter.NAMN) == col) {
                    iCustomer.setName(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.TELEFON1)
                        && iColumns.get(SSCustomerExporter.TELEFON1) == col) {
                    iCustomer.setPhone1(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.TELEFON2)
                        && iColumns.get(SSCustomerExporter.TELEFON2) == col) {
                    iCustomer.setPhone2(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.FAX)
                        && iColumns.get(SSCustomerExporter.FAX) == col) {
                    iCustomer.setTelefax(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.EPOST)
                        && iColumns.get(SSCustomerExporter.EPOST) == col) {
                    iCustomer.setEMail(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.HEMSIDA)
                        && iColumns.get(SSCustomerExporter.HEMSIDA) == col) {
                    iCustomer.setHomepage(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.KONTAKTPERSON)
                        && iColumns.get(SSCustomerExporter.KONTAKTPERSON) == col) {
                    iCustomer.setYourContactPerson(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.ORGANISATIONSNUMMER)
                        && iColumns.get(SSCustomerExporter.ORGANISATIONSNUMMER) == col) {
                    iCustomer.setRegistrationNumber(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.BANKGIRO)
                        && iColumns.get(SSCustomerExporter.BANKGIRO) == col) {
                    iCustomer.setBankgiro(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.PLUSGIRO)
                        && iColumns.get(SSCustomerExporter.PLUSGIRO) == col) {
                    iCustomer.setPlusgiro(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.VAT_NUMMER)
                        && iColumns.get(SSCustomerExporter.VAT_NUMMER) == col) {
                    iCustomer.setVATNumber(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.VALUTA)
                        && iColumns.get(SSCustomerExporter.VALUTA) == col) {
                    iCustomer.setInvoiceCurrency(iValue.isEmpty() ? null : getCurrency(iValue));
                }
                if (iColumns.containsKey(SSCustomerExporter.BETALNINGSVILLKOR)
                        && iColumns.get(SSCustomerExporter.BETALNINGSVILLKOR) == col) {
                    iCustomer.setPaymentTerm(iValue.isEmpty() ? null : getPaymentTerm(iValue));
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSVILLKOR)
                        && iColumns.get(SSCustomerExporter.LEVERANSVILLKOR) == col) {
                    iCustomer.setDeliveryTerm(iValue.isEmpty() ? null : getDeliveryTerm(iValue));
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSSATT)
                        && iColumns.get(SSCustomerExporter.LEVERANSSATT) == col) {
                    iCustomer.setDeliveryWay(iValue.isEmpty() ? null : getDeliveryWay(iValue));
                }
                if (iColumns.containsKey(SSCustomerExporter.KREDITGRANS)
                        && iColumns.get(SSCustomerExporter.KREDITGRANS) == col) {
                    iCustomer.setCreditLimit(parseDecimal(iValue));
                }
                if (iColumns.containsKey(SSCustomerExporter.RABATT)
                        && iColumns.get(SSCustomerExporter.RABATT) == col) {
                    iCustomer.setDiscount(parseDecimal(iValue));
                }
                if (iColumns.containsKey(SSCustomerExporter.KOMMENTAR)
                        && iColumns.get(SSCustomerExporter.KOMMENTAR) == col) {
                    iCustomer.setComment(SSCustomer.limitComment(iValue));
                }
                if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_NAMN)
                        && iColumns.get(SSCustomerExporter.FAKTURAADRESS_NAMN) == col) {
                    iCustomer.getInvoiceAddress().setName(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_ADRESS1)
                        && iColumns.get(SSCustomerExporter.FAKTURAADRESS_ADRESS1) == col) {
                    iCustomer.getInvoiceAddress().setAddress1(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_ADRESS2)
                        && iColumns.get(SSCustomerExporter.FAKTURAADRESS_ADRESS2) == col) {
                    iCustomer.getInvoiceAddress().setAddress2(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_POSTNUMMER)
                        && iColumns.get(SSCustomerExporter.FAKTURAADRESS_POSTNUMMER)
                                == col) {
                    iCustomer.getInvoiceAddress().setZipCode(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_POSTORT)
                        && iColumns.get(SSCustomerExporter.FAKTURAADRESS_POSTORT) == col) {
                    iCustomer.getInvoiceAddress().setCity(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_LAND)
                        && iColumns.get(SSCustomerExporter.FAKTURAADRESS_LAND) == col) {
                    iCustomer.getInvoiceAddress().setCountry(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_NAMN)
                        && iColumns.get(SSCustomerExporter.LEVERANSADRESS_NAMN) == col) {
                    iCustomer.getDeliveryAddress().setName(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_ADRESS1)
                        && iColumns.get(SSCustomerExporter.LEVERANSADRESS_ADRESS1) == col) {
                    iCustomer.getDeliveryAddress().setAddress1(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_ADRESS2)
                        && iColumns.get(SSCustomerExporter.LEVERANSADRESS_ADRESS2) == col) {
                    iCustomer.getDeliveryAddress().setAddress2(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_POSTNUMMER)
                        && iColumns.get(SSCustomerExporter.LEVERANSADRESS_POSTNUMMER)
                                == col) {
                    iCustomer.getDeliveryAddress().setZipCode(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_POSTORT)
                        && iColumns.get(SSCustomerExporter.LEVERANSADRESS_POSTORT) == col) {
                    iCustomer.getDeliveryAddress().setCity(iValue);
                }
                if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_LAND)
                        && iColumns.get(SSCustomerExporter.LEVERANSADRESS_LAND) == col) {
                    iCustomer.getDeliveryAddress().setCountry(iValue);
                }
            }
            if (iCustomer.getNumber() != null && !iCustomer.getNumber().isEmpty()) {
                iCustomers.add(iCustomer);
            }
        }
        return iCustomers;
    }

    /**
     * Shows a summary dialog before import is applied.
     *
     * @param iCustomers customers queued for import
     * @return {@code true} when user confirms import
     */
    private boolean showImportReport(List<SSCustomer> iCustomers) {
        SSImportReportDialog iDialog = new SSImportReportDialog(SSMainFrame.getInstance(),
                SSBundle.getBundle().getString("customerframe.import.report"));
        // Generate the import dialog
        StringBuilder sb = new StringBuilder();

        sb.append("<html>");
        sb.append("Följande kolumner har importerats från kundfilen:<br>");
        sb.append("<ul>");
        if (iColumns.containsKey(SSCustomerExporter.KUNDNUMMER)) {
            sb.append("<li>").append(SSCustomerExporter.KUNDNUMMER).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.NAMN)) {
            sb.append("<li>").append(SSCustomerExporter.NAMN).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.TELEFON1)) {
            sb.append("<li>").append(SSCustomerExporter.TELEFON1).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.TELEFON2)) {
            sb.append("<li>").append(SSCustomerExporter.TELEFON2).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.FAX)) {
            sb.append("<li>").append(SSCustomerExporter.FAX).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.EPOST)) {
            sb.append("<li>").append(SSCustomerExporter.EPOST).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.HEMSIDA)) {
            sb.append("<li>").append(SSCustomerExporter.HEMSIDA).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.KONTAKTPERSON)) {
            sb.append("<li>").append(SSCustomerExporter.KONTAKTPERSON).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.ORGANISATIONSNUMMER)) {
            sb.append("<li>").append(SSCustomerExporter.ORGANISATIONSNUMMER).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.BANKGIRO)) {
            sb.append("<li>").append(SSCustomerExporter.BANKGIRO).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.PLUSGIRO)) {
            sb.append("<li>").append(SSCustomerExporter.PLUSGIRO).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.VAT_NUMMER)) {
            sb.append("<li>").append(SSCustomerExporter.VAT_NUMMER).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.VALUTA)) {
            sb.append("<li>").append(SSCustomerExporter.VALUTA).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.BETALNINGSVILLKOR)) {
            sb.append("<li>").append(SSCustomerExporter.BETALNINGSVILLKOR).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSVILLKOR)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSVILLKOR).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSSATT)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSSATT).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.KREDITGRANS)) {
            sb.append("<li>").append(SSCustomerExporter.KREDITGRANS).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.RABATT)) {
            sb.append("<li>").append(SSCustomerExporter.RABATT).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.KOMMENTAR)) {
            sb.append("<li>").append(SSCustomerExporter.KOMMENTAR).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_NAMN)) {
            sb.append("<li>").append(SSCustomerExporter.FAKTURAADRESS_NAMN).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_ADRESS1)) {
            sb.append("<li>").append(SSCustomerExporter.FAKTURAADRESS_ADRESS1).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_ADRESS2)) {
            sb.append("<li>").append(SSCustomerExporter.FAKTURAADRESS_ADRESS2).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_POSTNUMMER)) {
            sb.append("<li>").append(SSCustomerExporter.FAKTURAADRESS_POSTNUMMER).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_POSTORT)) {
            sb.append("<li>").append(SSCustomerExporter.FAKTURAADRESS_POSTORT).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.FAKTURAADRESS_LAND)) {
            sb.append("<li>").append(SSCustomerExporter.FAKTURAADRESS_LAND).append("</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_NAMN)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSADRESS_NAMN).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_ADRESS1)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSADRESS_ADRESS1).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_ADRESS2)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSADRESS_ADRESS2).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_POSTNUMMER)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSADRESS_POSTNUMMER).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_POSTORT)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSADRESS_POSTORT).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSCustomerExporter.LEVERANSADRESS_LAND)) {
            sb.append("<li>").append(SSCustomerExporter.LEVERANSADRESS_LAND).append(
                    "</li>");
        }

        sb.append("</ul>");
        sb.append("Följande kunder kommer att importeras:<br>");

        sb.append("<ul>");
        for (SSCustomer iCustomer : iCustomers) {
            sb.append("<li>");
            sb.append(iCustomer);
            sb.append("</li>");
        }
        sb.append("</ul>");

        sb.append("Fortsätt med importeringen ?");
        sb.append("</html>");

        iDialog.setText(sb.toString());
        iDialog.setSize(640, 480);
        SSMainFrame iMainFrame = SSMainFrame.getInstance();
        if (iMainFrame != null) {
            iDialog.setLocationRelativeTo(iMainFrame);
        }

        return iDialog.showDialog() == JOptionPane.OK_OPTION;
    }

    public void doImport() throws SSImportException {
        List<SSCustomer> iCustomers = new LinkedList<>();

        try {
            DocumentBuilderFactory iDocBuilderFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder iDocBuilder = iDocBuilderFactory.newDocumentBuilder();
            Document iDoc = iDocBuilder.parse(iFile);

            iDoc.getDocumentElement().normalize();

            if (!iDoc.getDocumentElement().getNodeName().equals("Customers")) {
                throw new SSImportException("Filen innehåller inga kunder");
            }

            NodeList iCustomerList = iDoc.getElementsByTagName("Customer");

            if (iCustomerList.getLength() == 0) {
                throw new SSImportException("Filen innehåller inga kunder");
            }

            for (int i = 0; i < iCustomerList.getLength(); i++) {
                SSCustomer iCustomer = new SSCustomer();

                Node iCustomerNode = iCustomerList.item(i);

                if (iCustomerNode.getNodeType() == Node.ELEMENT_NODE) {

                    NodeList iTextCustomerAttList;
                    String iValue;
                    Element iCustomerElement = (Element) iCustomerNode;

                    // Kund-id
                    NodeList iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "CustomerNo");
                    Element iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);

                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setNumber(iValue);
                    }

                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "CustomerName");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setName(iValue);
                    }

                    // Valuta
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "CurrencyCode");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        SSCurrency iCurrency = getCurrency(iValue);

                        iCustomer.setInvoiceCurrency(iCurrency);
                    }

                    // Vår kontaktperson
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "OurContactPerson");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setOurContactPerson(iValue);
                    }

                    // Er kontaktperson
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "YourContactPerson");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setYourContactPerson(iValue);
                    }

                    // Betalningsvillkor
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "PaymentTerms");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setPaymentTerm(getPaymentTerm(iValue));
                    }

                    // Leveransvillkor
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryTerms");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setDeliveryTerm(getDeliveryTerm(iValue));
                    }

                    // Leveranssätt
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryMethod");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setDeliveryWay(getDeliveryWay(iValue));
                    }

                    // Momsfri
                    iCustomerAttList = iCustomerElement.getElementsByTagName("TaxFree");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setTaxFree(Boolean.parseBoolean(iValue));
                    }

                    // EU-försäljning
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "EuSaleCommodity");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setEuSaleCommodity(Boolean.parseBoolean(iValue));
                    }

                    // EU-försäljning 3e-part
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "EuSaleThirdPartCommodity");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setEuSaleYhirdPartCommodity(Boolean.parseBoolean(iValue));
                    }

                    // Vat. nr
                    iCustomerAttList = iCustomerElement.getElementsByTagName("VATRegNo");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setVATNumber(iValue);
                    }

                    // E-post
                    iCustomerAttList = iCustomerElement.getElementsByTagName("Email");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setEMail(iValue);
                    }

                    // Hemsida
                    iCustomerAttList = iCustomerElement.getElementsByTagName("Homepage");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setHomepage(iValue);
                    }

                    // Org. nr
                    iCustomerAttList = iCustomerElement.getElementsByTagName("CompanyNo");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setRegistrationNumber(iValue);
                    }

                    // Faxnummer
                    iCustomerAttList = iCustomerElement.getElementsByTagName("Telefax");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setTelefax(iValue);
                    }

                    // Telefon
                    iCustomerAttList = iCustomerElement.getElementsByTagName("Telephone");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setPhone1(iValue);
                    }

                    // Telefon2
                    iCustomerAttList = iCustomerElement.getElementsByTagName("Telephone2");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setPhone2(iValue);
                    }

                    // Fakturaadress namn
                    SSAddress iInvoiceAddress = new SSAddress();

                    iCustomerAttList = iCustomerElement.getElementsByTagName("InvoiceName");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iInvoiceAddress.setName(iValue);
                    }

                    // Fakturaadress adress1
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "InvoiceAddress1");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iInvoiceAddress.setAddress1(iValue);
                    }

                    // Fakturaadress adress2
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "InvoiceAddress2");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iInvoiceAddress.setAddress2(iValue);
                    }

                    // Fakturaadress postnummer
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "InvoicePostCode");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iInvoiceAddress.setZipCode(iValue);
                    }

                    // Fakturaadress stad
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "InvoicePostOffice");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iInvoiceAddress.setCity(iValue);
                    }

                    // Fakturaadress land
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "InvoiceCountry");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iInvoiceAddress.setCountry(iValue);
                    }

                    iCustomer.setInvoiceAddress(iInvoiceAddress);

                    // Leveransadress namn
                    SSAddress iDeliveryAddress = new SSAddress();

                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryName");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iDeliveryAddress.setName(iValue);
                    }

                    // Leveransadress adress1
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryAddress1");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iDeliveryAddress.setAddress1(iValue);
                    }

                    // Leveransadress adress2
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryAddress2");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iDeliveryAddress.setAddress2(iValue);
                    }

                    // Leveransadress postnummer
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryPostCode");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iDeliveryAddress.setZipCode(iValue);
                    }

                    // Leveransadress stad
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryPostOffice");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iDeliveryAddress.setCity(iValue);
                    }

                    // Leveransadress land
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "DeliveryCountry");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iDeliveryAddress.setCountry(iValue);
                    }

                    iCustomer.setDeliveryAddress(iDeliveryAddress);

                    // Kommentar
                    iCustomerAttList = iCustomerElement.getElementsByTagName("Comment");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setComment(SSCustomer.limitComment(iValue));
                    }

                    // Dölj enhetspris på följesedel
                    iCustomerAttList = iCustomerElement.getElementsByTagName(
                            "HideUnitPrice");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? "false"
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setHideUnitprice(Boolean.parseBoolean(iValue));
                    }

                    // Kreditgräns
                    iCustomerAttList = iCustomerElement.getElementsByTagName("CreditLimit");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? "0.0"
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setCreditLimit(new BigDecimal(iValue));
                    }

                    // Rabatt
                    iCustomerAttList = iCustomerElement.getElementsByTagName("Discount");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? "0.0"
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setDiscount(new BigDecimal(iValue));
                    }

                    // Bankgiro
                    iCustomerAttList = iCustomerElement.getElementsByTagName("BgNo");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setBankgiro(iValue);
                    }

                    // Plusgiro
                    iCustomerAttList = iCustomerElement.getElementsByTagName("PgNo");
                    iFirstCustomerAttElement = (Element) iCustomerAttList.item(0);
                    if (iFirstCustomerAttElement != null) {
                        iTextCustomerAttList = iFirstCustomerAttElement.getChildNodes();
                        iValue = iTextCustomerAttList.item(0) == null
                                ? ""
                                : iTextCustomerAttList.item(0).getNodeValue().trim();
                        iCustomer.setPlusgiro(iValue);
                    }

                    iCustomers.add(iCustomer);
                }
            }

            for (SSCustomer pCustomer : iCustomers) {
                if (se.swedsoft.bookkeeping.data.system.SSSalesContext.getCustomers().contains(pCustomer)) {
                    se.swedsoft.bookkeeping.data.system.SSSalesContext.updateCustomer(pCustomer);
                } else {
                    se.swedsoft.bookkeeping.data.system.SSSalesContext.addCustomer(pCustomer);
                }
            }

        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new SSImportException(e.getMessage());
        }
    }

    private BigDecimal parseDecimal(String pValue) {
        if (pValue == null || pValue.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(pValue.trim().replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new SSImportException("Ogiltigt numeriskt värde i importfilen: %s", pValue);
        }
    }

    private SSCurrency getCurrency(String iName) {
        for (SSCurrency iCurrency : se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getCurrencies()) {
            if (iCurrency.getName().equals(iName)) {
                return iCurrency;
            }
        }
        return null;
    }

    private SSPaymentTerm getPaymentTerm(String iName) {
        for (SSPaymentTerm iPaymentTerm : se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getPaymentTerms()) {
            if (iPaymentTerm.getName().equals(iName)) {
                return iPaymentTerm;
            }
        }
        return null;
    }

    private SSDeliveryTerm getDeliveryTerm(String iName) {
        for (SSDeliveryTerm iDeliveryTerm : se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getDeliveryTerms()) {
            if (iDeliveryTerm.getName().equals(iName)) {
                return iDeliveryTerm;
            }
        }
        return null;
    }

    private SSDeliveryWay getDeliveryWay(String iName) {
        for (SSDeliveryWay iDeliveryWay : se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getDeliveryWays()) {
            if (iDeliveryWay.getName().equals(iName)) {
                return iDeliveryWay;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return "se.swedsoft.bookkeeping.importexport.excel.SSCustomerImporter"
                + "{iColumns=" + iColumns
                + ", iFile=" + iFile
                + '}';
    }
}
