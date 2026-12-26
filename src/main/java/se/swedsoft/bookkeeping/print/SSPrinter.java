package se.swedsoft.bookkeeping.print;


import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.model.SSDefaultTableModel;
import se.swedsoft.bookkeeping.print.util.SSDefaultJasperDataSource;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import javax.swing.*;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.event.InternalFrameListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import static se.swedsoft.bookkeeping.print.SSReport.ReportField.*;


/**
 *
 */
public abstract class SSPrinter {

    protected ResourceBundle iBundle = SSBundle.getBundle();

    private SSReport iReport;

    /**
     *
     */
    public SSPrinter() {
        iReport = new SSReport();

        iReport.addParameter("company", se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName());
        iReport.addParameter("reportdate", SSDateUtil.toDate(SSDateUtil.today()));

        iReport.addParameter("lastvoucher", SSVoucherMath.getMaxNumber());

    }

    /**
     *
     * @param pName
     * @param pValue
     */
    public void addParameter(String pName, Object pValue) {
        iReport.addParameter(pName, pValue);
    }

    /**
     *
     * @param pName
     * @param pValue
     * @param toString
     */
    public void addParameter(String pName, Object pValue, boolean toString) {
        iReport.addParameter(pName, pValue == null ? null : pValue.toString());
    }

    /**
     *
     * @param pName
     * @param pDate
     */
    public void addParameter(String pName, Date pDate) {
        DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);

        iReport.addParameter(pName, pDate == null ? pDate : iFormat.format(pDate));
    }

    /**
     *
     * @param pPageHeader
     */
    protected void setPageHeader(String pPageHeader) {
        iReport.setField(PAGE_HEADER, pPageHeader);
    }

    /**
     *
     * @param pPageFooter
     */
    protected void setPageFooter(String pPageFooter) {
        iReport.setField(PAGE_FOOTER, pPageFooter);
    }

    /**
     *
     * @param pColumnName
     */
    protected void setColumnHeader(String pColumnName) {
        iReport.setField(COLUMN_HEADER, pColumnName);
    }

    /**
     *
     * @param pColumnName
     */
    protected void setColumnFooter(String pColumnName) {
        iReport.setField(COLUMN_FOOTER, pColumnName);
    }

    /**
     *
     * @param pDetailName
     */
    protected void setDetail(String pDetailName) {
        iReport.setField(DETAIL, pDetailName);
    }

    /**
     *
     * @param pSummaryName
     */
    protected void setSummary(String pSummaryName) {
        iReport.setField(SUMMARY, pSummaryName);
    }

    /**
     *
     * @param pBackgroundName
     */
    protected void setBackground(String pBackgroundName) {
        iReport.setField(BACKGROUND, pBackgroundName);
    }

    /**
     *
     * @param pLastPageFootername
     */
    protected void setLastPageFooter(String pLastPageFootername) {
        iReport.setField(LAST_PAGE_FOOTER, pLastPageFootername);
    }

    /**
     *
     * @param pMargins
     */
    protected void setMargins(Insets pMargins) {
        iReport.setMargins(pMargins);
    }

    /**
     *
     * @param iColumnCount
     */
    public void setColumnCount(int iColumnCount) {
        iReport.setColumnCount(iColumnCount);
    }

    /**
     *
     * @param iColumnSpacing
     */
    public void setColumnSpacing(int iColumnSpacing) {
        iReport.setColumnSpacing(iColumnSpacing);
    }

    /**
     *
     * @param iColumnWidth
     */
    public void setColumnWidth(int iColumnWidth) {
        iReport.setColumnWidth(iColumnWidth);
    }

    /**
     *
     * @param top
     * @param left
     * @param bottom
     * @param right
     */
    protected void setMargins(int top, int left, int bottom, int right) {
        iReport.setMargins(new Insets(top, left, bottom, right));
    }

    /**
     *
     * @param width
     * @param height
     */
    protected void setSize(int width, int height) {
        iReport.setSize(new Point(width, height));
    }

    /**
     * Set the resourcebundle for the report
     *
     * @param iBundle
     */
    public void setBundle(ResourceBundle iBundle) {
        this.iBundle = iBundle;

        addParameter(JRParameter.REPORT_RESOURCE_BUNDLE, iBundle);
    }

    /**
     *
     */
    public ResourceBundle getBundle() {
        return iBundle;
    }

    /**
     * Set the locale for the report
     *
     * @param iLocale
     */
    public void setLocale(Locale iLocale) {
        addParameter(JRParameter.REPORT_LOCALE, iLocale);
    }

    /**
     * Gets the title for this report
     *
     * @return The title
     */
    public abstract String getTitle();

    /**
     * Gets the suggested file name (without extension) for saving and printing this report.
     *
     * @return the file name, by default the report title
     */
    public String getFileName() {
        return getTitle();
    }

    /**
     * Sets whether this report may only be saved as PDF from the preview.
     *
     * @param pPdfOnly true to allow PDF only, false to allow all formats
     */
    public void setPdfOnly(boolean pPdfOnly) {
        iReport.setPdfOnly(pPdfOnly);
    }

    /**
     *  Gets the data model for this report
     *
     * @return  SSDefaultTableModel
     */
    protected abstract SSDefaultTableModel getModel();

    /**
     * Gets the sub title  for this report
     *
     * @return The sub title
     */
    protected String getSubTitle() {
        return null;
    }

    /**
     * Returns the preview identity used to prevent duplicate report/journal windows.
     *
     * @return stable preview key, or {@code null} when duplicate guarding should not apply
     */
    protected String getPreviewKey() {
        String iClassName = getClass().getName();

        if (iClassName.startsWith("se.swedsoft.bookkeeping.print.report.")
                && !iClassName.startsWith("se.swedsoft.bookkeeping.print.report.sales.")) {
            return iClassName;
        }

        return null;
    }

    /**
     *
     */
    public Map<String, Object> getParameters() {
        return iReport.getParameters();
    }

    /**
     *
     */
    public void generateReport() {
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());

        iReport.generateReport();
    }

    /**
     *
     */
    public void preview() {
        iReport.setPreviewKey(getPreviewKey());
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());

        iReport.viewReport();
    }

    /**
     *
     * @param iMainFrame
     * @param iMainFrame
     * @param iMainFrame
     */
    public void preview(SSMainFrame iMainFrame) {
        iReport.setPreviewKey(getPreviewKey());
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());
        iReport.viewReport(iMainFrame);
    }

    /**
     * Shows preview and invokes callback on first save/print action.
     *
     * @param iMainFrame owning frame
     * @param iOnOutputAction callback run once on first output action
     */
    public void preview(SSMainFrame iMainFrame, Runnable iOnOutputAction) {
        preview(iMainFrame, iOnOutputAction, null);
    }

    /**
     * Shows preview and invokes callbacks for output actions.
     *
     * @param iMainFrame owning frame
     * @param iOnOutputAction callback run once on first output action
     * @param iOnEmailAction callback run when e-mail action is chosen
     */
    public void preview(SSMainFrame iMainFrame, Runnable iOnOutputAction, Runnable iOnEmailAction) {
        preview(iMainFrame, iOnOutputAction, iOnEmailAction, iOnEmailAction != null);
    }

    /**
     * Shows preview and invokes callbacks for output actions.
     *
     * @param iMainFrame owning frame
     * @param iOnOutputAction callback run once on first output action
     * @param iOnEmailAction callback run when e-mail action is chosen
     * @param iShowEmailButton true if the e-mail button should be visible
     */
    public void preview(SSMainFrame iMainFrame, Runnable iOnOutputAction, Runnable iOnEmailAction,
                        boolean iShowEmailButton) {
        iReport.setPreviewKey(getPreviewKey());
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());
        iReport.viewReport(iMainFrame, iOnOutputAction, iOnEmailAction, iShowEmailButton);
    }

    /**
     *
     * @param iDialog
     */
    public void preview(JDialog iDialog) {
        iReport.setPreviewKey(getPreviewKey());
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());

        iReport.viewReport(iDialog);
    }

    /**
     *
     * @param iMainFrame
     * @param listener
     */
    public void preview(SSMainFrame iMainFrame, InternalFrameListener listener) {
        iReport.setPreviewKey(getPreviewKey());
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());

        iReport.viewReport(iMainFrame, listener);
    }

    /**
     * Shows preview with frame listener and optional output/e-mail callbacks.
     *
     * @param iMainFrame owning frame
     * @param listener frame lifecycle listener
     * @param iOnOutputAction callback run once on first save/print action
     * @param iOnEmailAction callback run when e-mail action is chosen
     * @param iShowEmailButton true if the e-mail button should be visible
     */
    public void preview(SSMainFrame iMainFrame, InternalFrameListener listener,
                        Runnable iOnOutputAction, Runnable iOnEmailAction,
                        boolean iShowEmailButton) {
        iReport.setPreviewKey(getPreviewKey());
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());

        iReport.viewReport(iMainFrame, listener, iOnOutputAction, iOnEmailAction, iShowEmailButton);
    }

    /**
     *
     * @param iMainFrame
     * @param iCloseListener
     */
    public void preview(SSMainFrame iMainFrame, final ActionListener iCloseListener) {
        preview(iMainFrame, iCloseListener, null);
    }

    /**
     * Shows preview and invokes close listener when preview closes.
     * Also supports callback on first print/save action from preview.
     *
     * @param iMainFrame owning frame
     * @param iCloseListener callback invoked when preview is closed
     * @param iOnOutputAction callback run once on first output action
     */
    public void preview(SSMainFrame iMainFrame, final ActionListener iCloseListener,
                        final Runnable iOnOutputAction) {
        iReport.setPreviewKey(getPreviewKey());
        iReport.addParameter("title", getTitle());
        iReport.setFileName(getFileName());
        iReport.addParameter("subtitle", getSubTitle());
        iReport.setModel(getModel());

        iReport.viewReport(iMainFrame, new InternalFrameAdapter() {

            /**
             * Invoked when an internal frame has been closed.
             */
            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                ActionEvent iEvent = new ActionEvent(e.getSource(), e.getID(), "close");

                iCloseListener.actionPerformed(iEvent);

                e.getInternalFrame().removeInternalFrameListener(this);
            }
        }, iOnOutputAction, null, false);
    }

    /**
     *
     * @return  SSReport
     */
    public JasperPrint getPrinter() {
        return iReport.getPrinter();
    }

    /**
     *
     * @return  JasperReport
     */
    public JasperReport getReport() {
        return iReport.getReport();
    }

    /**
     *
     * @return  JasperReport
     */
    public SSDefaultJasperDataSource getDataSource() {
        return iReport.getDataSource();
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.print.SSPrinter");
        sb.append("{iBundle=").append(iBundle);
        sb.append(", iReport=").append(iReport);
        sb.append('}');
        return sb.toString();
    }
}
