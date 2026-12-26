package se.swedsoft.bookkeeping.print.util;


import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRRuntimeException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.view.save.JRRtfSaveContributor;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.filechooser.util.SSFilterHTM;
import se.swedsoft.bookkeeping.gui.util.filechooser.util.SSFilterPDF;
import se.swedsoft.bookkeeping.gui.util.filechooser.util.SSFilterRTF;
import se.swedsoft.bookkeeping.gui.util.filechooser.util.SSFilterXLSX;

import javax.swing.filechooser.FileFilter;
import java.io.File;
import java.util.Locale;

/**
 * Writes filled reports to file. Every failure is reported as a {@link JRException}, so that callers can
 * tell whether a file was written.
 */
public final class SSReportExport {

    private SSReportExport() {
    }

    /**
     * Saves a report as PDF.
     *
     * @param pPrint the filled report
     * @param pFile  destination file
     * @throws JRException if the file could not be written
     */
    public static void savePdf(JasperPrint pPrint, File pFile) throws JRException {
        verifyPrint(pPrint);
        try {
            JasperExportManager.exportReportToPdfFile(pPrint, pFile.getPath());
        } catch (JRRuntimeException e) {
            throw new JRException(e);
        }
    }

    /**
     * Saves a report in the format given by the file extension, or by the file filter if the file has no
     * extension.
     *
     * @param pPrint  the filled report
     * @param pFilter selected file filter
     * @param pFile   destination file
     * @throws JRException if the format is unknown or the file could not be written
     */
    public static void save(JasperPrint pPrint, FileFilter pFilter, File pFile) throws JRException {
        verifyPrint(pPrint);

        String iExtension = getExtension(pFile);
        String iFormat = iExtension.isEmpty() ? getExtension(pFilter) : iExtension;
        String iFileName = pFile.getAbsolutePath() + (iExtension.isEmpty() ? "." + iFormat : "");

        try {
            switch (iFormat) {
                case "pdf":
                    savePdf(pPrint, new File(iFileName));
                    break;
                case "htm":
                case "html":
                    JasperExportManager.exportReportToHtmlFile(pPrint, iFileName);
                    break;
                case "rtf":
                    new JRRtfSaveContributor(Locale.forLanguageTag("sv-SE"), SSBundle.getBundle())
                        .save(pPrint, pFile);
                    break;
                case "xlsx":
                    JRXlsxExporter iExporter = new JRXlsxExporter();

                    iExporter.setExporterInput(new SimpleExporterInput(pPrint));
                    iExporter.setExporterOutput(new SimpleOutputStreamExporterOutput(iFileName));
                    iExporter.exportReport();
                    break;
                default:
                    throw new JRException("Unknown report file format: " + pFile.getName());
            }
        } catch (JRRuntimeException e) {
            throw new JRException(e);
        }
    }

    private static void verifyPrint(JasperPrint pPrint) throws JRException {
        if (pPrint == null) {
            throw new JRException("No report to save");
        }
    }

    private static String getExtension(FileFilter pFilter) {
        if (pFilter instanceof SSFilterPDF) {
            return "pdf";
        }
        if (pFilter instanceof SSFilterHTM) {
            return "htm";
        }
        if (pFilter instanceof SSFilterRTF) {
            return "rtf";
        }
        if (pFilter instanceof SSFilterXLSX) {
            return "xlsx";
        }
        return "";
    }

    private static String getExtension(File pFile) {
        String iName = pFile.getName();
        int iIndex = iName.lastIndexOf('.');

        return iIndex > 0 ? iName.substring(iIndex + 1).toLowerCase(Locale.ROOT) : "";
    }
}
