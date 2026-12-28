package se.swedsoft.bookkeeping.gui.voucher.dialogs;

import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSVoucher;

import javax.swing.JCheckBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Tests for {@link SSCopyReversedVoucherDialog}.
 */
class SSCopyReversedVoucherDialogTest {

    @Test
    void reversedAmountsCanBeChosenForUneditedVoucher() throws Exception {
        SSCopyReversedVoucherDialog dialog = createDialog(false);

        assertThat(getField(dialog, "iCopyReverse", JCheckBox.class).isEnabled()).isTrue();
        assertThat(getField(dialog, "iVerificationName", JTextField.class).getText()).isEqualTo("Original");
    }

    @Test
    void reversedAmountsAreForcedForEditedVoucher() throws Exception {
        SSCopyReversedVoucherDialog dialog = createDialog(true);

        assertThat(dialog.getCopyInverse()).isTrue();
        assertThat(getField(dialog, "iCopyReverse", JCheckBox.class).isEnabled()).isFalse();
        assertThat(getField(dialog, "iVerificationName", JTextField.class).getText()).isEqualTo("Edited");
    }

    private static SSCopyReversedVoucherDialog createDialog(boolean edited) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        SSVoucher voucher = new SSVoucher(1, true);
        voucher.setDescription("Original");
        voucher.setEditedDescription("Edited");
        voucher.setEdited(edited);

        SSCopyReversedVoucherDialog[] holder = new SSCopyReversedVoucherDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSCopyReversedVoucherDialog(null);
            holder[0].setVoucher(voucher);
        });
        return holder[0];
    }

    private static <T> T getField(Object target, String fieldName, Class<T> type) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }
}
