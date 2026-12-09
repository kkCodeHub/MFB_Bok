package se.swedsoft.bookkeeping.importexport.excel;


import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSProduct;
import se.swedsoft.bookkeeping.data.SSProductRow;
import se.swedsoft.bookkeeping.data.SSSupplier;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.common.SSTaxCode;
import se.swedsoft.bookkeeping.data.common.SSUnit;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSProductContext;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInitDialog;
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
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * User: Andreas Lago
 * Date: 2006-aug-01
 * Time: 11:32:25
 */
public class SSProductImporter {    private static final Logger LOG = LoggerFactory.getLogger(SSProductImporter.class);


    private final File iFile;

    private final Map<String, Integer> iColumns;

    static Integer parseQuantityToTenths(String iValue) {
        if (iValue == null) {
            return null;
        }

        String iNormalized = iValue.trim().replace(',', '.');
        if (iNormalized.length() == 0) {
            return null;
        }

        BigDecimal iDecimal = new BigDecimal(iNormalized);
        return iDecimal.movePointRight(1).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /**
     * Rounds order point and order count to whole units when the product only allows whole quantities.
     *
     * @param pProduct imported product
     */
    static void adjustToWholeQuantity(SSProduct pProduct) {
        if (!pProduct.isOnlyWholeQuantity()) {
            return;
        }
        pProduct.setOrderpoint(roundToWholeTenths(pProduct.getOrderpoint()));
        pProduct.setOrdercount(roundToWholeTenths(pProduct.getOrdercount()));
    }

    private static Integer roundToWholeTenths(Integer pTenths) {
        if (pTenths == null) {
            return null;
        }
        return BigDecimal.valueOf(pTenths, 1).setScale(0, RoundingMode.HALF_UP).intValue() * 10;
    }

    private static SSTaxCode taxCodeFromRate(String iValue) {
        if (iValue == null) {
            return SSTaxCode.TAXRATE_0;
        }
        String iNormalized = iValue.replace("%", "").replace(',', '.').trim();
        if (iNormalized.isEmpty()) {
            return SSTaxCode.TAXRATE_0;
        }

        BigDecimal iRate;
        try {
            iRate = new BigDecimal(iNormalized);
        } catch (NumberFormatException e) {
            return SSTaxCode.decode(iValue);
        }

        for (SSTaxCode iCode : new SSTaxCode[] {SSTaxCode.TAXRATE_1, SSTaxCode.TAXRATE_2, SSTaxCode.TAXRATE_3}) {
            SSNewCompany iCompany = SSCompanyYearContext.getCurrentCompany();
            if (iCompany != null && iCompany.getTaxRate(iCode).filter(r -> r.compareTo(iRate) == 0).isPresent()) {
                return iCode;
            }
        }
        return SSTaxCode.TAXRATE_0;
    }

    /**
     * Creates a product importer.
     *
     * @param iFile source Excel file
     */
    public SSProductImporter(File iFile) {
        this.iFile = iFile;
        iColumns = new HashMap<>();
    }

    /**
     * Imports products from the configured file.
     *
     * @throws IOException if reading the file fails
     * @throws SSImportException if import content is invalid
     */
    public void doImport() throws IOException, SSImportException {
        List<SSProduct> iProducts;

        try {
            Workbook iWorkbook = SSExcelWorkbookReader.openWorkbook(iFile);

            Sheet iSheet = iWorkbook.getSheetAt(0);

            iProducts = importProducts(new SSExcelSheet(iSheet));

            iWorkbook.close();

        } catch (IOException e) {
            throw new SSImportException(e.getLocalizedMessage());
        }
        final List<SSProduct> iNewProducts = new LinkedList<>(iProducts);
        final boolean iResult = showImportReport(iProducts);

        SSInitDialog.runProgress(SSMainFrame.getInstance(), "Importerar produkter",
                () -> {

                        if (iResult) {
                            List<SSProduct> iExistingProducts = SSProductContext.getProducts();

                            for (SSProduct iProduct : iNewProducts) {
                                if (iExistingProducts.contains(iProduct)) {
                                    SSProductContext.updateProduct(iProduct);
                                } else {
                                    SSProductContext.addProduct(iProduct);
                                }
                            }
                        }

                    });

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
                if (iName.equalsIgnoreCase(SSProductExporter.BESKRIVNING)) {
                    this.iColumns.put(SSProductExporter.BESKRIVNING, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.PRODUKTNUMMER)) {
                    this.iColumns.put(SSProductExporter.PRODUKTNUMMER, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.FORSALJNINGSPRIS)) {
                    this.iColumns.put(SSProductExporter.FORSALJNINGSPRIS, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.INKOPSPRIS)) {
                    this.iColumns.put(SSProductExporter.INKOPSPRIS, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.ENHETSFRAKT)) {
                    this.iColumns.put(SSProductExporter.ENHETSFRAKT, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.MOMS)) {
                    this.iColumns.put(SSProductExporter.MOMS, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.ENHET)) {
                    this.iColumns.put(SSProductExporter.ENHET, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.VIKT)) {
                    this.iColumns.put(SSProductExporter.VIKT, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.VOLYM)) {
                    this.iColumns.put(SSProductExporter.VOLYM, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.LEVERANTOR)) {
                    this.iColumns.put(SSProductExporter.LEVERANTOR, iIndex);
                } else if (iName.equalsIgnoreCase(
                        SSProductExporter.LEVERANTORENS_ARTIKEL_NUMMER)) {
                    this.iColumns.put(SSProductExporter.LEVERANTORENS_ARTIKEL_NUMMER,
                            iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.BESTALLNINGSPUNKT)) {
                    this.iColumns.put(SSProductExporter.BESTALLNINGSPUNKT, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.LAGERPLATS)) {
                    this.iColumns.put(SSProductExporter.LAGERPLATS, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.LAGERANTAL)) {
                    this.iColumns.put(SSProductExporter.LAGERANTAL, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.DISPONIBELT)) {
                    this.iColumns.put(SSProductExporter.DISPONIBELT, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.LAGERPRIS)) {
                    this.iColumns.put(SSProductExporter.LAGERPRIS, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.UTGATT)) {
                    this.iColumns.put(SSProductExporter.UTGATT, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.LAGERVARA)) {
                    this.iColumns.put(SSProductExporter.LAGERVARA, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.HELA_ANTAL)) {
                    this.iColumns.put(SSProductExporter.HELA_ANTAL, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.BESTALLNINGSANTAL)) {
                    this.iColumns.put(SSProductExporter.BESTALLNINGSANTAL, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.SVENSK_TEXT)) {
                    this.iColumns.put(SSProductExporter.SVENSK_TEXT, iIndex);
                } else if (iName.equalsIgnoreCase(SSProductExporter.ENGELSK_TEXT)) {
                    this.iColumns.put(SSProductExporter.ENGELSK_TEXT, iIndex);
                } else {
                    throw new SSImportException("Ogiltigt kolumnnamn i importfilen: %s",
                            iName);
                }
            }
            iIndex++;
        }
    }

    private static boolean parseYesNo(String pValue) {
        if (pValue == null) {
            return false;
        }
        String iValue = pValue.trim();

        return iValue.equalsIgnoreCase(SSProductExporter.JA) || iValue.equalsIgnoreCase("true")
                || iValue.equalsIgnoreCase("yes") || iValue.equals("1");
    }

    /**
     * Creates the product for a row; an existing product with the same number is copied so that
     * columns missing in the file keep their current values.
     */
    private SSProduct createProductForRow(List<SSExcelCell> pCells) {
        Integer iNumberColumn = iColumns.get(SSProductExporter.PRODUKTNUMMER);

        if (iNumberColumn != null && iNumberColumn < pCells.size()) {
            String iNumber = pCells.get(iNumberColumn).getString();

            if (iNumber != null && !iNumber.isBlank()) {
                SSProduct iExisting = getProduct(iNumber.trim());

                if (iExisting != null) {
                    return new SSProduct(iExisting);
                }
            }
        }
        return new SSProduct();
    }

    /**
     * Imports products from the provided worksheet.
     *
     * @param iSheet source sheet
     * @return imported products
     */
    private List<SSProduct> importProducts(SSExcelSheet iSheet) {

        List<SSExcelRow> iRows = iSheet.getRows();

        if (iRows.size() < 2) {
            throw new SSImportException(SSBundle.getBundle(), "productframe.import.norows");
        }

        getColumnIndexes(iRows.getFirst());

        List<SSProduct> iProducts = new LinkedList<>();

        for (int row = 1; row < iRows.size(); row++) {
            SSExcelRow iRow = iRows.get(row);

            // Skip empty rows
            if (iRow.empty()) {
                continue;
            }

            List<SSExcelCell> iCells = iRow.getCells();

            SSProduct iProduct = createProductForRow(iCells);

            // Get the cell
            for (int col = 0; col < iCells.size(); col++) {
                SSExcelCell iCell = iCells.get(col);

                // Get the column name
                String iValue = iCell.getString();
                boolean iBlank = iValue == null || iValue.isBlank();

                if (iValue != null) {
                    iValue = iValue.trim();
                }

                DecimalFormat iFormat = new DecimalFormat("0,0000");

                iFormat.setParseBigDecimal(true);

                try {
                    if (iColumns.containsKey(SSProductExporter.PRODUKTNUMMER)
                            && iColumns.get(SSProductExporter.PRODUKTNUMMER) == col) {
                        iProduct.setNumber(iValue);
                    }
                    if (iColumns.containsKey(SSProductExporter.BESKRIVNING)
                            && iColumns.get(SSProductExporter.BESKRIVNING) == col) {
                        iProduct.setDescription(iValue);
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.FORSALJNINGSPRIS)
                            && iColumns.get(SSProductExporter.FORSALJNINGSPRIS) == col) {
                        iProduct.setSellingPrice((BigDecimal) iFormat.parse(iValue));
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.INKOPSPRIS)
                            && iColumns.get(SSProductExporter.INKOPSPRIS) == col) {
                        iProduct.setPurchasePrice((BigDecimal) iFormat.parse(iValue));
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.ENHETSFRAKT)
                            && iColumns.get(SSProductExporter.ENHETSFRAKT) == col) {
                        iProduct.setUnitFreight((BigDecimal) iFormat.parse(iValue));
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.MOMS)
                            && iColumns.get(SSProductExporter.MOMS) == col) {
                        iProduct.setTaxCode(SSTaxCode.decode(iValue));
                    }
                    if (iColumns.containsKey(SSProductExporter.ENHET)
                            && iColumns.get(SSProductExporter.ENHET) == col) {
                        iProduct.setUnit(SSUnit.decode(iValue).orElse(null));
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.VIKT)
                            && iColumns.get(SSProductExporter.VIKT) == col) {
                        iProduct.setWeight((BigDecimal) iFormat.parse(iValue));
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.VOLYM)
                            && iColumns.get(SSProductExporter.VOLYM) == col) {
                        iProduct.setVolume((BigDecimal) iFormat.parse(iValue));
                    }
                    if (iColumns.containsKey(SSProductExporter.LEVERANTOR)
                            && iColumns.get(SSProductExporter.LEVERANTOR) == col) {
                        iProduct.setSupplierNr(iValue);
                    }
                    if (iColumns.containsKey(
                            SSProductExporter.LEVERANTORENS_ARTIKEL_NUMMER)
                                    && iColumns.get(
                                            SSProductExporter.LEVERANTORENS_ARTIKEL_NUMMER)
                                                    == col) {
                        iProduct.setSupplierProductNr(iValue);
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.BESTALLNINGSPUNKT)
                            && iColumns.get(SSProductExporter.BESTALLNINGSPUNKT) == col) {
                        iProduct.setOrderpoint(parseQuantityToTenths(iValue));
                    }
                    if (iColumns.containsKey(SSProductExporter.LAGERPLATS)
                            && iColumns.get(SSProductExporter.LAGERPLATS) == col) {
                        iProduct.setWarehouseLocation(iValue);
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.LAGERPRIS)
                            && iColumns.get(SSProductExporter.LAGERPRIS) == col) {
                        iProduct.setStockPrice((BigDecimal) iFormat.parse(iValue));
                    }
                    if (iColumns.containsKey(SSProductExporter.UTGATT)
                            && iColumns.get(SSProductExporter.UTGATT) == col) {
                        iProduct.setExpired(parseYesNo(iValue));
                    }
                    if (iColumns.containsKey(SSProductExporter.LAGERVARA)
                            && iColumns.get(SSProductExporter.LAGERVARA) == col) {
                        iProduct.setStockProduct(parseYesNo(iValue));
                    }
                    if (iColumns.containsKey(SSProductExporter.HELA_ANTAL)
                            && iColumns.get(SSProductExporter.HELA_ANTAL) == col) {
                        iProduct.setOnlyWholeQuantity(parseYesNo(iValue));
                    }
                    if (!iBlank && iColumns.containsKey(SSProductExporter.BESTALLNINGSANTAL)
                            && iColumns.get(SSProductExporter.BESTALLNINGSANTAL) == col) {
                        iProduct.setOrdercount(parseQuantityToTenths(iValue));
                    }
                    if (iColumns.containsKey(SSProductExporter.SVENSK_TEXT)
                            && iColumns.get(SSProductExporter.SVENSK_TEXT) == col) {
                        iProduct.setDescription(Locale.forLanguageTag("sv"), iValue);
                    }
                    if (iColumns.containsKey(SSProductExporter.ENGELSK_TEXT)
                            && iColumns.get(SSProductExporter.ENGELSK_TEXT) == col) {
                        iProduct.setDescription(Locale.forLanguageTag("en"), iValue);
                    }

                } catch (ParseException | NumberFormatException e) {
                    LOG.error("Unexpected error", e);
                    final int iCol = col;
                    String iColumnName = iColumns.entrySet().stream()
                            .filter(entry -> entry.getValue() == iCol)
                            .map(Map.Entry::getKey)
                            .findFirst()
                            .orElse("kolumn " + (col + 1));

                    throw new SSImportException(
                            "Ogiltigt värde \"%s\" i kolumn \"%s\" på rad %s: %s",
                            iValue, iColumnName, row + 1, e.getLocalizedMessage());
                }

            }
            adjustToWholeQuantity(iProduct);
            if (iProduct.getNumber() != null && !iProduct.getNumber().isEmpty()) {
                iProducts.add(iProduct);
            }
        }
        return iProducts;
    }

    /**
     * Shows a summary dialog before import is applied.
     *
     * @param iProducts products queued for import
     * @return {@code true} when user confirms import
     */
    private boolean showImportReport(List<SSProduct> iProducts) {
        SSImportReportDialog iDialog = new SSImportReportDialog(SSMainFrame.getInstance(),
                SSBundle.getBundle().getString("productframe.import.report"));
        // Generate the import dialog
        StringBuilder sb = new StringBuilder();

        sb.append("<html>");
        sb.append("F�ljande kolumner har importerats fr�n produktfilen:<br>");
        sb.append("<ul>");
        if (iColumns.containsKey(SSProductExporter.PRODUKTNUMMER)) {
            sb.append("<li>").append(SSProductExporter.PRODUKTNUMMER).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.BESKRIVNING)) {
            sb.append("<li>").append(SSProductExporter.BESKRIVNING).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.FORSALJNINGSPRIS)) {
            sb.append("<li>").append(SSProductExporter.FORSALJNINGSPRIS).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.INKOPSPRIS)) {
            sb.append("<li>").append(SSProductExporter.INKOPSPRIS).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.ENHETSFRAKT)) {
            sb.append("<li>").append(SSProductExporter.ENHETSFRAKT).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.MOMS)) {
            sb.append("<li>").append(SSProductExporter.MOMS).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.ENHET)) {
            sb.append("<li>").append(SSProductExporter.ENHET).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.VIKT)) {
            sb.append("<li>").append(SSProductExporter.VIKT).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.VOLYM)) {
            sb.append("<li>").append(SSProductExporter.VOLYM).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.LEVERANTOR)) {
            sb.append("<li>").append(SSProductExporter.LEVERANTOR).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.LEVERANTORENS_ARTIKEL_NUMMER)) {
            sb.append("<li>").append(SSProductExporter.LEVERANTORENS_ARTIKEL_NUMMER).append(
                    "</li>");
        }
        if (iColumns.containsKey(SSProductExporter.BESTALLNINGSPUNKT)) {
            sb.append("<li>").append(SSProductExporter.BESTALLNINGSPUNKT).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.LAGERPLATS)) {
            sb.append("<li>").append(SSProductExporter.LAGERPLATS).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.LAGERPRIS)) {
            sb.append("<li>").append(SSProductExporter.LAGERPRIS).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.UTGATT)) {
            sb.append("<li>").append(SSProductExporter.UTGATT).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.LAGERVARA)) {
            sb.append("<li>").append(SSProductExporter.LAGERVARA).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.HELA_ANTAL)) {
            sb.append("<li>").append(SSProductExporter.HELA_ANTAL).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.BESTALLNINGSANTAL)) {
            sb.append("<li>").append(SSProductExporter.BESTALLNINGSANTAL).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.SVENSK_TEXT)) {
            sb.append("<li>").append(SSProductExporter.SVENSK_TEXT).append("</li>");
        }
        if (iColumns.containsKey(SSProductExporter.ENGELSK_TEXT)) {
            sb.append("<li>").append(SSProductExporter.ENGELSK_TEXT).append("</li>");
        }

        sb.append("</ul>");
        sb.append("F�ljande produkter kommer att importeras:<br>");

        sb.append("<ul>");
        for (SSProduct iProduct : iProducts) {
            sb.append("<li>");
            sb.append(iProduct);
            sb.append("</li>");
        }
        sb.append("</ul>");
        sb.append("Forts�tt med importeringen ?");
        sb.append("</html>");

        iDialog.setText(sb.toString());
        iDialog.setSize(640, 480);
        SSMainFrame iMainFrame = SSMainFrame.getInstance();
        if (iMainFrame != null) {
            iDialog.setLocationRelativeTo(iMainFrame);
        }

        return iDialog.showDialog() == JOptionPane.OK_OPTION;
    }

    public void doXMLImport() throws SSImportException {
        List<SSProduct> iProducts = new LinkedList<>();

        try {
            DocumentBuilderFactory iDocBuilderFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder iDocBuilder = iDocBuilderFactory.newDocumentBuilder();
            Document iDoc = iDocBuilder.parse(iFile);

            iDoc.getDocumentElement().normalize();

            if (!iDoc.getDocumentElement().getNodeName().equals("Products")) {
                throw new SSImportException("Filen inneh�ller inga produkter");
            }

            NodeList iProductList = iDoc.getElementsByTagName("Product");

            if (iProductList.getLength() == 0) {
                throw new SSImportException("Filen inneh�ller inga produkter");
            }

            for (int i = 0; i < iProductList.getLength(); i++) {
                SSProduct iProduct = new SSProduct();

                Node iProductNode = iProductList.item(i);

                if (iProductNode.getNodeType() == Node.ELEMENT_NODE) {

                    NodeList iTextProductAttList;
                    String iValue;
                    Element iProductElement = (Element) iProductNode;

                    NodeList iProductAttList = iProductElement.getElementsByTagName(
                            "ProductNo");
                    Element iFirstProductAttElement = (Element) iProductAttList.item(0);

                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setNumber(iValue == null ? "" : iValue);
                    }

                    iProductAttList = iProductElement.getElementsByTagName(
                            "ProductDescription");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setDescription(iValue == null ? "" : iValue);
                    }

                    iProductAttList = iProductElement.getElementsByTagName("UnitPrice");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setSellingPrice(
                                iValue == null
                                        ? new BigDecimal("0.0")
                                        : new BigDecimal(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("TaxRate");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setTaxCode(taxCodeFromRate(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("PurchasePrice");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setPurchasePrice(
                                iValue == null
                                        ? new BigDecimal("0.0")
                                        : new BigDecimal(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("UnitFreight");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setUnitFreight(
                                iValue == null
                                        ? new BigDecimal("0.0")
                                        : new BigDecimal(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("Unit");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setUnit(iValue == null ? null : SSUnit.decode(iValue).orElse(null));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("Weight");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setWeight(
                                iValue == null
                                        ? new BigDecimal("0.0")
                                        : new BigDecimal(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("Volume");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setVolume(
                                iValue == null
                                        ? new BigDecimal("0.0")
                                        : new BigDecimal(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("SaleAccount");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setDefaultAccount(SSDefaultAccount.Sales,
                                iValue == null ? null : Integer.parseInt(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName(
                            "PurchaseAccount");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setDefaultAccount(SSDefaultAccount.Purchases,
                                iValue == null ? null : Integer.parseInt(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("Expired");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setExpired(Boolean.parseBoolean(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("StockProduct");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setStockProduct(Boolean.parseBoolean(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("WholeNumber");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setOnlyWholeQuantity(Boolean.parseBoolean(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName(
                            "WarehouseLocation");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setWarehouseLocation(iValue);
                    }

                    iProductAttList = iProductElement.getElementsByTagName("OrderPoint");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setOrderpoint(parseQuantityToTenths(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("OrderCount");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setOrdercount(parseQuantityToTenths(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName("StockPrice");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setStockPrice(iValue == null || iValue.isEmpty()
                                ? new BigDecimal("0.0")
                                : new BigDecimal(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName(
                            "SupplierProductNo");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setSupplierProductNr(iValue);
                    }

                    iProductAttList = iProductElement.getElementsByTagName("Supplier");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setSupplier(getSupplier(iValue));
                    }

                    iProductAttList = iProductElement.getElementsByTagName(
                            "SvProductDescription");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setDescription(Locale.forLanguageTag("sv"), iValue);
                    }

                    iProductAttList = iProductElement.getElementsByTagName(
                            "EnProductDescription");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);
                    if (iFirstProductAttElement != null) {
                        iTextProductAttList = iFirstProductAttElement.getChildNodes();
                        iValue = iTextProductAttList.item(0) == null
                                ? null
                                : iTextProductAttList.item(0).getNodeValue().trim();
                        iProduct.setDescription(Locale.forLanguageTag("en"), iValue);
                    }

                    iProductAttList = iProductElement.getElementsByTagName("Detail");
                    iFirstProductAttElement = (Element) iProductAttList.item(0);

                    NodeList iRowList = iFirstProductAttElement.getElementsByTagName(
                            "ParcelRow");
                    List<SSProductRow> iRows = new LinkedList<>();

                    for (int j = 0; j < iRowList.getLength(); j++) {
                        SSProductRow iRow = new SSProductRow();
                        Node iRowNode = iRowList.item(j);

                        if (iRowNode.getNodeType() == Node.ELEMENT_NODE) {
                            Element iRowElement = (Element) iRowNode;

                            NodeList iTextRowAttList;
                            NodeList iRowAttList = iRowElement.getElementsByTagName(
                                    "IncludedProductNo");
                            Element iFirstRowAttElement = (Element) iRowAttList.item(0);

                            if (iFirstRowAttElement != null) {
                                iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                iValue = iTextRowAttList.item(0) == null
                                        ? null
                                        : iTextRowAttList.item(0).getNodeValue().trim();
                                iRow.setProduct(getProduct(iValue));
                            }

                            iRowAttList = iRowElement.getElementsByTagName("RowQuantity");
                            iFirstRowAttElement = (Element) iRowAttList.item(0);
                            if (iFirstRowAttElement != null) {
                                iTextRowAttList = iFirstRowAttElement.getChildNodes();
                                iValue = iTextRowAttList.item(0) == null
                                        ? null
                                        : iTextRowAttList.item(0).getNodeValue().trim();
                                iRow.setQuantity(parseQuantityToTenths(iValue));
                            }

                            if (iRow.getProductNr() != null) {
                                iRows.add(iRow);
                            }
                        }

                    }
                    if (!iRows.isEmpty()) {
                        iProduct.setParcelRows(iRows);
                    }

                    adjustToWholeQuantity(iProduct);
                    iProducts.add(iProduct);
                }
            }
            List<SSProduct> iExistingProducts = se.swedsoft.bookkeeping.data.system.SSProductContext.getProducts();

            for (SSProduct pProduct : iProducts) {
                if (iExistingProducts.contains(pProduct)) {
                    SSProductContext.updateProduct(pProduct);
                } else {
                    SSProductContext.addProduct(pProduct);
                }
            }

        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new SSImportException(e.getMessage());
        }
    }

    private SSProduct getProduct(String iNumber) {
        List<SSProduct> iProducts = SSProductContext.getProducts();

        for (SSProduct iProduct : iProducts) {
            if (iProduct.getNumber().equals(iNumber)) {
                return iProduct;
            }
        }
        return null;
    }

    private SSSupplier getSupplier(String iNumber) {
        for (SSSupplier iSupplier : se.swedsoft.bookkeeping.data.system.SSPurchaseContext.getSuppliers()) {
            if (iSupplier.getNumber().equals(iNumber)) {
                return iSupplier;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return "se.swedsoft.bookkeeping.importexport.excel.SSProductImporter"
                + "{iColumns=" + iColumns
                + ", iFile=" + iFile
                + '}';
    }
}
