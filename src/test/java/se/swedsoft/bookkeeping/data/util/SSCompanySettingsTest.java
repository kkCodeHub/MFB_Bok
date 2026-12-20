package se.swedsoft.bookkeeping.data.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for {@link SSCompanySettings}.
 */
class SSCompanySettingsTest {

    @TempDir
    File tempDir;

    private File settingsFile() {
        return new File(new File(tempDir, SSCompanySettings.SETTINGS_DIR), SSCompanySettings.SETTINGS_FILE);
    }

    @Test
    void addCompanyWritesCommentAndWhiteEntryTest() throws IOException {
        File iFile = settingsFile();

        SSCompanySettings.addCompany(iFile, 12, "Företag Åkesson AB");

        List<String> iLines = Files.readAllLines(iFile.toPath(), StandardCharsets.UTF_8);
        assertEquals(List.of("# Företag Åkesson AB", "12BG = WHITE"), iLines);
    }

    @Test
    void addCompanyWritesUtf8WithoutBomTest() throws IOException {
        File iFile = settingsFile();

        SSCompanySettings.addCompany(iFile, 1, "Åäö");

        byte[] iBytes = Files.readAllBytes(iFile.toPath());
        assertFalse(iBytes.length >= 3 && iBytes[0] == (byte) 0xEF && iBytes[1] == (byte) 0xBB
                && iBytes[2] == (byte) 0xBF);
        assertTrue(new String(iBytes, StandardCharsets.UTF_8).contains("# Åäö"));
    }

    @Test
    void addCompanyReplacesExistingEntryTest() throws IOException {
        File iFile = settingsFile();
        SSCompanySettings.addCompany(iFile, 3, "Gammalt namn");

        SSCompanySettings.addCompany(iFile, 3, "Nytt namn");

        List<String> iLines = Files.readAllLines(iFile.toPath(), StandardCharsets.UTF_8);
        assertEquals(List.of("# Nytt namn", "3BG = WHITE"), iLines);
    }

    @Test
    void removeCompanyRemovesEntryAndCommentOnlyForThatCompanyTest() throws IOException {
        File iFile = settingsFile();
        SSCompanySettings.addCompany(iFile, 1, "Ett AB");
        SSCompanySettings.addCompany(iFile, 2, "Två AB");
        SSCompanySettings.addCompany(iFile, 11, "Elva AB");

        SSCompanySettings.removeCompany(iFile, 1);

        List<String> iLines = Files.readAllLines(iFile.toPath(), StandardCharsets.UTF_8);
        assertEquals(List.of("# Två AB", "2BG = WHITE", "# Elva AB", "11BG = WHITE"), iLines);
    }

    @Test
    void removeCompanyWithMissingFileDoesNotCreateFileTest() {
        File iFile = settingsFile();

        SSCompanySettings.removeCompany(iFile, 1);

        assertFalse(iFile.exists());
    }

    @Test
    void getBackgroundColorReadsNamedConstantTest() throws IOException {
        File iFile = writeSettings("# Företag", "5BG = light_gray");

        assertEquals(Color.LIGHT_GRAY, SSCompanySettings.getBackgroundColor(iFile, 5));
    }

    @Test
    void getBackgroundColorReadsHexCodeTest() throws IOException {
        File iFile = writeSettings("5BG=#1A2b3C");

        assertEquals(new Color(0x1A2B3C), SSCompanySettings.getBackgroundColor(iFile, 5));
    }

    @Test
    void getBackgroundColorFallsBackToWhiteForInvalidValueTest() throws IOException {
        File iFile = writeSettings("5BG = NOTACOLOR", "6BG = #12345", "7BG = #GGGGGG");

        assertEquals(Color.WHITE, SSCompanySettings.getBackgroundColor(iFile, 5));
        assertEquals(Color.WHITE, SSCompanySettings.getBackgroundColor(iFile, 6));
        assertEquals(Color.WHITE, SSCompanySettings.getBackgroundColor(iFile, 7));
    }

    @Test
    void getBackgroundColorFallsBackToWhiteWhenEntryMissingTest() throws IOException {
        File iFile = writeSettings("15BG = BLUE");

        assertEquals(Color.WHITE, SSCompanySettings.getBackgroundColor(iFile, 5));
    }

    @Test
    void getBackgroundColorFallsBackToWhiteWhenFileMissingTest() {
        assertEquals(Color.WHITE, SSCompanySettings.getBackgroundColor(settingsFile(), 5));
    }

    @Test
    void getBackgroundColorFallsBackToWhiteForNullCompanyTest() {
        assertEquals(Color.WHITE, SSCompanySettings.getBackgroundColor(null));
    }

    @Test
    void getBackgroundColorHandlesFileSavedWithBomTest() throws IOException {
        File iFile = settingsFile();
        Files.createDirectories(iFile.getParentFile().toPath());
        Files.write(iFile.toPath(), "\uFEFF5BG = RED\n".getBytes(StandardCharsets.UTF_8));

        assertEquals(Color.RED, SSCompanySettings.getBackgroundColor(iFile, 5));
    }

    private File writeSettings(String... pLines) throws IOException {
        File iFile = settingsFile();
        Files.createDirectories(iFile.getParentFile().toPath());
        Files.write(iFile.toPath(), List.of(pLines), StandardCharsets.UTF_8);
        return iFile;
    }
}
