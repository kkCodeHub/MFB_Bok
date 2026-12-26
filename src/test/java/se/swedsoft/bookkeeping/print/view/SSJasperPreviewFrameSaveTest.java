package se.swedsoft.bookkeeping.print.view;

import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.base.JRBasePrintPage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import se.swedsoft.bookkeeping.gui.util.filechooser.util.SSFilterPDF;
import sun.misc.Unsafe;

import java.awt.GraphicsEnvironment;
import java.io.File;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SSJasperPreviewFrameSaveTest {

    @TempDir
    private File iDirectory;

    private final AtomicInteger iOutputActions = new AtomicInteger();

    private static String cHeadless;

    /**
     * Keeps the error dialog from being shown, also when the test is run from an IDE.
     */
    @BeforeAll
    static void forceHeadless() {
        cHeadless = System.getProperty("java.awt.headless");
        System.setProperty("java.awt.headless", "true");
        assumeTrue(GraphicsEnvironment.isHeadless(), "AWT was already started with a screen");
    }

    @AfterAll
    static void restoreHeadless() {
        if (cHeadless == null) {
            System.clearProperty("java.awt.headless");
        } else {
            System.setProperty("java.awt.headless", cHeadless);
        }
    }

    @Test
    void runsOutputActionWhenFileIsSaved() throws Exception {
        createFrame().saveDocument(new SSFilterPDF(), new File(iDirectory, "order.pdf"));

        assertThat(iOutputActions).hasValue(1);
    }

    @Test
    void doesNotRunOutputActionWhenSaveFails() throws Exception {
        createFrame().saveDocument(new SSFilterPDF(), new File(new File(iDirectory, "missing"), "order.pdf"));

        assertThat(iOutputActions).hasValue(0);
    }

    /**
     * Creates a frame without running its constructor, since the report viewer needs a screen.
     */
    private SSJasperPreviewFrame createFrame() throws Exception {
        Field iUnsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        iUnsafeField.setAccessible(true);
        SSJasperPreviewFrame iFrame = (SSJasperPreviewFrame) ((Unsafe) iUnsafeField.get(null))
            .allocateInstance(SSJasperPreviewFrame.class);

        Field iPrinterField = SSJasperPreviewFrame.class.getDeclaredField("iPrinter");
        iPrinterField.setAccessible(true);
        iPrinterField.set(iFrame, createPrint());
        iFrame.setOnOutputAction(iOutputActions::incrementAndGet);
        return iFrame;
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
