package se.swedsoft.bookkeeping.gui.autodist.util;


import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSAutoDist;
import se.swedsoft.bookkeeping.data.SSAutoDistRow;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.table.SSTable;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSorter;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableModel;

import javax.swing.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Supplier;


/**
 * Shows the content of an auto distribution as a tooltip when hovering over a row in the
 * auto distribution table. The tooltip contains the base account (with description from the
 * chart of accounts) and its amount, followed by all included accounts with their descriptions
 * and the value from whichever column (percentage, debet or credit) is set.
 */
public final class SSAutoDistToolTip {

    private static final int DISMISS_DELAY_MS = 15000;

    // Max number of characters shown for an account description from the chart of accounts.
    private static final int MAX_DESCRIPTION_LENGTH = 47;

    // Number of decimals shown for the percentage value.
    private static final int PERCENTAGE_SCALE = 2;

    private SSAutoDistToolTip() {}

    /**
     * Installs the tooltip on a table. The tooltip is visible for 15 seconds, or until the pointer leaves
     * the row. The default tooltip timing is restored when the pointer leaves the table.
     *
     * @param table         the table listing auto distributions; must not be {@code null}
     * @param modelSupplier supplies the current table model, which may be replaced or filtered over time
     */
    public static void install(SSTable table, Supplier<SSTableModel<SSAutoDist>> modelSupplier) {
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
                SSTableModel<SSAutoDist> model = modelSupplier.get();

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
     * Builds the tooltip html for an auto distribution.
     *
     * @param autoDist the auto distribution; may be {@code null}
     * @return html text, or {@code null} if the auto distribution has no base account
     */
    public static String build(SSAutoDist autoDist) {
        if (autoDist == null || autoDist.getNumber() == null) {
            return null;
        }
        String debet = SSBundle.getBundle().getString("vouchertemplateedit.debet");
        String credit = SSBundle.getBundle().getString("vouchertemplateedit.credit");

        SSAccount baseAccount = autoDist.getAccount();

        StringBuilder sb = new StringBuilder("<html><b>").append(autoDist.getNumber());
        if (baseAccount != null) {
            sb.append(' ').append(escape(truncate(baseAccount.getDescription())));
        }
        sb.append("</b> - ").append(autoDist.getAmount());

        for (SSAutoDistRow row : autoDist.getRows()) {
            SSAccount account = row.getAccount();

            sb.append("<br>- ").append(row.getAccountNr());
            if (account != null) {
                sb.append(' ').append(escape(truncate(account.getDescription())));
            }

            if (isSet(row.getPercentage())) {
                sb.append(": ").append(formatPercentage(row.getPercentage())).append(" %");
            } else if (isSet(row.getDebet())) {
                sb.append(": ").append(row.getDebet()).append(' ').append(debet);
            } else if (isSet(row.getCredit())) {
                sb.append(": ").append(row.getCredit()).append(' ').append(credit);
            }
        }
        return sb.append("</html>").toString();
    }

    private static boolean isSet(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) != 0;
    }

    private static String formatPercentage(BigDecimal value) {
        return value.setScale(PERCENTAGE_SCALE, RoundingMode.HALF_UP).toString();
    }

    private static String truncate(String text) {
        if (text == null || text.length() <= MAX_DESCRIPTION_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_DESCRIPTION_LENGTH);
    }

    private static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
