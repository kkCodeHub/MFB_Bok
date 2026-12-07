package se.swedsoft.bookkeeping.importexport.xml;


import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.fribok.bookkeeping.app.Path;
import se.swedsoft.bookkeeping.data.SSAddress;
import se.swedsoft.bookkeeping.data.SSCustomer;
import se.swedsoft.bookkeeping.data.SSOrder;
import se.swedsoft.bookkeeping.data.SSProduct;
import se.swedsoft.bookkeeping.data.base.SSSaleRow;
import se.swedsoft.bookkeeping.data.common.*;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSSalesContext;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInformationDialog;
import se.swedsoft.bookkeeping.importexport.util.SSImportException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

import se.swedsoft.bookkeeping.util.SSDateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class SSOrderImporter {    private static final Logger LOG = LoggerFactory.getLogger(SSOrderImporter.class);
    private static final int DEFAULT_QUANTITY_TENTHS = 10;


    private File iFile;

    private List<SSCustomer> iCustomers;
    private List<SSProduct> iProducts;

    public SSOrderImporter(File pFile) {
        iCustomers = new LinkedList<>();
        iProducts = new LinkedList<>();
        iFile = pFile;
    }

    public void doImport() throws SSImportException {
        List<SSOrder> iOrders = new LinkedList<>();

        try {
            DocumentBuilderFactory iDocBuilderFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder iDocBuilder = iDocBuilderFactory.newDocumentBuilder();
            Document iDoc = iDocBuilder.parse(iFile.getAbsolutePath());

            iDoc.getDocumentElement().normalize();

            if (!iDoc.getDocumentElement().getNodeName().equals("Orders")) {
                throw new SSImportException("Filen innehåller inga ordrar");
            }

            NodeList iOrderList = iDoc.getElementsByTagName("Order");

            if (iOrderList.getLength() == 0) {
                throw new SSImportException("Filen innehåller inga ordrar");
            }

            for (int i = 0; i < iOrderList.getLength(); i++) {

                /** Nummren nedan har inget att göra med i, utan bara visar ordningen dom
                 *  fälten förekommer i filen.
                 * 0 = ORDERNR, 1 = ORDERDATE, 2 = CUSTOMER-ID, 3 = CUSTOMERNAME
                 * 4 = OURCONTACTPERSON, 5 = YOURCONTACTPERSON, 6 = DELAYINTEREST
                 * 7 = CURRENCY, 8 = PAYMENTTERM, 9 = DELIVERYTERM, 10 = DELIVERYWAY
                 * 11 = TAXFREE, 12 = ORDERTEXT, 13 = TAXRATE1, 14 = TAXRATE2
                 * 15 = TAXRATE3, 16 = EUSALECOMMODITY, 17 = EUSALETHIRDPARTCOMMODITY
                 * 17 = INVOICENAME, 18 = INVOICEADDRESS1, 19 = INVOICEADDRESS2
                 * 20 = INVOICEZIPCODE, 21 = INVOICECITY, 22 = INVOICECOUNTRY
                 * 23 = DELIVERYNAME, 24 = DELIVERYADDRESS1, 25 = DELIVERYADDRESS2
                 * 26 = DELIVERYZIPCODE, 27 = DELIVERYCITY, 28 = ROWS
                 **/
                SSOrder iOrder = new SSOrder();

                Node iOrderNode = iOrderList.item(i);

                if (iOrderNode.getNodeType() == Node.ELEMENT_NODE) {

                    NodeList iTextOrderAttList = null;
                    String iValue = null;
                    Element iOrderElement = (Element) iOrderNode;
                    // Ordernummer (Kommer ändras innan ordern sparas)
                    NodeList iOrderAttList = iOrderElement.getElementsByTagName(
                            "SellerOrderNo");
                    Element iFirstOrderAttElement = (Element) iOrderAttList.item(0);

                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0).getNodeValue() == null
                                ? ""
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        iOrder.setNumber(iValue == null ? 0 : Integer.parseInt(iValue));
                    }

                    // Orderdatum
                    iOrderAttList = iOrderElement.getElementsByTagName("OrderDate");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0).getNodeValue() == null
                                ? ""
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        DateTimeFormatter iFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd");

                        try {
                            iOrder.setLocalDate(
                                    iValue == null ? SSDateUtil.today() : LocalDate.parse(iValue, iFormat));
                        } catch (DateTimeParseException e) {
                            iOrder.setLocalDate(SSDateUtil.today());
                        }
                    }

                    // Dröjsmålsränta
                    iOrderAttList = iOrderElement.getElementsByTagName("DelayInterest");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0) == null
                                ? "0.0"
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        iOrder.setDelayInterest(new BigDecimal(iValue));
                    }

                    // Ordertext
                    iOrderAttList = iOrderElement.getElementsByTagName("Text");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0) == null
                                ? ""
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        iOrder.setText(iValue);
                    }

                    // Momskod 1
                    iOrderAttList = iOrderElement.getElementsByTagName("TaxRate1");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0) == null
                                ? "0.0"
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        iOrder.setTaxRate1(new BigDecimal(iValue));
                    }

                    // Momskod 2
                    iOrderAttList = iOrderElement.getElementsByTagName("TaxRate2");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0) == null
                                ? "0.0"
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        iOrder.setTaxRate2(new BigDecimal(iValue));
                    }

                    // Momskod 3
                    iOrderAttList = iOrderElement.getElementsByTagName("TaxRate3");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0) == null
                                ? "0.0"
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        iOrder.setTaxRate3(new BigDecimal(iValue));
                    }

                    // Kund-id
                    iValue = null;
                    iOrderAttList = iOrderElement.getElementsByTagName("CustomerNumber");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                    SSCustomer iCustomer = null;

                    if (iFirstOrderAttElement != null) {
                        iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                        iValue = iTextOrderAttList.item(0) == null
                                ? ""
                                : iTextOrderAttList.item(0).getNodeValue().trim();
                        iCustomer = getCustomer(iValue);
                    }
                    if (iCustomer != null) {
                        // Kunden finns. använd kunddatan från databasen
                        iOrder.setCustomer(iCustomer);

                        // Valuta
                        iOrderAttList = iOrderElement.getElementsByTagName("CurrencyCode");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            SSCurrency iCurrency = getCurrency(iValue);

                            iOrder.setCurrency(iCurrency);
                            iOrder.setCurrencyRate(iCurrency.getExchangeRate());
                        }

                        // Betalningsvillkor
                        iOrderAttList = iOrderElement.getElementsByTagName("PaymentTerms");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iOrder.setPaymentTerm(getPaymentTerm(iValue));
                        }

                        // Leveransvillkor
                        iOrderAttList = iOrderElement.getElementsByTagName("DeliveryTerms");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iOrder.setDeliveryTerm(getDeliveryTerm(iValue));
                        }

                        // Leveranssätt
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "DeliveryMethod");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iOrder.setDeliveryWay(getDeliveryWay(iValue));
                        }

                    } else {
                        // Kunden finns inte. Skapa en ny med data från filen
                        iCustomer = new SSCustomer();
                        iCustomer.setNumber(iValue);

                        // Kundnamn
                        iOrderAttList = iOrderElement.getElementsByTagName("CustomerName");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setName(iValue);
                        }

                        // Vår kontaktperson
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "OurContactPerson");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setOurContactPerson(iValue);
                        }

                        // Er kontaktperson
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "YourContactPerson");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setYourContactPerson(iValue);
                        }

                        // Valuta
                        iOrderAttList = iOrderElement.getElementsByTagName("CurrencyCode");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            SSCurrency iCurrency = getCurrency(iValue);

                            iCustomer.setInvoiceCurrency(iCurrency);
                        }

                        // Betalningsvillkor
                        iOrderAttList = iOrderElement.getElementsByTagName("PaymentTerms");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setPaymentTerm(getPaymentTerm(iValue));
                        }

                        // Leveransvillkor
                        iOrderAttList = iOrderElement.getElementsByTagName("DeliveryTerms");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setDeliveryTerm(getDeliveryTerm(iValue));
                        }

                        // Leveranssätt
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "DeliveryMethod");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setDeliveryWay(getDeliveryWay(iValue));
                        }

                        // Momsfri
                        iOrderAttList = iOrderElement.getElementsByTagName("TaxFree");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setTaxFree(Boolean.valueOf(iValue));
                        }

                        // EU-försäljning
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "EuSaleCommodity");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setEuSaleCommodity(Boolean.valueOf(iValue));
                        }

                        // EU-försäljning 3e-part
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "EuSaleThirdPartCommodity");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setEuSaleYhirdPartCommodity(Boolean.valueOf(iValue));
                        }

                        // Vat. nr
                        iOrderAttList = iOrderElement.getElementsByTagName("VATRegNo");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setVATNumber(iValue);
                        }

                        // E-post
                        iOrderAttList = iOrderElement.getElementsByTagName("Email");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setEMail(iValue);
                        }

                        // Org. nr
                        iOrderAttList = iOrderElement.getElementsByTagName("CompanyNo");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setRegistrationNumber(iValue);
                        }

                        // Faxnummer
                        iOrderAttList = iOrderElement.getElementsByTagName("Telefax");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setTelefax(iValue);
                        }

                        // Telefon
                        iOrderAttList = iOrderElement.getElementsByTagName("Telephone");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setPhone1(iValue);
                        }

                        // Telefon2
                        iOrderAttList = iOrderElement.getElementsByTagName("Telephone2");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iCustomer.setPhone2(iValue);
                        }

                        // Fakturaadress namn
                        SSAddress iInvoiceAddress = new SSAddress();

                        iOrderAttList = iOrderElement.getElementsByTagName("InvoiceName");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iInvoiceAddress.setName(iValue);
                        }

                        // Fakturaadress adress1
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "InvoiceAddress1");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iInvoiceAddress.setAddress1(iValue);
                        }

                        // Fakturaadress adress2
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "InvoiceAddress2");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iInvoiceAddress.setAddress2(iValue);
                        }

                        // Fakturaadress postnummer
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "InvoicePostCode");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iInvoiceAddress.setZipCode(iValue);
                        }

                        // Fakturaadress stad
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "InvoicePostOffice");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iInvoiceAddress.setCity(iValue);
                        }

                        // Fakturaadress land
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "InvoiceCountry");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iInvoiceAddress.setCountry(iValue);
                        }

                        iCustomer.setInvoiceAddress(iInvoiceAddress);

                        // Leveransadress namn
                        SSAddress iDeliveryAddress = new SSAddress();

                        iOrderAttList = iOrderElement.getElementsByTagName("DeliveryName");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iDeliveryAddress.setName(iValue);
                        }

                        // Leveransadress adress1
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "DeliveryAddress1");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iDeliveryAddress.setAddress1(iValue);
                        }

                        // Leveransadress adress2
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "DeliveryAddress2");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iDeliveryAddress.setAddress2(iValue);
                        }

                        // Leveransadress postnummer
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "DeliveryPostCode");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iDeliveryAddress.setZipCode(iValue);
                        }

                        // Leveransadress stad
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "DeliveryPostOffice");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iDeliveryAddress.setCity(iValue);
                        }

                        // Leveransadress land
                        iOrderAttList = iOrderElement.getElementsByTagName(
                                "DeliveryCountry");
                        iFirstOrderAttElement = (Element) iOrderAttList.item(0);
                        if (iFirstOrderAttElement != null) {
                            iTextOrderAttList = iFirstOrderAttElement.getChildNodes();
                            iValue = iTextOrderAttList.item(0) == null
                                    ? ""
                                    : iTextOrderAttList.item(0).getNodeValue().trim();
                            iDeliveryAddress.setCountry(iValue);
                        }

                        iCustomer.setDeliveryAddress(iDeliveryAddress);

                        iOrder.setCustomer(iCustomer);

                        if (iCustomer.getNumber() != null) {
                            iCustomers.add(iCustomer);
                        }
                    }

                    iOrderAttList = iOrderElement.getElementsByTagName("Detail");
                    iFirstOrderAttElement = (Element) iOrderAttList.item(0);

                    NodeList iRowList = iFirstOrderAttElement.getElementsByTagName(
                            "ArticleRow");

                    for (int j = 0; j < iRowList.getLength(); j++) {

                        /**
                         * 0 = PRODUCTNR, 1 = PRODUCTDESCRIPTION, 2 = UNITPRICE
                         * 3 = QUANTITY, 4 = UNIT, 5 = DISCOUNT, 6 = SUM, 7 = TAX
                         */
                        SSSaleRow iRow = new SSSaleRow();
                        Node iRowNode = iRowList.item(j);

                        if (iRowNode.getNodeType() == Node.ELEMENT_NODE) {
                            Element iRowElement = (Element) iRowNode;
                            // Antal
                            NodeList iTextRowAttList = null;
                            NodeList iRowAttList = iRowElement.getElementsByTagName(
                                    "QuantityOrdered");
                            Element iFirstRowAttElement = (Element) iRowAttList.item(0);

                            if (iFirstOrderAttElement != null) {
                                iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                iValue = iTextRowAttList.item(0) == null
                                        ? "0"
                                        : iTextRowAttList.item(0).getNodeValue().trim();
                                iRow.setQuantity(parseQuantityToTenths(iValue));
                            }

                            // Rabatt
                            iRowAttList = iRowElement.getElementsByTagName(
                                    "TotalLineDiscountPercent");
                            iFirstRowAttElement = (Element) iRowAttList.item(0);
                            if (iFirstOrderAttElement != null) {
                                iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                iValue = iTextRowAttList.item(0) == null
                                        ? null
                                        : iTextRowAttList.item(0).getNodeValue().trim();
                                iRow.setDiscount(
                                        iValue == null ? null : new BigDecimal(iValue));
                            }

                            // Produktnr
                            iRowAttList = iRowElement.getElementsByTagName(
                                    "SellerArticleNo");
                            iFirstRowAttElement = (Element) iRowAttList.item(0);
                            SSProduct iProduct = null;

                            if (iFirstOrderAttElement != null) {
                                iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                iValue = iTextRowAttList.item(0) == null
                                        ? ""
                                        : iTextRowAttList.item(0).getNodeValue().trim();
                                iProduct = getProduct(iValue);
                            }

                            if (iProduct != null) {
                                // Produkten fanns i databasen, använd produktdata för raden
                                iRow.setProductOnly(iProduct);

                                // Enhetspris
                                iRowAttList = iRowElement.getElementsByTagName("UnitPrice");
                                iFirstRowAttElement = (Element) iRowAttList.item(0);
                                if (iFirstOrderAttElement != null) {
                                    iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                    iValue = iTextRowAttList.item(0) == null
                                            ? "0.0"
                                            : iTextRowAttList.item(0).getNodeValue().trim();
                                    iRow.setUnitprice(new BigDecimal(iValue));
                                }

                            } else {
                                iProduct = new SSProduct();
                                iProduct.setNumber(iValue);

                                // Produktbeskrivning
                                iRowAttList = iRowElement.getElementsByTagName(
                                        "ArticleDescription");
                                iFirstRowAttElement = (Element) iRowAttList.item(0);
                                if (iFirstOrderAttElement != null) {
                                    iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                    iValue = iTextRowAttList.item(0) == null
                                            ? ""
                                            : iTextRowAttList.item(0).getNodeValue().trim();
                                    iProduct.setDescription(iValue);
                                }

                                // Enhetspris
                                iRowAttList = iRowElement.getElementsByTagName("UnitPrice");
                                iFirstRowAttElement = (Element) iRowAttList.item(0);
                                if (iFirstOrderAttElement != null) {
                                    iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                    iValue = iTextRowAttList.item(0) == null
                                            ? "0.0"
                                            : iTextRowAttList.item(0).getNodeValue().trim();
                                    iProduct.setSellingPrice(new BigDecimal(iValue));
                                }

                                // Enhet
                                iRowAttList = iRowElement.getElementsByTagName("Unit");
                                iFirstRowAttElement = (Element) iRowAttList.item(0);
                                if (iFirstOrderAttElement != null) {
                                    iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                    iValue = iTextRowAttList.item(0) == null
                                            ? ""
                                            : iTextRowAttList.item(0).getNodeValue().trim();
                                    iProduct.setUnit(getUnit(iValue));
                                }

                                // Moms
                                iRowAttList = iRowElement.getElementsByTagName(
                                        "VATPercentage");
                                iFirstRowAttElement = (Element) iRowAttList.item(0);
                                if (iFirstOrderAttElement != null) {
                                    iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                    iValue = iTextRowAttList.item(0) == null
                                            ? ""
                                            : iTextRowAttList.item(0).getNodeValue().trim();
                                    iProduct.setTaxCode(SSTaxCode.decode(iValue));
                                }
                                if (iProduct.getNumber() != null) {
                                    iProducts.add(iProduct);
                                }

                                iRow.setProductOnly(iProduct);
                            }
                            if (iRow.getProductNr() != null) {
                                iOrder.getRows().add(iRow);
                            }
                        }
                    }
                    if (iOrder.getCustomerNr() != null) {
                        iOrders.add(iOrder);
                    }

                }
            }

            for (SSProduct iProduct : iProducts) {
                se.swedsoft.bookkeeping.data.system.SSProductContext.addProduct(iProduct);
            }
            for (SSCustomer iCustomer : iCustomers) {
                se.swedsoft.bookkeeping.data.system.SSSalesContext.addCustomer(iCustomer);
            }

            for (SSOrder iNewOrder : iOrders) {
                SSSalesContext.addOrder(iNewOrder);
            }

        } catch (ParserConfigurationException e) {
            throw new SSImportException(e.getMessage());
        } catch (SAXException e) {
            throw new SSImportException(e.getMessage());
        } catch (IOException e) {
            throw new SSImportException(e.getMessage());
        }
    }

    private SSCustomer getCustomer(String iNumber) {
        List<SSCustomer> pCustomers = SSSalesContext.getCustomers();

        for (SSCustomer iCustomer : pCustomers) {
            if (iCustomer.getNumber().equals(iNumber)) {
                return iCustomer;
            }
        }

        for (SSCustomer iCustomer : iCustomers) {
            if (iCustomer.getNumber().equals(iNumber)) {
                return iCustomer;
            }
        }
        return null;
    }

    private SSCurrency getCurrency(String iName) {
        List<SSCurrency> iCurrencies = se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getCurrencies();

        for (SSCurrency iCurrency : iCurrencies) {
            if (iCurrency.getName().equals(iName)) {
                return iCurrency;
            }
        }
        return null;
    }

    private SSPaymentTerm getPaymentTerm(String iName) {
        List<SSPaymentTerm> iPaymentTerms = se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getPaymentTerms();

        for (SSPaymentTerm iPaymentTerm : iPaymentTerms) {
            if (iPaymentTerm.getName().equals(iName)) {
                return iPaymentTerm;
            }
        }
        return null;
    }

    private SSDeliveryTerm getDeliveryTerm(String iName) {
        List<SSDeliveryTerm> iDeliveryTerms = se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getDeliveryTerms();

        for (SSDeliveryTerm iDeliveryTerm : iDeliveryTerms) {
            if (iDeliveryTerm.getName().equals(iName)) {
                return iDeliveryTerm;
            }
        }
        return null;
    }

    private SSDeliveryWay getDeliveryWay(String iName) {
        List<SSDeliveryWay> iDeliveryWays = se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getDeliveryWays();

        for (SSDeliveryWay iDeliveryWay : iDeliveryWays) {
            if (iDeliveryWay.getName().equals(iName)) {
                return iDeliveryWay;
            }
        }
        return null;
    }

    private SSProduct getProduct(String iName) {
        List<SSProduct> iProducts = se.swedsoft.bookkeeping.data.system.SSProductContext.getProducts();

        for (SSProduct iProduct : iProducts) {
            if (iProduct.getNumber().equals(iName)) {
                return iProduct;
            }
        }
        for (SSProduct iProduct : this.iProducts) {
            if (iProduct.getNumber().equals(iName)) {
                return iProduct;
            }
        }
        return null;
    }

    private SSUnit getUnit(String iName) {
        List<SSUnit> iUnits = se.swedsoft.bookkeeping.data.system.SSMasterdataContext.getUnits();

        for (SSUnit iUnit : iUnits) {
            if (iUnit.getName().equals(iName)) {
                return iUnit;
            }
        }
        return null;
    }

    static Integer parseQuantityToTenths(String iValue) {
        if (iValue == null) {
            return 0;
        }

        String iNormalized = iValue.trim().replace(',', '.');
        if (iNormalized.length() == 0) {
            return 0;
        }

        BigDecimal iDecimal = new BigDecimal(iNormalized);
        return iDecimal.movePointRight(1).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.importexport.xml.SSOrderImporter");
        sb.append("{iCustomers=").append(iCustomers);
        sb.append(", iFile=").append(iFile);
        sb.append(", iProducts=").append(iProducts);
        sb.append('}');
        return sb.toString();
    }
}
