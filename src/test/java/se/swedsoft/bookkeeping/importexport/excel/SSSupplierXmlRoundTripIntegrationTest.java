package se.swedsoft.bookkeeping.importexport.excel;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSSupplier;
import se.swedsoft.bookkeeping.data.system.SSMasterdataContext;
import se.swedsoft.bookkeeping.importexport.util.SSTestFileHelper;
import se.swedsoft.bookkeeping.testsupport.system.SSV2DatabaseFixture;

import java.sql.Connection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


/**
 * Integration test for supplier XML export/import roundtrip.
 */
@Tag("integration")
class SSSupplierXmlRoundTripIntegrationTest {

    private static final String JDBC_URL = "jdbc:hsqldb:mem:fribok_test_v2_supplier_xml_roundtrip";
    private static final String SUPPLIER_NUMBER = "S-XML-IT-001";
    private static Connection connection;

    @BeforeAll
    static void setupV2Database() throws Exception {
        connection = SSV2DatabaseFixture.openDatabase(JDBC_URL);
    }

    @AfterAll
    static void teardownV2Database() throws Exception {
        SSV2DatabaseFixture.closeDatabase(connection);
    }

    @BeforeEach
    void resetState() {
        SSV2DatabaseFixture.clearState();
        deleteSupplierIfPresent();
    }

    @AfterEach
    void cleanupState() {
        deleteSupplierIfPresent();
        SSV2DatabaseFixture.clearState();
    }

    @Test
    void xmlExportAndImportRoundTripsSupplierFields() throws Exception {
        SSSupplier iSupplier = new SSSupplier();
        iSupplier.setNumber(SUPPLIER_NUMBER);
        iSupplier.setName("XML Leverantör AB");
        iSupplier.setOurContact("Vår Kontakt");
        iSupplier.setYourContact("Er Kontakt");
        iSupplier.setEMail("xml.lev@fribok.se");
        iSupplier.setRegistrationNumber("556000-1234");
        iSupplier.setVATNumber("SE556000123401");
        iSupplier.setTelefax("08-111111");
        iSupplier.setPhone1("08-123456");
        iSupplier.setPhone2("070-123456");
        iSupplier.setBankGiro("123-4567");
        iSupplier.setPlusGiro("12 34 56-7");
        iSupplier.setHomepage("https://lev.fribok.se");
        iSupplier.setOurCustomerNr("K-77");
        iSupplier.setOutpaymentNumber(42);
        iSupplier.setComment("Kommentar å ä ö");
        iSupplier.getAddress().setName("Adress XML AB");
        iSupplier.getAddress().setAddress1("Gatan 1");
        iSupplier.getAddress().setAddress2("Box 2");
        iSupplier.getAddress().setZipCode("11122");
        iSupplier.getAddress().setCity("Stockholm");
        iSupplier.getAddress().setCountry("Sverige");

        SSTestFileHelper.withTempFile("fribok-supplier-xml-roundtrip", ".xml", iFile -> {
            new SSSupplierExporter(iFile.toFile(), List.of(iSupplier)).doXMLExport();
            new SSSupplierImporter(iFile.toFile()).doImport();
            SSV2DatabaseFixture.clearState();

            SSSupplier i = SSMasterdataContext.getSuppliers().stream()
                    .filter(s -> SUPPLIER_NUMBER.equals(s.getNumber())).findFirst()
                    .orElseThrow(() -> new AssertionError("Imported supplier was not found"));

            assertThat(i.getName()).isEqualTo("XML Leverantör AB");
            assertThat(i.getOurContact()).isEqualTo("Vår Kontakt");
            assertThat(i.getYourContact()).isEqualTo("Er Kontakt");
            assertThat(i.getEMail()).isEqualTo("xml.lev@fribok.se");
            assertThat(i.getRegistrationNumber()).isEqualTo("556000-1234");
            assertThat(i.getVATNumber()).isEqualTo("SE556000123401");
            assertThat(i.getTelefax()).isEqualTo("08-111111");
            assertThat(i.getPhone1()).isEqualTo("08-123456");
            assertThat(i.getPhone2()).isEqualTo("070-123456");
            assertThat(i.getBankgiro()).isEqualTo("123-4567");
            assertThat(i.getPlusgiro()).isEqualTo("12 34 56-7");
            assertThat(i.getHomepage()).isEqualTo("https://lev.fribok.se");
            assertThat(i.getOurCustomerNr()).isEqualTo("K-77");
            assertThat(i.getOutpaymentNumber()).isEqualTo(42);
            assertThat(i.getComment()).isEqualTo("Kommentar å ä ö");
            assertThat(i.getAddress().getName()).isEqualTo("Adress XML AB");
            assertThat(i.getAddress().getAddress1()).isEqualTo("Gatan 1");
            assertThat(i.getAddress().getAddress2()).isEqualTo("Box 2");
            assertThat(i.getAddress().getZipCode()).isEqualTo("11122");
            assertThat(i.getAddress().getCity()).isEqualTo("Stockholm");
            assertThat(i.getAddress().getCountry()).isEqualTo("Sverige");
        });
    }

    private void deleteSupplierIfPresent() {
        SSMasterdataContext.getSuppliers().stream()
                .filter(s -> SUPPLIER_NUMBER.equals(s.getNumber()))
                .toList()
                .forEach(SSMasterdataContext::deleteSupplier);
        SSV2DatabaseFixture.clearState();
    }
}