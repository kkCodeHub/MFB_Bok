package se.swedsoft.bookkeeping.gui.customer;


import se.swedsoft.bookkeeping.data.SSCustomer;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.customer.panel.SSCustomerPanel;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ResourceBundle;


/**
 * User: Andreas Lago
 * Date: 2006-sep-05
 * Time: 13:42:44
 */
public class SSCustomerDialog {

    private static ResourceBundle bundle = SSBundle.getBundle();

    private static Dimension iDialogSize = new Dimension(640, 480);

    private SSCustomerDialog() {}

    /**
     * Creates the customer shown when the new customer dialog opens, with unit prices hidden on delivery notes.
     *
     * @return a new customer with the dialog's default values
     */
    static SSCustomer createNewCustomer() {
        SSCustomer iCustomer = new SSCustomer();

        iCustomer.setHideUnitprice(true);

        return iCustomer;
    }

    /**
     *
     * @param iMainFrame
     * @param pModel
     */
    public static void newDialog(final SSMainFrame iMainFrame, final AbstractTableModel pModel) {
        final SSDialog        iDialog = new SSDialog(iMainFrame,
                bundle.getString("customerframe.new.title"));
        final SSCustomerPanel iPanel = new SSCustomerPanel(iDialog, false);

        iPanel.setCustomer(createNewCustomer());

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        final ActionListener iSaveAction = e -> {

                SSCustomer iCustomer = iPanel.getCustomer();

                if (se.swedsoft.bookkeeping.data.system.SSSalesContext.getCustomers().contains(iCustomer)) {
                    new SSErrorDialog(iMainFrame, "customerframe.duplicate",
                            iCustomer.getNumber());
                    return;
                }

                se.swedsoft.bookkeeping.data.system.SSSalesContext.addCustomer(iCustomer);
                SSCustomerFrame.fireTableDataChanged();

                iDialog.closeDialog();

            };

        iPanel.addOkAction(iSaveAction);

        iPanel.addCancelAction(e -> iDialog.closeDialog());
        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!iPanel.isValid()) {
                    return;
                }

                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "customerframe.saveonclose")
                        != JOptionPane.OK_OPTION) {
                    return;
                }

                iSaveAction.actionPerformed(null);
            }
        });
        iDialog.setSize(iDialogSize);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    /**
     *
     * @param iMainFrame
     * @param iCustomer
     * @param pModel
     */
    public static void editDialog(final SSMainFrame iMainFrame, SSCustomer iCustomer, final AbstractTableModel pModel) {
        final SSDialog        iDialog = new SSDialog(iMainFrame,
                bundle.getString("customerframe.edit.title"));
        final SSCustomerPanel iPanel = new SSCustomerPanel(iDialog, true);

        iPanel.setCustomer(iCustomer);
        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        final ActionListener iSaveAction = e -> {

                SSCustomer iCustomer1 = iPanel.getCustomer();

                se.swedsoft.bookkeeping.data.system.SSSalesContext.updateCustomer(iCustomer1);
                SSCustomerFrame.fireTableDataChanged();
                iDialog.closeDialog();

            };

        iPanel.addOkAction(iSaveAction);

        iPanel.addCancelAction(e -> {

                iDialog.closeDialog();

            });
        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!iPanel.isValid()) {
                    return;
                }

                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "customerframe.saveonclose")
                        != JOptionPane.OK_OPTION) {
                    return;
                }

                iSaveAction.actionPerformed(null);
            }
        });
        iDialog.setSize(iDialogSize);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    /**
     *
     * @param iMainFrame
     * @param iCustomer
     * @param pModel
     */
    public static void copyDialog(final SSMainFrame iMainFrame, SSCustomer iCustomer, final AbstractTableModel pModel) {
        final SSDialog        iDialog = new SSDialog(iMainFrame,
                bundle.getString("customerframe.copy.title"));
        final SSCustomerPanel iPanel = new SSCustomerPanel(iDialog, false);

        SSCustomer iNew = new SSCustomer(iCustomer);

        iPanel.setCustomer(iNew);

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        final ActionListener iSaveAction = e -> {

                SSCustomer iCustomer1 = iPanel.getCustomer();

                if (se.swedsoft.bookkeeping.data.system.SSSalesContext.getCustomers().contains(iCustomer1)) {
                    new SSErrorDialog(iMainFrame, "customerframe.duplicate",
                            iCustomer1.getNumber());
                    return;
                }
                se.swedsoft.bookkeeping.data.system.SSSalesContext.addCustomer(iCustomer1);
                SSCustomerFrame.fireTableDataChanged();

                iDialog.closeDialog();

            };

        iPanel.addOkAction(iSaveAction);

        iPanel.addCancelAction(e -> iDialog.closeDialog());
        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!iPanel.isValid()) {
                    return;
                }

                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "customerframe.saveonclose")
                        != JOptionPane.OK_OPTION) {
                    return;
                }

                iSaveAction.actionPerformed(null);
            }
        });
        iDialog.setSize(iDialogSize);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }
}
