package se.swedsoft.bookkeeping.gui.util.filechooser;

import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SSPdfFileChooserTest {

    @Test
    void keepsPdfExtension() {
        assertEquals(new File("dir", "Order 1.PDF"), SSPdfFileChooser.withPdfExtension(new File("dir", "Order 1.PDF")));
    }

    @Test
    void addsPdfAfterOtherExtension() {
        assertEquals(new File("dir", "Order.xlsx.pdf"),
            SSPdfFileChooser.withPdfExtension(new File("dir", "Order.xlsx")));
    }

    @Test
    void addsPdfWhenNumberLooksLikeExtension() {
        assertEquals(new File("dir", "Order 12.5.pdf"),
            SSPdfFileChooser.withPdfExtension(new File("dir", "Order 12.5")));
    }
}
