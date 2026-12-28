package se.swedsoft.bookkeeping.gui.util.components;

import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSVoucherTemplate;

import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.DefaultEditorKit;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link SSTableComboBox}.
 */
class SSTableComboBoxTest {

    @Test
    void textOnlyTurnsOffDropdownAndItsKeys() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SSTableComboBox<SSVoucherTemplate> comboBox = new SSTableComboBox<>();
            comboBox.setTextOnly();
            comboBox.setEnabled(true);
            comboBox.setText("abc");

            JTextField textField = (JTextField) comboBox.getComponent(0);
            assertThat(comboBox.getComponent(1).isEnabled()).isFalse();
            assertThat(textField.isEditable()).isTrue();
            assertThat(textField.getInputMap().get(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0)))
                    .isEqualTo(DefaultEditorKit.deleteNextCharAction);
            assertThat(textField.getInputMap().get(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)))
                    .isNotEqualTo("SELECT_ROW_AND_CLOSE_DROP_DOWN");
            assertThat(textField.getInputMap().get(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0))).isNull();

            // Would try to show the dropdown, which fails since the component is not visible
            KeyEvent typed = new KeyEvent(textField, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_A, 'a');
            for (KeyListener listener : textField.getKeyListeners()) {
                listener.keyReleased(typed);
            }
            assertThat(comboBox.getText()).isEqualTo("abc");
        });
    }

    @Test
    void textIsShortenedToMaxLength() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SSTableComboBox<SSVoucherTemplate> comboBox = new SSTableComboBox<>();
            comboBox.setAllowCustomValues(true);
            comboBox.setMaxTextLength(5);

            comboBox.setText("abc");
            assertThat(comboBox.getText()).isEqualTo("abc");

            // Replaces the previous text, as when a template is selected
            comboBox.setText("1234567");
            assertThat(comboBox.getText()).isEqualTo("12345");

            JTextField textField = (JTextField) comboBox.getComponent(0);
            textField.select(1, 3);
            textField.replaceSelection("abcd");
            assertThat(comboBox.getText()).isEqualTo("1ab45");

            comboBox.setText(null);
            assertThat(comboBox.getText()).isEmpty();
        });
    }
}
