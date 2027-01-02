package se.swedsoft.bookkeeping.gui.voucher.panel;


import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.data.util.SSConfig;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.SSSelectionListener;
import se.swedsoft.bookkeeping.gui.util.components.SSBigDecimalTextField;
import se.swedsoft.bookkeeping.gui.util.components.SSButton;
import se.swedsoft.bookkeeping.gui.util.components.SSTableComboBox;
import se.swedsoft.bookkeeping.gui.util.datechooser.SSDateChooser;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.util.graphics.SSIcon;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.actions.SSDeleteAction;
import se.swedsoft.bookkeeping.gui.util.table.actions.SSTraversalAction;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSBigDecimalCellEditor;
import se.swedsoft.bookkeeping.gui.util.Calculator.SSCalculatorFieldHost;
import se.swedsoft.bookkeeping.gui.util.Calculator.SwingCalculator;
import se.swedsoft.bookkeeping.gui.voucher.util.SSVoucherAccountCellRenderer;
import se.swedsoft.bookkeeping.gui.voucher.util.SSVoucherRowHighlight;
import se.swedsoft.bookkeeping.gui.voucher.util.SSVoucherRowTableModel;
import se.swedsoft.bookkeeping.gui.voucher.util.SSVoucherVerifier;
import se.swedsoft.bookkeeping.gui.vouchertemplate.SSVoucherTemplateFrame;
import se.swedsoft.bookkeeping.gui.vouchertemplate.util.SSVoucherTemplateTableModel;
import se.swedsoft.bookkeeping.gui.vouchertemplate.util.SSVoucherTemplateToolTip;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Date: 2006-feb-03
 * Time: 14:01:30
 */
public class SSVoucherPanel implements TableModelListener, ListSelectionListener {

    private static final Logger LOG = LoggerFactory.getLogger(SSVoucherPanel.class);

    private JPanel iPanel;

    protected SSTable iTable;

    protected JFormattedTextField iNumber;

    protected JComboBox<SeriesOption> iSeries;

    protected SSTableComboBox<SSVoucherTemplate> iDescription;

    protected JCheckBox iStoreAsTemplate;

    private final java.util.Set<String> iUsedTemplateNames = new java.util.LinkedHashSet<>();
    protected SSDateChooser iDate;

    protected JTextField iRegistrationDate;

    private JPanel iPreviousPanel;

    private JTextField iPreviousDescription;

    private JTextField iPreviousDate;

    private JTextField iPreviousSignature;

    protected JButton iMarkRowButton;

    protected JButton iDeleteRowButton;

    protected JFormattedTextField iDebetSum;

    protected JFormattedTextField iCreditSum;

    protected JFormattedTextField iDifference;

    protected JLabel iErrorLabel;

    protected SSButton iOkButton;

    protected SSButton iCancelButton;

    // The current voucher
    protected SSVoucher iVoucher;


    protected SSVoucherRowTableModel iModel;

    protected SSVoucherVerifier iVerifier;

    private JCheckBox iReopenDialog;

    private static final class SeriesOption {
        private final String code;
        private final String label;

        private SeriesOption(String code, String label) {
            this.code = code;
            this.label = label == null ? "" : label;
        }

        @Override
        public String toString() {
            if (label == null || label.trim().isEmpty()) {
                return code;
            }
            return code + "    -  " + label;
        }
    }

    public static boolean iAccountChanged;
    public static boolean iDebetChanged;
    public static boolean iCreditChanged;
    private final Map<SSVoucherRow, List<SSVoucherRow>> iGeneratedRows = new IdentityHashMap<>();
    private SSBigDecimalTextField iSaldo;
    private JTextField textField1;
    private SSBigDecimalTextField SSBigDecimalTextField1;
    private SSButton iAddAccountButton;
    private boolean iDebetCreditCalculatorEnabled;
    private boolean iReversedCorrection;
    private boolean iRowsLocked;

    /**
     *
     * @param iDialog
     */
    public SSVoucherPanel(final SSDialog  iDialog) {
        iVoucher = null;
        iModel = new SSVoucherRowTableModel();
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_ACCOUNT, true);
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_DESCRIPTION, true);
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_DEBET, true);
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_CREDIT, true);
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_PROJECT, true);
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_RESULTUNIT, true);

        iTable.setColorReadOnly(true);
        iTable.setSingleSelect();
        iTable.setColumnSortingEnabled(false);
        iTable.addSelectionListener(this);
        iTable.setFocusable(true);
        iTable.setSelectionForeground(Color.BLACK);

        iModel.setupTable(iTable, true);
        applyAccountCellRenderer();
        applyDebetCreditCellEditor();
        applyRequiredFieldPainter();
        iModel.addTableModelListener(this);

        iMarkRowButton.setIcon(
                SSIcon.getIcon("ICON_MARKVOUCHERROW", SSIcon.IconState.NORMAL));
        iMarkRowButton.setDisabledIcon(
                SSIcon.getIcon("ICON_MARKVOUCHERROW", SSIcon.IconState.DISABLED));
        iMarkRowButton.setRolloverIcon(
                SSIcon.getIcon("ICON_MARKVOUCHERROW", SSIcon.IconState.HIGHLIGHTED));

        iDeleteRowButton.setIcon(
                SSIcon.getIcon("ICON_DELETEVOUCHERROW", SSIcon.IconState.NORMAL));
        iDeleteRowButton.setDisabledIcon(
                SSIcon.getIcon("ICON_DELETEVOUCHERROW", SSIcon.IconState.DISABLED));
        iDeleteRowButton.setRolloverIcon(
                SSIcon.getIcon("ICON_DELETEVOUCHERROW", SSIcon.IconState.HIGHLIGHTED));

        if (iSeries != null) {
            iSeries.addActionListener(e -> {
                if (iVoucher == null || !iSeries.isEnabled()) {
                    return;
                }
                Object selected = iSeries.getSelectedItem();
                if (selected instanceof SeriesOption) {
                    iVoucher.setSeries(((SeriesOption) selected).code);
                    updateNextNumberForSeries();
                }
            });
        }
        populateSeriesOptions();

        iDescription.setModel(SSVoucherTemplateTableModel.getDropDownModel());
        iDescription.setSearchColumns(0);
        iDescription.setAllowCustomValues(true);
        iDescription.setMaxTextLength(SSVoucher.DESCRIPTION_MAX_LENGTH);
        SSVoucherTemplateToolTip.install(iDescription.getTable(), () -> iDescription.getModel());

        if (iSeries != null) {
            iSeries.setPreferredSize(new Dimension(250, iSeries.getPreferredSize().height));
            iSeries.setMinimumSize(new Dimension(250, iSeries.getPreferredSize().height));
            iSeries.setMaximumSize(new Dimension(250, iSeries.getPreferredSize().height));
            iSeries.setFont(iSeries.getFont().deriveFont(Font.BOLD));
        }
        if (iNumber != null) {
            iNumber.setPreferredSize(new Dimension(70, iNumber.getPreferredSize().height));
            iNumber.setMinimumSize(new Dimension(70, iNumber.getPreferredSize().height));
            iNumber.setMaximumSize(new Dimension(70, iNumber.getPreferredSize().height));
            iNumber.setHorizontalAlignment(SwingConstants.RIGHT);
        }
        if (iDate != null) {
            iDate.setPreferredSize(new Dimension(150, iDate.getPreferredSize().height));
            iDate.setMinimumSize(new Dimension(150, iDate.getPreferredSize().height));
            iDate.setMaximumSize(new Dimension(150, iDate.getPreferredSize().height));
        }
        iRegistrationDate.setPreferredSize(new Dimension(150, iRegistrationDate.getPreferredSize().height));
        iRegistrationDate.setMinimumSize(iRegistrationDate.getPreferredSize());
        iRegistrationDate.setMaximumSize(iRegistrationDate.getPreferredSize());

        // Event for selecting a template
        iDescription.addSelectionListener(new SSSelectionListener<>() {
            public void selected(SSVoucherTemplate template) {
                if (template != null) {
                    template.addToVoucher(iVoucher);
                    iUsedTemplateNames.add(template.getDescription());

                    iModel.fireTableDataChanged();

                    iStoreAsTemplate.setEnabled(false);
                    iStoreAsTemplate.setSelected(false);
                }
            }
        });

        if (iDescription != null && iDescription.getComponentCount() > 0) {
            iDescription.getComponent(0).addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        iDescription.cancelCellEditing();
                        SwingUtilities.invokeLater(() -> {

                                iTable.requestFocusInWindow();
                                iTable.changeSelection(0, 0, false, false);

                            });
                    }
                }
            });
        }

        new SSTraversalAction(iTable) {
            @Override
            protected Point doTraversal(Point iPosition) {

                if (iReversedCorrection || iRowsLocked) {
                    // At most the signature can be edited, so continue in the same column
                    if (iPosition.y + 1 >= iModel.getRowCount()) {
                        iOkButton.requestFocus();
                        return null;
                    }
                    return new Point(iPosition.x, iPosition.y + 1);
                }

                if (iPosition.x == 0) {
                    iPosition.x = iPosition.x + 2;
                } else if (iPosition.x < 3) {
                    iPosition.x = iPosition.x + 1;
                } else if (iPosition.x == 3) {
                    SSVoucherRow iVoucherRow = iModel.getObject(iPosition.y);

                    iPosition.y = iPosition.y + 1;
                    iPosition.x = 0;

                    if (iPosition.y == iModel.getRowCount()) {
                        iOkButton.requestFocus();
                        return null;
                    } else {
                        setDifferenceToZero(iVoucherRow);
                    }
                } else {
                    iPosition.y = iPosition.y + 1;
                    iPosition.x = 0;
                }

                return iPosition;
            }
        };

        new SSDeleteAction(iTable) {
            @Override
            protected Point doDelete(Point iPosition) {
                SSVoucherRow iSelected = iModel.getSelectedRow(iTable);

                if (iSelected != null && iModel.allowDeletion(iSelected)) {

                    if (SSQueryDialog.showDialog(SSMainFrame.getInstance(),
                            SSBundle.getBundle(), "voucherframe.deleterow",
                            iSelected.toString())
                            != JOptionPane.YES_OPTION) {
                        return null;
                    }

                    iModel.deleteRow(iSelected);
                }
                return iPosition;
            }
        };

        iTable.addSelectionListener(
                e -> {

                        if (iTable.getSelectedRow() != -1) {
                            SSVoucherRow iRow = iModel.getObject(iTable.getSelectedRow());

                            if (iRow.getAccount() != null) {
                                List<SSVoucher> iVouchers = SSAccountingContext.getVouchers();
                                SSNewAccountingYear iYear = SSAccountingContext.getCurrentYear();
                                BigDecimal iInbalanceSum = iYear.getInBalance(iRow.getAccount());
                                BigDecimal iDebetSum = new BigDecimal(0);
                                BigDecimal iCreditSum = new BigDecimal(0);

                                for (SSVoucher iTempVoucher : iVouchers) {
                                    for (SSVoucherRow iTempRow : iTempVoucher.getRows()) {
                                        if (iTempRow.getAccountNr() != null) {
                                            if (iTempRow.getAccountNr().equals(iRow.getAccountNr())
                                                    && !iTempRow.isCrossed()) {
                                                if (iTempRow.isDebet()) {
                                                    iDebetSum = iDebetSum.add(iTempRow.getDebet());
                                                } else {
                                                    iCreditSum = iCreditSum.add(
                                                            iTempRow.getCredit());
                                                }
                                            }
                                        }
                                    }
                                }
                                BigDecimal iTotalSum = iInbalanceSum.add(
                                        iDebetSum.subtract(iCreditSum));

                                iTotalSum = iTotalSum.setScale(2, RoundingMode.HALF_UP);
                                iSaldo.setValue(iTotalSum);
                            } else {
                                iSaldo.setValue(new BigDecimal(0));
                            }
                        }

                    });

        iDescription.addChangeListener(e -> iVoucher.setDescription(iDescription.getText()));

        iDate.addChangeListener(e -> iVoucher.setLocalDate(iDate.getLocalDate()));

        if (iDate != null && iDate.getEditor() instanceof JSpinner.DateEditor) {
            JSpinner.DateEditor editor = (JSpinner.DateEditor) iDate.getEditor();
            JFormattedTextField textField = editor.getTextField();
            if (textField != null) {
                textField.addKeyListener(new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                            SwingUtilities.invokeLater(() -> {
                                if (iDescription != null && iDescription.getComponentCount() > 0) {
                                    iDescription.getComponent(0).requestFocusInWindow();
                                }
                            });
                        }
                    }
                });
            }
        }

        iAddAccountButton.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_RIGHT) {
                    SwingUtilities.invokeLater(() -> iOkButton.requestFocusInWindow());
                }
            }
        });

        iOkButton.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_RIGHT) {
                    SwingUtilities.invokeLater(() -> iCancelButton.requestFocusInWindow());
                }
            }
        });

        iCancelButton.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_LEFT) {
                    SwingUtilities.invokeLater(() -> iOkButton.requestFocusInWindow());
                }
            }
        });

        iMarkRowButton.addActionListener(e -> {

                SSVoucherRow iSelected = iModel.getSelectedRow(iTable);

                String iSignature = getSignature();

                if (iSignature == null) {
                    return;
                }

                iSelected.setCrossed(iSignature);

                iModel.fireTableDataChanged();

            });

        iDeleteRowButton.addActionListener(
                e -> {

                        SSVoucherRow iSelected = iModel.getSelectedRow(iTable);

                        if (iSelected != null && iModel.allowDeletion(iSelected)) {

                            if (SSQueryDialog.showDialog(SSMainFrame.getInstance(),
                                    SSBundle.getBundle(), "voucherframe.deleterow",
                                    iSelected.toString())
                                    != JOptionPane.YES_OPTION) {
                                return;
                            }

                            iModel.deleteRow(iSelected);
                        }

                    });

        iPreviousPanel.setVisible(false);
        iMarkRowButton.setVisible(false);

        iErrorLabel.setVisible(false);
        iErrorLabel.setForeground(Color.RED);

        iVerifier = new SSVoucherVerifier(iOkButton);
        iVerifier.setOnUpdate(new SSVoucherVerifier.OnUpdate() {
            public void update(boolean valid, String Error) {
                iErrorLabel.setVisible(!valid);
                iErrorLabel.setText(Error);
            }
        });

        iDifference.addPropertyChangeListener(iVerifier);
        iDescription.addPropertyChangeListener(iVerifier);
        iDescription.addChangeListener(iVerifier);

        iReopenDialog.setSelected(
                (Boolean) SSConfig.getInstance().get("reopen_voucher_dialog", true));
        iReopenDialog.addChangeListener(
                e -> {

                        // Keep the choice of the user when the checkbox is locked
                        if (iReopenDialog.isEnabled()) {
                            SSConfig.getInstance().set("reopen_voucher_dialog",
                                    iReopenDialog.isSelected());
                        }

                    });

        iModel.addTableModelListener(
                l -> {


                        boolean iAccount = iAccountChanged;
                        boolean iDebet = iDebetChanged;
                        boolean iCredit = iCreditChanged;

                        if (!iAccount && !iDebet && !iCredit) {
                            return;
                        }
                        iAccountChanged = false;
                        iDebetChanged = false;
                        iCreditChanged = false;

                        int iRow = l.getFirstRow();

                        if (iRow < 0 || iRow >= iModel.getRowCount()) {
                            return;
                        }
                        SSVoucherRow iVoucherRow = iModel.getObject(iRow);
                        SSAutoDist iAutoDist = getAutoDistForAccount(iVoucherRow);

                        if (iAutoDist == null) {
                            return;
                        }
                        // Deferred so that SSEditableTableModel.setValueAt has finished adding the edited row
                        SwingUtilities.invokeLater(() -> {
                            if (iAccount) {
                                BigDecimal iPreset = iAutoDist.getAmount();

                                if (iPreset != null && iPreset.signum() != 0 && askAutoDist()) {
                                    doAutoDistributionForAmount(iAutoDist, iVoucherRow);
                                }
                            } else {
                                BigDecimal iValue = iDebet ? iVoucherRow.getDebet() : iVoucherRow.getCredit();

                                if (iValue != null && iValue.signum() != 0 && askAutoDist()) {
                                    doAutoDistributionForRows(iAutoDist, iVoucherRow, iValue.abs());
                                }
                            }
                        });

                    });

    }

    /**
     *
     */
    public boolean doReopen() {
        return iReopenDialog.isSelected();
    }

    private boolean askAutoDist() {
        return SSQueryDialog.showDialog(SSMainFrame.getInstance(), SSBundle.getBundle(),
                "voucherframe.doautodist") == JOptionPane.YES_OPTION;
    }

    private SSAutoDist getAutoDistForAccount(SSVoucherRow iVoucherRow) {
        if (iVoucherRow.getAccountNr() != null) {
            for (SSAutoDist iAutoDist : SSAccountingContext.getAutoDists()) {
                if (iVoucherRow.getAccountNr().equals(iAutoDist.getNumber())) {
                    return iAutoDist;
                }
            }
        }
        return null;
    }

    private void doAutoDistributionForAmount(SSAutoDist iAutoDist, SSVoucherRow iRow) {
        BigDecimal iAmount = iAutoDist.getAmount();

        if (iAmount.signum() < 0) {
            iRow.setCredit(iAmount.negate());
            iRow.setDebet(null);
        } else {
            iRow.setDebet(iAmount);
            iRow.setCredit(null);
        }
        doAutoDistributionForRows(iAutoDist, iRow, iAmount.abs());
    }

    /**
     * Replaces the rows previously generated for the given row with new rows calculated from the autodist.
     */
    private void doAutoDistributionForRows(SSAutoDist iAutoDist, SSVoucherRow iMainRow, BigDecimal iValue) {
        List<SSVoucherRow> iOld = iGeneratedRows.remove(iMainRow);

        if (iOld != null) {
            iModel.getObjects().removeIf(r -> iOld.stream().anyMatch(o -> o == r));
        }
        List<SSVoucherRow> iNew = new ArrayList<>();

        for (SSAutoDistRow iAutoDistRow : iAutoDist.getRows()) {
            BigDecimal iDebet = null;
            BigDecimal iCredit = null;
            BigDecimal iPercent = iAutoDistRow.getPercentage();

            if (iPercent != null && iPercent.signum() != 0) {
                BigDecimal iPart = iPercent.abs().multiply(iValue).divide(new BigDecimal(100), 2,
                        RoundingMode.HALF_UP);

                if (iPercent.signum() > 0) {
                    iDebet = iPart;
                } else {
                    iCredit = iPart;
                }
            } else if (iAutoDistRow.getDebet() != null && iAutoDistRow.getDebet().signum() != 0) {
                iDebet = iAutoDistRow.getDebet();
            } else if (iAutoDistRow.getCredit() != null && iAutoDistRow.getCredit().signum() != 0) {
                iCredit = iAutoDistRow.getCredit();
            }
            SSVoucherRow iGeneratedRow = new SSVoucherRow(iAutoDistRow.getAccount(), iDebet, iCredit,
                    iAutoDistRow.getProject(), iAutoDistRow.getResultUnit());

            // When editing an already registered voucher, rows generated by the
            // automatic distribution are new to the voucher just like the main
            // row, and must therefore be marked as added so a signature is
            // required before the voucher can be registered again.
            if (iModel.isEditingExistingVoucher()) {
                iGeneratedRow.setAdded(null);
            }
            iNew.add(iGeneratedRow);
        }
        iModel.getObjects().addAll(iNew);
        iGeneratedRows.put(iMainRow, iNew);
        iModel.fireTableDataChanged();
    }

    /**
     *
     * @param pVoucher
     * @param iEditing
     * @param repop
     */
    private void populateSeriesOptions() {
        Set<String> seriesCodes = new LinkedHashSet<>();
        Map<String, String> eventNamesBySeries = new LinkedHashMap<>();
        SSNewAccountingYear currentYear = SSAccountingContext.getCurrentYear();
        if (currentYear != null && currentYear.getId() != null) {
            try {
                for (Map<String, Object> mapping :
                        Repositories.yearVoucherEventSeriesMaps().findActiveByYearOrderedById(currentYear.getId())) {
                    Object seriesValue = mapping.get("series_code");
                    if (seriesValue != null) {
                        String seriesCode = String.valueOf(seriesValue).trim().toUpperCase();
                        if (!seriesCode.isEmpty()) {
                            seriesCodes.add(seriesCode);
                            Object displayName = mapping.getOrDefault("display_event_name",
                                    mapping.getOrDefault("event_name", ""));
                            if (displayName != null) {
                                eventNamesBySeries.put(seriesCode, String.valueOf(displayName).trim());
                            }
                        }
                    }
                }
            } catch (SQLException e) {
                seriesCodes.clear();
            }
        }
        if (seriesCodes.isEmpty()) {
            for (char code = 'A'; code <= 'Z'; code++) {
                seriesCodes.add(String.valueOf(code));
            }
        }

        DefaultComboBoxModel<SeriesOption> model = new DefaultComboBoxModel<>();
        for (String seriesCode : seriesCodes) {
            model.addElement(new SeriesOption(seriesCode, eventNamesBySeries.get(seriesCode)));
        }
        iSeries.setModel(model);
    }

    /**
     * Adds the series if it is no longer active, so that a correction voucher keeps the series of the original.
     */
    private void addSeriesIfMissing(String seriesCode) {
        for (int index = 0; index < iSeries.getItemCount(); index++) {
            if (iSeries.getItemAt(index).code.equalsIgnoreCase(seriesCode)) {
                return;
            }
        }
        iSeries.addItem(new SeriesOption(seriesCode, null));
    }

    private void selectSeries(String seriesCode) {
        if (seriesCode == null || seriesCode.isEmpty()) {
            seriesCode = "A";
        }
        for (int index = 0; index < iSeries.getItemCount(); index++) {
            SeriesOption item = iSeries.getItemAt(index);
            if (item != null && item.code.equalsIgnoreCase(seriesCode)) {
                iSeries.setSelectedIndex(index);
                return;
            }
        }
        if (iSeries.getItemCount() > 0) {
            iSeries.setSelectedIndex(0);
        }
    }

    private void updateNextNumberForSeries() {
        if (iVoucher == null || iSeries.getSelectedItem() == null) {
            return;
        }
        SSNewAccountingYear currentYear = SSAccountingContext.getCurrentYear();
        if (currentYear == null || currentYear.getId() == null) {
            return;
        }
        SeriesOption selected = (SeriesOption) iSeries.getSelectedItem();
        String seriesCode = selected != null ? selected.code : "A";
        try {
            Integer lastNumber = Repositories.voucherSeriesCounters()
                    .findByYearAndSeries(currentYear.getId(), seriesCode)
                    .map(row -> ((Number) row.get("last_number")).intValue())
                    .orElse(0);
            iNumber.setValue(lastNumber + 1);
        } catch (SQLException e) {
            iNumber.setValue(1);
        }
    }

    /**
     * Shows a new empty voucher, with the choice to store it as a template cleared and available.
     */
    public void setNewVoucher() {
        setVoucher(new SSVoucher(), false, false);
        iStoreAsTemplate.setEnabled(true);
    }

    /**
     * Shows the previous description and date of a voucher and who changed them. The fields are empty if they have not
     * been changed. For a correction voucher the values are those of the voucher it corrects. The choice to store the
     * voucher as a template and the button that deletes a row are hidden.
     *
     * @param pVoucher the voucher as it is stored, or a new correction voucher
     */
    private void showPreviousValues(SSVoucher pVoucher) {
        LocalDate iDateBefore = pVoucher.getPreviousLocalDate();

        iPreviousDescription.setText(pVoucher.getPreviousDescription());
        iPreviousDescription.setCaretPosition(0);
        // The field is too narrow for the longest descriptions
        iPreviousDescription.setToolTipText(pVoucher.getPreviousDescription());
        iPreviousDate.setText(iDateBefore == null ? "" : iDateBefore.toString());
        iPreviousSignature.setText(pVoucher.getEditedSignature());

        iPreviousPanel.setVisible(true);
        iStoreAsTemplate.setVisible(false);
        iDeleteRowButton.setVisible(false);
    }

    /**
     * Shows a new correction voucher that is a reversed copy of the voucher it corrects. Everything except the
     * signature of the rows is locked. Must be called at most once.
     *
     * @param pVoucher the correction voucher
     */
    public void setReversedCorrection(SSVoucher pVoucher) {
        iReversedCorrection = true;
        iVerifier.setReversedCorrection(true);

        iModel.setReadOnlyMode(true);
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_EDITED_DATE, true);
        iModel.addColumn(SSVoucherRowTableModel.COLUMN_EDITED_SIGNATURE, true);
        // Store a signature being typed when the user goes directly to the OK button
        iTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);

        setVoucher(pVoucher, false, false);
        showPreviousValues(pVoucher);

        lockDescriptionAndDate();
        iStoreAsTemplate.setEnabled(false);
        iAddAccountButton.setEnabled(false);
        iDeleteRowButton.setEnabled(false);
    }

    /**
     * Shows a registered voucher where only the description and date can be changed, starting from those that apply
     * now. The panel works on a copy, so the given voucher is not changed. Must be called at most once.
     *
     * @param pVoucher the registered voucher
     */
    public void setDescriptionAndDateEditing(SSVoucher pVoucher) {
        SSVoucher iChanged = new SSVoucher(pVoucher);
        iChanged.setDescription(pVoucher.getCurrentDescription());
        iChanged.setLocalDate(pVoucher.getCurrentLocalDate());
        // Otherwise an earlier change would hide the new values
        iChanged.setEditedDescription(null);
        iChanged.setEditedLocalDate(null);

        lockRows();
        setVoucher(iChanged, true, false);
        iRegistrationDate.setText(formatRegistrationDate(SSDateUtil.now()));

        iDescription.setTextOnly();
        iDescription.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                descriptionChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                descriptionChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                descriptionChanged();
            }
        });

        iDate.addChangeListener(iVerifier);
        // A typed date is not stored until the field loses focus, which requires that the OK button is enabled
        JFormattedTextField iDateField = getDateField();
        String iOriginalDate = iDateField.getText();
        iDateField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (!iOriginalDate.equals(iDateField.getText())) {
                    iVerifier.setChanged();
                }
            }
        });

        iVerifier.setOriginal(pVoucher);
        iVerifier.update();
    }

    /**
     * Shows a registered voucher with the description and date that apply now, without letting anything be changed.
     * An unchanged voucher is shown with the same fields and columns as a new one. For a changed voucher the previous
     * values and the edited columns of the rows are shown too. Must be called at most once.
     *
     * @param pVoucher the registered voucher
     */
    public void setReadOnlyVoucher(SSVoucher pVoucher) {
        boolean iChanged = pVoucher.isEdited() || pVoucher.hasEditedDescriptionAndDate();
        SSVoucher iShown = new SSVoucher(pVoucher);
        iShown.setDescription(pVoucher.getCurrentDescription());
        iShown.setLocalDate(pVoucher.getCurrentLocalDate());
        if (pVoucher.hasEditedDescriptionAndDate()) {
            iShown.setRDate(pVoucher.getEditedRDate());
        }

        iVerifier.setReadOnly(true);
        lockRows();
        // The edited columns are only added when the voucher is not repopulated
        setVoucher(iShown, true, !iChanged);
        if (iChanged) {
            showPreviousValues(pVoucher);
        }
        lockDescriptionAndDate();
    }

    /**
     * Stores a date that is typed but not yet confirmed. The last valid date is kept if the text is not a date.
     */
    public void commitDate() {
        try {
            getDateField().commitEdit();
        } catch (ParseException e) {
            LOG.debug("The typed date is not valid", e);
        }
    }

    private JFormattedTextField getDateField() {
        return ((JSpinner.DateEditor) iDate.getEditor()).getTextField();
    }

    private void descriptionChanged() {
        iVoucher.setDescription(iDescription.getText());
        iVerifier.update();
    }

    private void lockDescriptionAndDate() {
        iDescription.setEnabled(false);
        // The delete key clears the text even when the field is not editable
        iDescription.getComponent(0).setFocusable(false);
        iDate.setEnabled(false);
    }

    private void lockRows() {
        iRowsLocked = true;
        iModel.setReadOnlyMode(true);
        iStoreAsTemplate.setEnabled(false);
        iAddAccountButton.setEnabled(false);
        iMarkRowButton.setEnabled(false);
        iDeleteRowButton.setEnabled(false);
        iReopenDialog.setEnabled(false);
    }

    public void setVoucher(SSVoucher pVoucher, boolean iEditing, boolean repop) {
        iVoucher = pVoucher;

        if (iEditing) {
            if (!repop) {
                iModel.addColumn(SSVoucherRowTableModel.COLUMN_EDITED_DATE, true);
                iModel.addColumn(SSVoucherRowTableModel.COLUMN_EDITED_SIGNATURE, !iRowsLocked);
            }
        } else if (!iReversedCorrection) {
            iModel.removeColumn(SSVoucherRowTableModel.COLUMN_EDITED_DATE);
            iModel.removeColumn(SSVoucherRowTableModel.COLUMN_EDITED_SIGNATURE);
        }

        iModel.setObjects(iVoucher.getRows(), iEditing);
        iModel.setupTable(iTable, true);
        applyAccountCellRenderer();
        applyDebetCreditCellEditor();
        applyRequiredFieldPainter();

        populateSeriesOptions();
        if (iReversedCorrection || iRowsLocked) {
            addSeriesIfMissing(pVoucher.getSeries());
        }
        iSeries.setEnabled(!iEditing && !iReversedCorrection);
        if (iEditing) {
            selectSeries(pVoucher.getSeries());
            iNumber.setValue(pVoucher.getNumber());
        } else {
            selectSeries(pVoucher.getSeries());
            if (iSeries.getSelectedItem() instanceof SeriesOption) {
                iVoucher.setSeries(((SeriesOption) iSeries.getSelectedItem()).code);
            }
            updateNextNumberForSeries();
        }

        iDescription.setText(pVoucher.getDescription());
        iDate.setLocalDate(pVoucher.getLocalDate());
        // A new voucher gets its registration timestamp when it is saved
        iRegistrationDate.setText(formatRegistrationDate(iEditing ? pVoucher.getRDate() : SSDateUtil.now()));
        iStoreAsTemplate.setSelected(false);

        iVerifier.setVoucher(iVoucher);
        iVerifier.update();

        if (iEditing) {
            iReopenDialog.setSelected(false);
        }
    }

    private static String formatRegistrationDate(LocalDateTime registered) {
        return registered == null ? "" : DateTimeFormatter.ISO_LOCAL_DATE.format(registered);
    }

    /**
     * Sets the date of all templates used in the registered voucher and forgets them.
     * Call once the voucher has been saved.
     */
    public void markUsedTemplates() {
        if (iUsedTemplateNames.isEmpty()) {
            return;
        }
        SSAccountingContext.markVoucherTemplatesUsed(new java.util.ArrayList<>(iUsedTemplateNames));
        iUsedTemplateNames.clear();
        updateVoucherTemplates();
        SSVoucherTemplateFrame.fireTableDataChanged();
    }

    /**
     *
     */
    public SSVoucher getVoucher() {
        return iVoucher;
    }

    /**
     *
     */
    public boolean isValid() {
        return iVerifier.isValid();
    }

    /**
     *
     * @return The panel
     */
    public JPanel getPanel() {
        return iPanel;
    }

    /**
     *
     * @param e
     */
    public void addOkAction(ActionListener e) {
        iOkButton.addActionListener(e);
    }

    /**
     *
     * @param e
     */
    public void addCancelAction(ActionListener e) {
        iCancelButton.addActionListener(e);
    }

    public void addAddAccountAction(ActionListener e) {
        iAddAccountButton.addActionListener(e);
    }

    /**
     *
     * @param aFlag
     */
    public void setMarkRowButtonVisible(boolean aFlag) {
        iMarkRowButton.setVisible(aFlag);

    }

    /**
     *
     * @param aFlag
     */
    public void setDeleteRowButtonVisible(boolean aFlag) {
        iDeleteRowButton.setVisible(aFlag);
    }

    /**
     *
     */
    public boolean isStoreAsTemplate() {
        return iStoreAsTemplate.isSelected();
    }

    public SSDateChooser getDate() {
        return iDate;
    }

    /**
     *
     * @param iVoucherRow
     */
    private void setDifferenceToZero(SSVoucherRow iVoucherRow) {
        BigDecimal iDebet = iVoucherRow.getDebet();
        BigDecimal iCredit = iVoucherRow.getCredit();

        if ((iDebet == null || iDebet.equals(new BigDecimal(0)))
                && (iCredit == null || iCredit.equals(new BigDecimal(0)))) {
            BigDecimal iDifference = getDifference();

            if (iDifference.signum() < 0) {
                iVoucherRow.setDebet(iDifference.abs());
                iVoucherRow.setCredit(null);
            } else {
                iVoucherRow.setCredit(iDifference.abs());
                iVoucherRow.setDebet(null);
            }
        }
        iModel.fireTableDataChanged();
    }

    /**
     *
     * @return The debet - credit
     */
    private BigDecimal getDifference() {
        if (iVoucher != null) {
            return SSVoucherMath.getDebetMinusCreditSum(iVoucher);
        } else {
            return new BigDecimal(0);
        }
    }


    /**
     *
     * @return The signature
     */
    public String getSignature() {
        return JOptionPane.showInputDialog(iPanel,
                SSBundle.getBundle().getString("voucherframe.markvoucherrow.message"),
                SSBundle.getBundle().getString("voucherframe.markvoucherrow.title"),
                JOptionPane.QUESTION_MESSAGE);
    }


    public void tableChanged(TableModelEvent e) {
        if (iVoucher == null) {
            return;
        }

        iVerifier.update();

        BigDecimal debetSum = SSVoucherMath.getDebetSum(iVoucher);
        BigDecimal creditSum = SSVoucherMath.getCreditSum(iVoucher);
        BigDecimal difference = debetSum.subtract(creditSum);

        iDebetSum.setValue(debetSum);
        iCreditSum.setValue(creditSum);
        iDifference.setValue(difference);

        iDifference.setForeground(
                difference.setScale(2, RoundingMode.HALF_UP).signum() == 0
                        ? Color.BLACK
                        : Color.RED);

        if (iTable.getSelectedColumn() == 0) {
            iTable.setColumnSelectionInterval(2, 2);
        }

    }

    /**
     *
     * @param e
     */
    public void valueChanged(ListSelectionEvent e) {
        SSVoucherRow iSelected = iModel.getSelectedRow(iTable);

        if (iSelected == null || iRowsLocked) {
            iMarkRowButton.setEnabled(false);
            iDeleteRowButton.setEnabled(false);

            return;
        }

        boolean allowDeletion = iModel.allowDeletion(iSelected);
        boolean allowMarking = iModel.allowMarking(iSelected);

        iMarkRowButton.setEnabled(allowMarking);
        iDeleteRowButton.setEnabled(allowDeletion);

    }

    public void updateAccounts() {
        iModel.setupTable(iTable);
        applyAccountCellRenderer();
        applyDebetCreditCellEditor();
        updateVoucherTemplates();
    }

    public void setDebetCreditCalculatorEnabled(boolean enabled) {
        iDebetCreditCalculatorEnabled = enabled;
        applyDebetCreditCellEditor();
    }

    /**
     * Registers a bold-aware account renderer for the "Konto" column,
     * used only in the voucher row table so that accounts with a connected
     * automatic distribution (SSAutoDist) are shown in bold.
     */
    private void applyAccountCellRenderer() {
        iTable.setDefaultRenderer(SSAccount.class, new SSVoucherAccountCellRenderer());
    }

    /** Light gray used to highlight a Project/Result unit cell whose account requires it but it is missing. */
    private static final Color REQUIRED_FIELD_MISSING_COLOR = new Color(255, 80, 80);

    /**
     * Registers a {@link SSTable.SSCustomPainter} that grays out the Project/Result unit
     * cell of a row whose account requires that field but it has not been set. The
     * highlight is only shown when the cell is not selected.
     */
    private void applyRequiredFieldPainter() {
        // iModel.setupTable(iTable, true) installs its own SSCustomPainter (for crossed/added
        // rows). Chain to it instead of replacing it, so both behaviors are preserved - this
        // painter must therefore be (re-)applied every time setupTable(iTable, true) is called.
        SSTable.SSCustomPainter iExistingPainter = iTable.getCustomPainter();

        iTable.setCustomPainter((iPaintedTable, iComponent, iRow, iCol, iSelected, iEditable) -> {
            if (iExistingPainter != null) {
                iExistingPainter.update(iPaintedTable, iComponent, iRow, iCol, iSelected, iEditable);
            }

            if (iSelected || iVoucher == null || iReversedCorrection || iRowsLocked) {
                return;
            }

            int iModelRow = iPaintedTable.convertRowIndexToModel(iRow);
            int iModelCol = iPaintedTable.convertColumnIndexToModel(iCol);

            if (iModelRow < 0 || iModelRow >= iModel.getRowCount()) {
                return;
            }

            Class<?> iColumnClass = iModel.getColumnClass(iModelCol);
            SSVoucherRow iVoucherRow = iModel.getObject(iModelRow);

            boolean iMissing = (iColumnClass == SSNewProject.class && SSVoucherRowHighlight.isProjectMissing(iVoucherRow))
                    || (iColumnClass == SSNewResultUnit.class && SSVoucherRowHighlight.isResultUnitMissing(iVoucherRow));

            if (iMissing) {
                iComponent.setBackground(REQUIRED_FIELD_MISSING_COLOR);
            }
        });
    }

    private void applyDebetCreditCellEditor() {
        if (iTable == null || iTable.getColumnModel() == null || iTable.getColumnModel().getColumnCount() <= 2) {
            return;
        }
        SSBigDecimalCellEditor debiteditor = new SSBigDecimalCellEditor(2);
        if (iDebetCreditCalculatorEnabled) {
            SSCalculatorFieldHost.attachToEditor(debiteditor, iPanel);
        } else {
            debiteditor.setToolTipText(null);
        }
        iTable.getColumnModel().getColumn(2).setCellEditor(debiteditor);

        if (iTable.getColumnModel().getColumnCount() > 3) {
            SSBigDecimalCellEditor creditEditor = new SSBigDecimalCellEditor(2);
            if (iDebetCreditCalculatorEnabled) {
                SSCalculatorFieldHost.attachToEditor(creditEditor, iPanel);
            }
            iTable.getColumnModel().getColumn(3).setCellEditor(creditEditor);
        }
    }
    /**
     * Refreshes the voucher template dropdown from the database.
     */
    public void updateVoucherTemplates() {
        iDescription.setModel(SSVoucherTemplateTableModel.getDropDownModel());
        iDescription.setSearchColumns(0);
        iDescription.setAllowCustomValues(true);
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.gui.voucher.panel.SSVoucherPanel");
        sb.append("{iAddAccountButton=").append(iAddAccountButton);
        sb.append(", iCancelButton=").append(iCancelButton);
        sb.append(", iCreditSum=").append(iCreditSum);
        sb.append(", iDate=").append(iDate);
        sb.append(", iDebetSum=").append(iDebetSum);
        sb.append(", iDeleteRowButton=").append(iDeleteRowButton);
        sb.append(", iDescription=").append(iDescription);
        sb.append(", iDifference=").append(iDifference);
        sb.append(", iErrorLabel=").append(iErrorLabel);
        sb.append(", iMarkRowButton=").append(iMarkRowButton);
        sb.append(", iModel=").append(iModel);
        sb.append(", iNumber=").append(iNumber);
        sb.append(", iOkButton=").append(iOkButton);
        sb.append(", iPanel=").append(iPanel);
        sb.append(", iRegistrationDate=").append(iRegistrationDate);
        sb.append(", iReopenDialog=").append(iReopenDialog);
        sb.append(", iSaldo=").append(iSaldo);
        sb.append(", iStoreAsTemplate=").append(iStoreAsTemplate);
        sb.append(", iTable=").append(iTable);
        sb.append(", iVerifier=").append(iVerifier);
        sb.append(", iVoucher=").append(iVoucher);
        sb.append(", SSBigDecimalTextField1=").append(SSBigDecimalTextField1);
        sb.append(", textField1=").append(textField1);
        sb.append('}');
        return sb.toString();
    }
}
