package se.swedsoft.bookkeeping.data.util;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.fribok.bookkeeping.app.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import se.swedsoft.bookkeeping.data.SSNewCompany;

/**
 * Reads and writes per-company settings stored in the text file
 * {@code MFB_Bok/data/settings/Settings.txt}.
 *
 * <p>The file is plain UTF-8 text (without byte order mark) so that it can be
 * opened and edited in an ordinary text editor such as Notepad. Each company
 * has one entry on the form {@code <id>BG = <color>}, preceded by a comment
 * line {@code # <company name>}. The color is either the name of a constant in
 * {@link Color} (for example {@code WHITE} or {@code LIGHT_GRAY}) or a hex code
 * on the form {@code #RRGGBB}. Missing or invalid values fall back to
 * {@link Color#WHITE}.</p>
 */
public final class SSCompanySettings {
    private static final Logger LOG = LoggerFactory.getLogger(SSCompanySettings.class);

    /** Name of the settings directory below the data directory. */
    public static final String SETTINGS_DIR = "settings";

    /** Name of the settings file inside the settings directory. */
    public static final String SETTINGS_FILE = "Settings.txt";

    /** Color name written for new companies. */
    public static final String DEFAULT_COLOR_NAME = "WHITE";

    /** Color used when no valid value can be found. */
    public static final Color DEFAULT_COLOR = Color.WHITE;

    private static final String BACKGROUND_SUFFIX = "BG";
    private static final String COMMENT_PREFIX = "#";
    private static final char BOM = '\uFEFF';
    private static final int HEX_COLOR_LENGTH = 7;
    private static final int HEX_RADIX = 16;

    private static final Map<String, Color> NAMED_COLORS = createNamedColors();

    private SSCompanySettings() {}

    /**
     * Returns the settings file in the application data directory.
     *
     * @return the settings file, which may not exist
     */
    public static File getSettingsFile() {
        return new File(new File(Path.get(Path.APP_DATA), SETTINGS_DIR), SETTINGS_FILE);
    }

    /**
     * Adds the default background entry for a newly created company to the settings file.
     *
     * @param pCompany the created company; ignored if it or its id is null
     */
    public static void addCompany(SSNewCompany pCompany) {
        if (pCompany == null || pCompany.getId() == null) {
            LOG.warn("Cannot add company settings: company or company id is missing");
            return;
        }
        addCompany(getSettingsFile(), pCompany.getId(), pCompany.getName());
    }

    /**
     * Adds the default background entry for a company to the given settings file.
     * An existing entry for the same id is replaced. The file and its directory
     * are created if missing.
     *
     * @param pFile the settings file
     * @param pCompanyId the company id
     * @param pCompanyName the company name written in the comment line, may be null
     */
    public static synchronized void addCompany(File pFile, int pCompanyId, String pCompanyName) {
        List<String> iLines = new ArrayList<>(readLines(pFile));
        removeEntry(iLines, backgroundKey(pCompanyId));

        String iName = pCompanyName == null ? "" : pCompanyName.replace('\r', ' ').replace('\n', ' ').trim();
        iLines.add(COMMENT_PREFIX + " " + iName);
        iLines.add(backgroundKey(pCompanyId) + " = " + DEFAULT_COLOR_NAME);

        writeLines(pFile, iLines);
    }

    /**
     * Removes the background entry and its comment line for a deleted company.
     *
     * @param pCompany the deleted company; ignored if it or its id is null
     */
    public static void removeCompany(SSNewCompany pCompany) {
        if (pCompany == null || pCompany.getId() == null) {
            return;
        }
        removeCompany(getSettingsFile(), pCompany.getId());
    }

    /**
     * Removes the background entry and its comment line for a company from the given file.
     * Does nothing if the file or the entry does not exist.
     *
     * @param pFile the settings file
     * @param pCompanyId the company id
     */
    public static synchronized void removeCompany(File pFile, int pCompanyId) {
        if (!pFile.isFile()) {
            return;
        }
        List<String> iLines = new ArrayList<>(readLines(pFile));
        if (removeEntry(iLines, backgroundKey(pCompanyId))) {
            writeLines(pFile, iLines);
        }
    }

    /**
     * Returns the background color for the given company.
     *
     * @param pCompany the open company, may be null
     * @return the configured color, or {@link #DEFAULT_COLOR} if none is configured or valid
     */
    public static Color getBackgroundColor(SSNewCompany pCompany) {
        if (pCompany == null || pCompany.getId() == null) {
            return DEFAULT_COLOR;
        }
        return getBackgroundColor(getSettingsFile(), pCompany.getId());
    }

    /**
     * Returns the background color for a company from the given settings file.
     *
     * @param pFile the settings file
     * @param pCompanyId the company id
     * @return the configured color, or {@link #DEFAULT_COLOR} if none is configured or valid
     */
    public static synchronized Color getBackgroundColor(File pFile, int pCompanyId) {
        if (!pFile.isFile()) {
            return DEFAULT_COLOR;
        }
        String iKey = backgroundKey(pCompanyId);
        for (String iLine : readLines(pFile)) {
            Optional<String> iValue = valueForKey(iLine, iKey);
            if (iValue.isPresent()) {
                return parseColor(iValue.get()).orElse(DEFAULT_COLOR);
            }
        }
        return DEFAULT_COLOR;
    }

    /**
     * Parses a color given either as a {@link Color} constant name (case insensitive)
     * or as a hex code on the form {@code #RRGGBB}.
     *
     * @param pValue the text to parse, may be null
     * @return the color, or empty if the value is not valid
     */
    public static Optional<Color> parseColor(String pValue) {
        if (pValue == null) {
            return Optional.empty();
        }
        String iValue = pValue.trim();
        if (iValue.startsWith(COMMENT_PREFIX)) {
            if (iValue.length() != HEX_COLOR_LENGTH) {
                return Optional.empty();
            }
            try {
                return Optional.of(new Color(Integer.parseInt(iValue.substring(1), HEX_RADIX)));
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }
        return Optional.ofNullable(NAMED_COLORS.get(iValue.toUpperCase(Locale.ROOT)));
    }

    private static String backgroundKey(int pCompanyId) {
        return pCompanyId + BACKGROUND_SUFFIX;
    }

    private static Optional<String> valueForKey(String pLine, String pKey) {
        String iLine = pLine.trim();
        if (iLine.isEmpty() || iLine.startsWith(COMMENT_PREFIX)) {
            return Optional.empty();
        }
        int iSeparator = iLine.indexOf('=');
        if (iSeparator < 0 || !iLine.substring(0, iSeparator).trim().equals(pKey)) {
            return Optional.empty();
        }
        return Optional.of(iLine.substring(iSeparator + 1).trim());
    }

    /**
     * Removes all lines with the given key, together with the comment line directly above each.
     *
     * @return true if anything was removed
     */
    private static boolean removeEntry(List<String> pLines, String pKey) {
        boolean iRemoved = false;
        for (int i = pLines.size() - 1; i >= 0; i--) {
            if (valueForKey(pLines.get(i), pKey).isPresent()) {
                pLines.remove(i);
                if (i > 0 && pLines.get(i - 1).trim().startsWith(COMMENT_PREFIX)) {
                    pLines.remove(i - 1);
                    i--;
                }
                iRemoved = true;
            }
        }
        return iRemoved;
    }

    private static List<String> readLines(File pFile) {
        if (!pFile.isFile()) {
            return Collections.emptyList();
        }
        try {
            List<String> iLines = new ArrayList<>(Files.readAllLines(pFile.toPath(), StandardCharsets.UTF_8));
            if (!iLines.isEmpty() && !iLines.get(0).isEmpty() && iLines.get(0).charAt(0) == BOM) {
                iLines.set(0, iLines.get(0).substring(1));
            }
            return iLines;
        } catch (IOException e) {
            LOG.warn("Unable to read settings file {}", pFile.getAbsolutePath(), e);
            return Collections.emptyList();
        }
    }

    private static void writeLines(File pFile, List<String> pLines) {
        File iParent = pFile.getParentFile();
        if (iParent != null && !iParent.exists() && !iParent.mkdirs() && !iParent.exists()) {
            LOG.warn("Unable to create settings directory {}", iParent.getAbsolutePath());
            return;
        }
        try {
            Files.write(pFile.toPath(), pLines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Unable to write settings file {}", pFile.getAbsolutePath(), e);
        }
    }

    private static Map<String, Color> createNamedColors() {
        Map<String, Color> iColors = new HashMap<>();
        for (Field iField : Color.class.getFields()) {
            int iModifiers = iField.getModifiers();
            if (Modifier.isStatic(iModifiers) && iField.getType() == Color.class) {
                try {
                    iColors.put(iField.getName().toUpperCase(Locale.ROOT), (Color) iField.get(null));
                } catch (IllegalAccessException e) {
                    LOG.debug("Unable to read color constant {}", iField.getName(), e);
                }
            }
        }
        return Collections.unmodifiableMap(iColors);
    }
}
