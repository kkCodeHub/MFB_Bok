/*
 * 2005-2010
 */
package se.swedsoft.bookkeeping.data;


import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.gui.util.table.SSTableSearchable;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;


/**
 */
public class SSVoucher implements Cloneable, SSTableSearchable {

    /**
     * Constant for serialization versioning.
     */
    static final long serialVersionUID = 1L;

    /**
     * Max length of the descriptions, the same as the columns DESCRIPTION and EDITED_DESCRIPTION.
     */
    public static final int DESCRIPTION_MAX_LENGTH = 100;

    /**
     * Max length of the signatures, the same as the columns SIGNATURE and EDITED_SIGNATURE.
     */
    public static final int SIGNATURE_MAX_LENGTH = 20;

    private int iNumber;

    private LocalDate iDate;

    private LocalDateTime iRDate;

    private String iSeries;

    private String iDescription;

    private String iSignature;

    private SSVoucher iCorrects;

    private SSVoucher iCorrectedBy;

    private String iEditedDescription;

    private LocalDate iEditedDate;

    private LocalDateTime iEditedRDate;

    private String iEditedSignature;

    private boolean iEdited;

    private List<SSVoucherRow> iVoucherRows;

    /**
     * Default constructor.
     */
    public SSVoucher() {
        iDate = SSVoucherMath.getNextVoucherLocalDate();
        iVoucherRows = new ArrayList<>();
        iSeries = "A";
        doAutoIncrecement();
    }

    public SSVoucher(Integer iNumber) {
        iDate = SSVoucherMath.getNextVoucherLocalDate();
        iVoucherRows = new ArrayList<>();
        iSeries = "A";
        this.iNumber = iNumber;
    }

    /**
     * Internal constructor used by persistence mapping to avoid recursive
     * lookups while hydrating vouchers from the database.
     *
     * @param iNumber voucher number
     * @param skipAutoDateInit true to skip next-voucher-date calculation
     */
    public SSVoucher(Integer iNumber, boolean skipAutoDateInit) {
        iVoucherRows = new ArrayList<>();
        this.iNumber = iNumber == null ? 0 : iNumber;
        iSeries = "A";
        iDate = skipAutoDateInit ? null : SSVoucherMath.getNextVoucherLocalDate();
    }

    /**
     * Copy constructor.
     *
     * @param voucher The voucher to copy.
     */
    public SSVoucher(SSVoucher voucher) {
        copyFrom(voucher);
    }

    /**
     *
     * @param pVoucher
     */
    public void copyFrom(SSVoucher pVoucher) {
        iNumber = pVoucher.iNumber;
        iDate = pVoucher.iDate;
        iRDate = pVoucher.iRDate;
        iSeries = pVoucher.iSeries;
        iDescription = pVoucher.iDescription;
        iSignature = pVoucher.iSignature;
        iCorrects = pVoucher.iCorrects;
        iCorrectedBy = pVoucher.iCorrectedBy;
        iEditedDescription = pVoucher.iEditedDescription;
        iEditedDate = pVoucher.iEditedDate;
        iEditedRDate = pVoucher.iEditedRDate;
        iEditedSignature = pVoucher.iEditedSignature;
        iEdited = pVoucher.iEdited;
        iVoucherRows = new LinkedList<>();

        for (SSVoucherRow iVoucherRow : pVoucher.iVoucherRows) {
            iVoucherRows.add(new SSVoucherRow(iVoucherRow));
        }

    }

    // //////////////////////////////////////////////////////////////////

    /**
     *
     */
    public int getNumber() {
        return iNumber;
    }

    /**
     *
     * @param number
     */
    public void setNumber(int number) {
        iNumber = number;
    }

    /**
     * Returns the voucher series.
     *
     * @return the series code
     */
    public String getSeries() {
        return iSeries;
    }

    /**
     * Sets the voucher series.
     *
     * @param series the series code, A-Z
     */
    public void setSeries(String series) {
        if (series == null) {
            throw new NullPointerException("series must not be null");
        }
        if (series.length() != 1) {
            throw new IllegalArgumentException("series must be a single letter A-Z");
        }
        char seriesCode = Character.toUpperCase(series.charAt(0));
        if (seriesCode < 'A' || seriesCode > 'Z') {
            throw new IllegalArgumentException("series must be a letter A-Z");
        }
        iSeries = String.valueOf(seriesCode);
    }

    /**
     * Sets the number of this voucher as the maxinum mumber + 1
     */
    public void doAutoIncrecement() {
        int iNumber = SSVoucherMath.getMaxNumber();

        this.iNumber = iNumber + 1;
    }

    // //////////////////////////////////////////////////////////////////

    /**
     * Returns the date as a {@link LocalDate}.
     *
     * @return the date
     */
    public LocalDate getLocalDate() {
        return iDate;
    }

    /**
     * Sets the date as a {@link LocalDate}.
     *
     * @param date the date
     */
    public void setLocalDate(LocalDate date) {
        iDate = date;
    }

    /**
     * Returns the registration timestamp, stored in the column RDATE.
     *
     * @return the timestamp, or null if not set
     */
    public LocalDateTime getRDate() {
        return iRDate;
    }

    /**
     * Sets the registration timestamp, stored in the column RDATE.
     *
     * @param rDate the timestamp, or null to let the repository set it when a new voucher is saved
     */
    public void setRDate(LocalDateTime rDate) {
        iRDate = rDate;
    }

    // //////////////////////////////////////////////////////////////////

    /**
     *
     */
    public String getDescription() {
        return iDescription;
    }

    /**
     * Sets the description. A text longer than {@link #DESCRIPTION_MAX_LENGTH} is shortened to that length.
     *
     * @param description the description, or null to clear it
     */
    public void setDescription(String description) {
        iDescription = limitDescription(description);
    }

    private static String limitDescription(String description) {
        return description == null || description.length() <= DESCRIPTION_MAX_LENGTH
                ? description
                : description.substring(0, DESCRIPTION_MAX_LENGTH);
    }

    /**
     * Returns the signature, stored in the column SIGNATURE.
     *
     * @return the signature, or null if not set
     */
    public String getSignature() {
        return iSignature;
    }

    /**
     * Sets the signature, stored in the column SIGNATURE.
     *
     * @param signature the signature, at most 20 characters, or null to clear it
     */
    public void setSignature(String signature) {
        iSignature = signature;
    }

    // //////////////////////////////////////////////////////////////////

    /**
     * Returns the edited description, stored in the column EDITED_DESCRIPTION. In a correction voucher it is instead
     * the previous description of the corrected voucher, see {@link #getPreviousDescription()}.
     *
     * @return the description, or null if not set
     */
    public String getEditedDescription() {
        return iEditedDescription;
    }

    /**
     * Sets the edited description, stored in the column EDITED_DESCRIPTION. A text longer than
     * {@link #DESCRIPTION_MAX_LENGTH} is shortened to that length.
     *
     * @param editedDescription the description, or null to clear it
     */
    public void setEditedDescription(String editedDescription) {
        iEditedDescription = limitDescription(editedDescription);
    }

    /**
     * Returns the edited voucher date, stored in the column EDITED_VDATE. In a correction voucher it is instead the
     * previous date of the corrected voucher, see {@link #getPreviousLocalDate()}.
     *
     * @return the date, or null if not set
     */
    public LocalDate getEditedLocalDate() {
        return iEditedDate;
    }

    /**
     * Sets the edited voucher date, stored in the column EDITED_VDATE.
     *
     * @param editedDate the date, or null to clear it
     */
    public void setEditedLocalDate(LocalDate editedDate) {
        iEditedDate = editedDate;
    }

    /**
     * Returns the edited registration timestamp, stored in the column EDITED_RDATE.
     *
     * @return the timestamp, or null if not set
     */
    public LocalDateTime getEditedRDate() {
        return iEditedRDate;
    }

    /**
     * Sets the edited registration timestamp, stored in the column EDITED_RDATE.
     *
     * @param editedRDate the timestamp, or null to clear it
     */
    public void setEditedRDate(LocalDateTime editedRDate) {
        iEditedRDate = editedRDate;
    }

    /**
     * Returns the signature of the edit, stored in the column EDITED_SIGNATURE.
     *
     * @return the signature, or null if not set
     */
    public String getEditedSignature() {
        return iEditedSignature;
    }

    /**
     * Sets the signature of the edit, stored in the column EDITED_SIGNATURE.
     *
     * @param editedSignature the signature, at most 20 characters, or null to clear it
     */
    public void setEditedSignature(String editedSignature) {
        iEditedSignature = editedSignature;
    }

    /**
     * Returns if the voucher is marked as edited, stored in the column EDITED. Both a voucher that is corrected with
     * reversed amounts and the correction voucher itself are marked, and neither of them can be changed again. A
     * changed description and date do not mark the voucher, see {@link #hasEditedDescriptionAndDate()}.
     *
     * @return true if the voucher is marked as edited
     */
    public boolean isEdited() {
        return iEdited;
    }

    /**
     * Sets if the voucher is marked as edited, stored in the column EDITED.
     *
     * @param edited true to mark the voucher as edited
     */
    public void setEdited(boolean edited) {
        iEdited = edited;
    }

    /**
     * Returns if the description and date have been changed after the voucher was registered. This is never the case
     * for a correction voucher, where the edited columns hold the previous values of the corrected voucher.
     *
     * @return true if there is an edited description or date that applies to this voucher
     */
    public boolean hasEditedDescriptionAndDate() {
        return !isCorrectionOfOther() && (iEditedDescription != null || iEditedDate != null);
    }

    /**
     * Returns the description that applies now.
     *
     * @return the edited description if the voucher has been changed, otherwise the original one
     */
    public String getCurrentDescription() {
        return iEditedDescription != null && !isCorrectionOfOther() ? iEditedDescription : iDescription;
    }

    /**
     * Returns the voucher date that applies now.
     *
     * @return the edited date if the voucher has been changed, otherwise the original one
     */
    public LocalDate getCurrentLocalDate() {
        return iEditedDate != null && !isCorrectionOfOther() ? iEditedDate : iDate;
    }

    /**
     * Returns the description that applied before the description and date were changed. For a correction voucher it
     * is the previous description of the corrected voucher.
     *
     * @return the previous description, or null if nothing has been changed
     */
    public String getPreviousDescription() {
        if (isCorrectionOfOther()) {
            return iEditedDescription;
        }
        return hasEditedDescriptionAndDate() ? iDescription : null;
    }

    /**
     * Returns the voucher date that applied before the description and date were changed. For a correction voucher it
     * is the previous date of the corrected voucher.
     *
     * @return the previous date, or null if nothing has been changed
     */
    public LocalDate getPreviousLocalDate() {
        if (isCorrectionOfOther()) {
            return iEditedDate;
        }
        return hasEditedDescriptionAndDate() ? iDate : null;
    }

    /**
     * Returns if the description and date that apply now are the same as those of another voucher.
     *
     * @param voucher the voucher to compare with
     * @return true if both the description and the date are the same
     */
    public boolean hasSameDescriptionAndDate(SSVoucher voucher) {
        return Objects.equals(getCurrentDescription(), voucher.getCurrentDescription())
                && Objects.equals(getCurrentLocalDate(), voucher.getCurrentLocalDate());
    }

    // //////////////////////////////////////////////////////////////////

    /**
     *
     */
    public SSVoucher getCorrects() {
        return iCorrects;
    }

    /**
     *
     * @param corrects
     */
    public void setCorrects(SSVoucher corrects) {
        iCorrects = corrects;
    }

    // //////////////////////////////////////////////////////////////////

    /**
     *
     */
    public SSVoucher getCorrectedBy() {
        return iCorrectedBy;
    }

    /**
     *
     * @param correctedBy
     */
    public void setCorrectedBy(SSVoucher correctedBy) {
        iCorrectedBy = correctedBy;
    }

    /**
     * Returns if the voucher is corrected by itself, which means that its description and date have been changed
     * without creating a correction voucher. It can then only be changed with reversed amounts.
     *
     * @return true if the voucher corrects and is corrected by the same voucher
     */
    public boolean isCorrectedByItself() {
        return iCorrects != null && iCorrectedBy != null && iCorrects.hasSameSeriesAndNumber(iCorrectedBy);
    }

    /**
     * Returns if the voucher is a correction voucher, which means that it corrects another voucher than itself.
     *
     * @return true if the voucher corrects another voucher
     */
    public boolean isCorrectionOfOther() {
        return iCorrects != null && !iCorrects.hasSameSeriesAndNumber(this);
    }

    private boolean hasSameSeriesAndNumber(SSVoucher voucher) {
        // The number is only unique within a series
        return iNumber == voucher.iNumber && Objects.equals(iSeries, voucher.iSeries);
    }

    // //////////////////////////////////////////////////////////////////

    /**
     *
     */
    public List<SSVoucherRow> getRows() {
        return iVoucherRows;
    }

    /**
     *
     * @param pVoucherRow
     */
    public void addVoucherRow(SSVoucherRow pVoucherRow) {
        iVoucherRows.add(pVoucherRow);
    }

    /**
     *
     * @param iAccount
     * @param iDebet
     * @param iCredit
     */
    public void addVoucherRow(SSAccount iAccount, BigDecimal iDebet, BigDecimal iCredit) {
        SSVoucherRow iVoucherRow = new SSVoucherRow();

        iVoucherRow.setAccount(iAccount);
        iVoucherRow.setDebet(iDebet);
        iVoucherRow.setCredit(iCredit);

        iVoucherRows.add(iVoucherRow);
    }

    /**
     *
     * @param iAccount
     * @param iValue
     */
    public void addVoucherRow(SSAccount iAccount, BigDecimal iValue) {
        // Dont add a empty row
        if (iValue == null || iValue.signum() == 0) {
            return;
        }

        SSVoucherRow iVoucherRow = new SSVoucherRow();

        iVoucherRow.setAccount(iAccount);

        // Add the rounding
        if (iValue.signum() > 0) {
            iVoucherRow.setDebet(iValue);
            iVoucherRow.setCredit(null);
        } else {
            iVoucherRow.setDebet(null);
            iVoucherRow.setCredit(iValue.abs());
        }

        iVoucherRows.add(iVoucherRow);
    }

    /**
     *
     * @param row
     */
    public boolean removeVoucherRow(SSVoucherRow row) {
        return iVoucherRows.remove(row);
    }

    /**
     *
     * @param rows
     */
    public void setVoucherRows(List<SSVoucherRow> rows) {
        iVoucherRows = rows;
    }

    // //////////////////////////////////////////////////////////////////

    public boolean equals(Object obj) {
        if (obj instanceof SSVoucher) {
            SSVoucher iVoucher = (SSVoucher) obj;

            return iNumber == iVoucher.iNumber;
        }
        return super.equals(obj);
    }

    public String toString() {
        DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);

        StringBuilder sb = new StringBuilder();

        String series = iSeries == null ? "" : iSeries.trim();
        if (!series.isEmpty()) {
            sb.append(series);
        }
        sb.append(iNumber);
        sb.append(", ");
        sb.append(iDescription);
        sb.append(", ");
        sb.append(iDate != null ? iFormat.format(java.sql.Date.valueOf(iDate)) : "null"); /*
         sb.append( ", " );
         sb.append( iVoucherRows.size() );
         sb.append( " rows.{\n" );
         for (SSVoucherRow row : iVoucherRows) {
         sb.append("  " );
         sb.append(row );
         sb.append("\n");
         }
         sb.append( "}\n" );   */
        return sb.toString();
    }

    /**
     * Returns the render string to be shown in the tables
     *
     * @return The searchable string
     */
    public String toRenderString() {
        return Integer.toString(iNumber);
    }

    /**
     * Used to clean up references making sure the garbage collector
     * is able to clean up the object.
     */
    public void dispose() {
    }
}
