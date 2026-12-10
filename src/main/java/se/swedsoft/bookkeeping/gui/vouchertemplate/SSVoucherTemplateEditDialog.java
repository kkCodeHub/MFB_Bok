package se.swedsoft.bookkeeping.gui.vouchertemplate;


import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSVoucherTemplate;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;


/**
 * Dialog for editing the name and the account numbers of a voucher template.
 * Whether a row is debit or credit can not be changed.
 */
public class SSVoucherTemplateEditDialog extends SSDialog {

    private final SSMainFrame iMainFrame;

    private final String iOldName;

    private final JTextField iNameField;

    private final JTable iTable;

    private final RowModel iModel;

    private boolean iSaved;

    /**
     * Creates the dialog.
     *
     * @param mainFrame the owner frame
     * @param template  the template to edit; it is not modified until Save is pressed
     */
    public SSVoucherTemplateEditDialog(SSMainFrame mainFrame, SSVoucherTemplate template) {
        super(mainFrame, SSBundle.getBundle().getString("vouchertemplateedit.title"));
        iMainFrame = mainFrame;
        iOldName = template.getDescription();

        iNameField = new JTextField(iOldName, 30);
        iModel = new RowModel(template);
        iTable = new JTable(iModel);
        iTable.setRowHeight(18);

        JPanel namePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        namePanel.add(new JLabel(SSBundle.getBundle().getString("vouchertemplateedit.name")));
        namePanel.add(iNameField);

        JButton saveButton = new JButton(SSBundle.getBundle().getString("vouchertemplateedit.savebutton"));
        saveButton.addActionListener(e -> save(template));
        JButton cancelButton = new JButton(SSBundle.getBundle().getString("vouchertemplateedit.cancelbutton"));
        cancelButton.addActionListener(e -> closeDialog(JOptionPane.CANCEL_OPTION));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);

        JPanel content = new JPanel(new BorderLayout(4, 4));
        content.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        content.add(namePanel, BorderLayout.NORTH);
        content.add(new JScrollPane(iTable), BorderLayout.CENTER);
        content.add(buttonPanel, BorderLayout.SOUTH);
        setPanel(content);
        resizeLayout();
        getRootPane().setDefaultButton(saveButton);
        setLocationRelativeTo(mainFrame);
    }

    private void resizeLayout() {
        TableColumnModel columns = iTable.getColumnModel();
        int accountWidth = columns.getColumn(0).getWidth();
        int nameWidth = columns.getColumn(1).getWidth();
        int typeWidth = columns.getColumn(2).getWidth();
        int newAccountWidth = accountWidth / 2;
        int newTypeWidth = typeWidth / 2;
        int newNameWidth = nameWidth + (accountWidth - newAccountWidth) + (typeWidth - newTypeWidth);

        columns.getColumn(0).setPreferredWidth(newAccountWidth);
        columns.getColumn(1).setPreferredWidth(newNameWidth);
        columns.getColumn(2).setPreferredWidth(newTypeWidth);
        columns.getColumn(0).setWidth(newAccountWidth);
        columns.getColumn(1).setWidth(newNameWidth);
        columns.getColumn(2).setWidth(newTypeWidth);

        setSize(getWidth(), getHeight() / 2);
        validate();
    }

    /**
     * Shows the dialog modally.
     *
     * @return {@code true} if the template was saved
     */
    public boolean showEditDialog() {
        showDialog();
        return iSaved;
    }

    private void save(SSVoucherTemplate template) {
        if (iTable.isEditing()) {
            iTable.getCellEditor().stopCellEditing();
        }

        String name = iNameField.getText().trim();
        if (name.isEmpty()) {
            showError("vouchertemplateedit.noname");
            return;
        }
        if (iModel.hasInvalidAccount()) {
            showError("vouchertemplateedit.invalidaccount");
            return;
        }

        SSVoucherTemplate edited = new SSVoucherTemplate();
        edited.setDescription(name);
        List<SSVoucherTemplate.SSVoucherTemplateRow> rows = new ArrayList<>();
        for (SSVoucherTemplate.SSVoucherTemplateRow original : template.getRows()) {
            SSVoucherTemplate.SSVoucherTemplateRow row = new SSVoucherTemplate.SSVoucherTemplateRow();
            row.setAccountNr(iModel.getAccountNr(original));
            row.setDebet(original.getDebet());
            row.setCredit(original.getCredit());
            rows.add(row);
        }
        edited.setRows(rows);

        if (!SSAccountingContext.updateVoucherTemplate(iOldName, edited)) {
            showError("vouchertemplateedit.saveerror");
            return;
        }
        iSaved = true;
        closeDialog(JOptionPane.OK_OPTION);
    }

    private void showError(String key) {
        SSErrorDialog.showDialog(iMainFrame, getTitle(), SSBundle.getBundle().getString(key));
    }

    private static final class RowModel extends AbstractTableModel {

        private final List<SSVoucherTemplate.SSVoucherTemplateRow> iRows;

        private final List<Integer> iAccountNumbers = new ArrayList<>();

        private final List<SSAccount> iAccounts = SSAccountingContext.getAccounts();

        RowModel(SSVoucherTemplate template) {
            iRows = template.getRows();
            for (SSVoucherTemplate.SSVoucherTemplateRow row : iRows) {
                iAccountNumbers.add(row.getAccountNr());
            }
        }

        Integer getAccountNr(SSVoucherTemplate.SSVoucherTemplateRow row) {
            return iAccountNumbers.get(iRows.indexOf(row));
        }

        boolean hasInvalidAccount() {
            for (Integer nr : iAccountNumbers) {
                if (!exists(nr)) {
                    return true;
                }
            }
            return false;
        }

        private boolean exists(Integer nr) {
            if (nr == null) {
                return false;
            }
            for (SSAccount account : iAccounts) {
                if (nr.equals(account.getNumber())) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public int getRowCount() {
            return iRows.size();
        }

        @Override
        public int getColumnCount() {
            return 3;
        }

        @Override
        public String getColumnName(int column) {
            switch (column) {
            case 0:
                return SSBundle.getBundle().getString("vouchertemplateedit.account");
            case 1:
                return SSBundle.getBundle().getString("vouchertemplateedit.accountname");
            default:
                return SSBundle.getBundle().getString("vouchertemplateedit.type");
            }
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Integer nr = iAccountNumbers.get(rowIndex);
            switch (columnIndex) {
            case 0:
                return nr;
            case 1:
                for (SSAccount account : iAccounts) {
                    if (nr != null && nr.equals(account.getNumber())) {
                        return account.getDescription();
                    }
                }
                return "";
            default:
                return SSBundle.getBundle().getString(iRows.get(rowIndex).getDebet() != null
                        ? "vouchertemplateedit.debet" : "vouchertemplateedit.credit");
            }
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0;
        }

        @Override
        public void setValueAt(Object value, int rowIndex, int columnIndex) {
            if (columnIndex != 0) {
                return;
            }
            try {
                iAccountNumbers.set(rowIndex, Integer.valueOf(value.toString().trim()));
            } catch (NumberFormatException e) {
                iAccountNumbers.set(rowIndex, null);
            }
            fireTableRowsUpdated(rowIndex, rowIndex);
        }
    }
}
