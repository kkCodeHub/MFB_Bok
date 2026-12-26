package se.swedsoft.bookkeeping.print.util;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.base.JRBasePrintPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import se.swedsoft.bookkeeping.gui.util.filechooser.util.SSFilterPDF;

import java.io.File;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SSReportExportTest {

    @TempDir
    private File iDirectory;

    @Test
    void savesPdfFromFilterWhenExtensionIsMissing() throws JRException {
        SSReportExport.save(createPrint(), new SSFilterPDF(), new File(iDirectory, "rapport"));

        assertThat(new File(iDirectory, "rapport.pdf")).isNotEmpty();
    }

    @Test
    void savesRtfFromExtension() throws JRException {
        SSReportExport.save(createPrint(), new SSFilterPDF(), new File(iDirectory, "rapport.rtf"));

        assertThat(new File(iDirectory, "rapport.rtf")).isNotEmpty();
    }

    @Test
    void throwsWhenFileCannotBeWritten() {
        File iFile = new File(new File(iDirectory, "missing"), "rapport.pdf");

        assertThatThrownBy(() -> SSReportExport.savePdf(createPrint(), iFile)).isInstanceOf(JRException.class);
    }

    @Test
    void throwsForUnknownExtension() {
        File iFile = new File(iDirectory, "rapport.txt");

        assertThatThrownBy(() -> SSReportExport.save(createPrint(), new SSFilterPDF(), iFile))
            .isInstanceOf(JRException.class);
    }

    private static JasperPrint createPrint() {
        JasperPrint iPrint = new JasperPrint();

        iPrint.setName("test");
        iPrint.setPageWidth(595);
        iPrint.setPageHeight(842);
        iPrint.addPage(new JRBasePrintPage());
        return iPrint;
    }
}
