package se.swedsoft.bookkeeping.gui.util.filechooser;


import se.swedsoft.bookkeeping.gui.util.filechooser.util.SSFilterPDF;

import java.io.File;
import java.util.Locale;

/**
 * File chooser for documents that may only be saved as PDF.
 */
public class SSPdfFileChooser extends SSFileChooser {

    private static SSPdfFileChooser cInstance;

    private SSPdfFileChooser() {
        super(new SSFilterPDF());
    }

    /**
     * Returns the shared instance, which remembers the last used directory.
     *
     * @return the file chooser
     */
    public static SSPdfFileChooser getInstance() {
        if (cInstance == null) {
            cInstance = new SSPdfFileChooser();
        }
        return cInstance;
    }

    /**
     * Adds the PDF extension before the selection is approved, so that the check for an existing file is made
     * on the file that will be written.
     */
    @Override
    public void approveSelection() {
        File iFile = getSelectedFile();

        if (iFile != null) {
            setSelectedFile(withPdfExtension(iFile));
        }
        super.approveSelection();
    }

    /**
     * Returns the file with the extension {@code .pdf}, added after any other extension.
     *
     * @param pFile selected file
     * @return the same file if it already is a PDF file, otherwise the file with {@code .pdf} added
     */
    static File withPdfExtension(File pFile) {
        if (pFile.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            return pFile;
        }
        return new File(pFile.getParentFile(), pFile.getName() + ".pdf");
    }
}
