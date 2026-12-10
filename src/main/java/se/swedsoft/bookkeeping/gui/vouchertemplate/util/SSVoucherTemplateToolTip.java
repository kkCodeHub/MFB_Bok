package se.swedsoft.bookkeeping.gui.vouchertemplate.util;


import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSVoucherTemplate;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSorter;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableModel;

import javax.swing.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Supplier;


/**
 * Shows the content of a voucher template as a tooltip when hovering over a row in a template table.
 */
public final class SSVoucherTemplateToolTip {

    private static final int DISMISS_DELAY_MS = 15000;

    private SSVoucherTemplateToolTip() {}

    /**
     * Installs the tooltip on a table. The tooltip is visible for 15 seconds, or until the pointer leaves
     * the row. The default tooltip timing is restored when the pointer leaves the table.
     *
     * @param table         the table listing voucher templates; must not be {@code null}
     * @param modelSupplier supplies the current table model, which may be replaced or filtered over time
     */
    public static void install(SSTable table, Supplier<SSTableModel<SSVoucherTemplate>> modelSupplier) {
        ToolTipManager.sharedInstance().registerComponent(table);

        MouseAdapter listener = new MouseAdapter() {
            private int iDefaultDismissDelay = ToolTipManager.sharedInstance().getDismissDelay();

            private boolean iActive;

            @Override
            public void mouseEntered(MouseEvent e) {
                if (!iActive) {
                    iActive = true;
                    iDefaultDismissDelay = ToolTipManager.sharedInstance().getDismissDelay();
                    ToolTipManager.sharedInstance().setDismissDelay(DISMISS_DELAY_MS);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                table.setToolTipText(null);
                restore();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouseEntered(e);
                int viewRow = table.rowAtPoint(e.getPoint());
                SSTableModel<SSVoucherTemplate> model = modelSupplier.get();

                if (viewRow < 0 || model == null) {
                    table.setToolTipText(null);
                    return;
                }
                int modelRow = table.getModel() instanceof SSTableSorter
                        ? ((SSTableSorter) table.getModel()).modelIndex(viewRow) : viewRow;

                table.setToolTipText(modelRow < model.getRowCount() ? build(model.getObject(modelRow)) : null);
            }

            void restore() {
                if (iActive) {
                    iActive = false;
                    ToolTipManager.sharedInstance().setDismissDelay(iDefaultDismissDelay);
                }
            }
        };

        table.addMouseListener(listener);
        table.addMouseMotionListener(listener);
        table.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentHidden(ComponentEvent e) {
                listener.mouseExited(null);
            }
        });
    }

    /**
     * Builds the tooltip html for a template.
     *
     * @param template the template; may be {@code null}
     * @return html text, or {@code null} if the template has no rows
     */
    public static String build(SSVoucherTemplate template) {
        if (template == null || template.getRows().isEmpty()) {
            return null;
        }
        String debet = SSBundle.getBundle().getString("vouchertemplateedit.debet");
        String credit = SSBundle.getBundle().getString("vouchertemplateedit.credit");
        StringBuilder sb = new StringBuilder("<html><b>").append(escape(template.getDescription())).append("</b>");

        for (SSVoucherTemplate.SSVoucherTemplateRow row : template.getRows()) {
            SSAccount account = row.getAccount();

            sb.append("<br>").append(row.getAccountNr());
            if (account != null) {
                sb.append(' ').append(escape(account.getDescription()));
            }
            sb.append(" - ").append(row.getDebet() != null ? debet : credit);
        }
        return sb.append("</html>").toString();
    }

    private static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
