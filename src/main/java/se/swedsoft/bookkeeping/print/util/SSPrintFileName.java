package se.swedsoft.bookkeeping.print.util;


import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Builds suggested file names for printed sales documents.
 */
public final class SSPrintFileName {

    private SSPrintFileName() {}

    /**
     * Builds a name on the form {@code <prefix> <number>, <customer> <year>}.
     * Missing parts are left out and characters that are illegal in file names are removed.
     *
     * @param pPrefix document type prefix
     * @param pNumber document number, may be null
     * @param pCustomerNr customer number, may be null
     * @param pDate document date, may be null
     * @return the file name without extension
     */
    public static String build(String pPrefix, Integer pNumber, String pCustomerNr, LocalDate pDate) {
        StringBuilder iName = new StringBuilder(pPrefix == null ? "" : pPrefix.trim());

        if (pNumber != null) {
            iName.append(' ').append(pNumber);
        }
        String iCustomerNr = pCustomerNr == null ? "" : pCustomerNr.trim();

        if (!iCustomerNr.isEmpty()) {
            iName.append(',').append(' ').append(iCustomerNr);
        }
        if (pDate != null) {
            iName.append(' ').append(pDate.getYear());
        }
        return sanitize(iName.toString());
    }

    /**
     * Builds a name in the same way as {@link #build}, with a report title in upper case as prefix.
     *
     * @param pTitle report title, written with an initial capital only in the file name
     * @param pNumber document number, may be null
     * @param pPartnerNr customer or supplier number, may be null
     * @param pDate document date, may be null
     * @return the file name without extension
     */
    public static String buildFromTitle(String pTitle, Integer pNumber, String pPartnerNr, LocalDate pDate) {
        String iTitle = pTitle == null ? "" : pTitle.trim();

        if (!iTitle.isEmpty()) {
            iTitle = iTitle.substring(0, 1).toUpperCase(Locale.ROOT) + iTitle.substring(1).toLowerCase(Locale.ROOT);
        }
        return build(iTitle, pNumber, pPartnerNr, pDate);
    }

    /**
     * Replaces accented letters with their base letter and other non-ASCII characters with an underscore, since
     * some e-mail clients cannot show attachment names with other characters.
     *
     * @param pName file name
     * @return the name in ASCII
     */
    public static String toAscii(String pName) {
        return Normalizer.normalize(pName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^\\x20-\\x7E]", "_");
    }

    /**
     * Removes characters that are not allowed in file names and parentheses.
     *
     * @param pName raw name
     * @return sanitized name
     */
    public static String sanitize(String pName) {
        if (pName == null) {
            return "";
        }
        return pName.replaceAll("[\\\\/:*?\"<>|()\\p{Cntrl}]", "").replaceAll("\\s+", " ").trim();
    }
}
