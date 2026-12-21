package se.swedsoft.bookkeeping.calc.math;


import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.data.system.SSDB;

import se.swedsoft.bookkeeping.util.SSDateUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.Optional;
import java.util.stream.Collectors;


/**
 * Date: 2006-feb-15
 * Time: 17:19:30
 */
public class SSVoucherMath {

    private SSVoucherMath() {}

    /**
     * Returns true if the voucher's date falls within [pFrom, pTo] inclusive.
     *
     * @param iVoucher the voucher to test
     * @param pFrom    the start of the period
     * @param pTo      the end of the period
     * @return true if within the period
     */
    public static boolean inPeriod(SSVoucher iVoucher, LocalDate pFrom, LocalDate pTo) {
        LocalDate iDate = iVoucher.getLocalDate();

        return iDate != null && pFrom != null && pTo != null
                && !iDate.isBefore(pFrom) && !iDate.isAfter(pTo);
    }

    /**
     * Returns true if the voucher's date is on or before pTo.
     *
     * @param iVoucher the voucher to test
     * @param pTo      the upper bound
     * @return true if within the period
     */
    public static boolean inPeriod(SSVoucher iVoucher, LocalDate pTo) {
        LocalDate iDate = iVoucher.getLocalDate();

        return iDate != null && pTo != null && !iDate.isAfter(pTo);
    }

    /**
     *
     * @param iVoucher
     * @param iMonth
     */
    public static boolean inPeriod(SSVoucher iVoucher, SSMonth iMonth) {
        LocalDate voucherDate = iVoucher.getLocalDate();
        LocalDate monthFrom = iMonth.getLocalFrom();
        LocalDate monthTo = iMonth.getLocalTo();

        return voucherDate != null && monthFrom != null && monthTo != null
                && !voucherDate.isBefore(monthFrom) && !voucherDate.isAfter(monthTo);
    }

    /**
     *
     * @param iVoucher
     * @param pFrom
     * @param pTo
     */
    public static boolean inPeriod(SSVoucher iVoucher, SSVoucher pFrom, SSVoucher pTo) {
        return pFrom.getNumber() <= iVoucher.getNumber()
                && pTo.getNumber() >= iVoucher.getNumber();
    }


    /**
     * Checks if a voucher falls within the same period one year earlier.
     *
     * @param iVoucher the voucher to check
     * @param pFrom the start of the period
     * @param pTo the end of the period
     * @return true if the voucher date is in the previous year's equivalent period
     */
    public static boolean inPeriodPrevYear(SSVoucher iVoucher, LocalDate pFrom, LocalDate pTo) {
        LocalDate iPrevYearFrom = pFrom.minusYears(1);
        LocalDate iPrevYearTo = pTo.minusYears(1);

        LocalDate voucherDate = iVoucher.getLocalDate();

        return voucherDate != null
                && !voucherDate.isBefore(iPrevYearFrom)
                && !voucherDate.isAfter(iPrevYearTo);
    }

    /**
     *
     * @param iVoucher
     */
    public static BigDecimal getCreditSum(SSVoucher iVoucher) {
        BigDecimal sum = new BigDecimal(0);

        for (SSVoucherRow iVoucherRow: iVoucher.getRows()) {
            if (iVoucherRow.isValid() && iVoucherRow.getCredit() != null
                    && !iVoucherRow.isCrossed()) {
                sum = sum.add(iVoucherRow.getCredit());
            }
        }
        return sum;
    }

    /**
     *
     * @param iVoucher
     */
    public static BigDecimal getDebetSum(SSVoucher iVoucher) {
        BigDecimal sum = new BigDecimal(0);

        for (SSVoucherRow iVoucherRow: iVoucher.getRows()) {
            if (iVoucherRow.isValid() && iVoucherRow.getDebet() != null
                    && !iVoucherRow.isCrossed()) {
                sum = sum.add(iVoucherRow.getDebet());
            }
        }
        return sum;
    }

    /**
     *
     * @param pVoucher
     */
    public static BigDecimal getCreditMinusDebetSum(SSVoucher pVoucher) {
        return getCreditSum(pVoucher).subtract(getDebetSum(pVoucher));
    }

    /**
     *
     * @param pVoucher
     */
    public static BigDecimal getDebetMinusCreditSum(SSVoucher pVoucher) {
        return getDebetSum(pVoucher).subtract(getCreditSum(pVoucher));
    }

    /**
     * Returns debet minus credit where each row amount is first rounded to two decimals, i.e. the
     * difference as it is displayed and stored.
     *
     * @param pVoucher the voucher
     * @return the sum of the rounded debet amounts minus the sum of the rounded credit amounts
     */
    public static BigDecimal getRoundedDebetMinusCreditSum(SSVoucher pVoucher) {
        BigDecimal iSum = BigDecimal.ZERO.setScale(2);

        for (SSVoucherRow iVoucherRow : pVoucher.getRows()) {
            if (!iVoucherRow.isValid() || iVoucherRow.isCrossed()) {
                continue;
            }
            if (iVoucherRow.getDebet() != null) {
                iSum = iSum.add(iVoucherRow.getDebet().setScale(2, RoundingMode.HALF_UP));
            }
            if (iVoucherRow.getCredit() != null) {
                iSum = iSum.subtract(iVoucherRow.getCredit().setScale(2, RoundingMode.HALF_UP));
            }
        }
        return iSum;
    }

    /**
     *
     * @param pVouchers
     */
    public static Map<SSAccount, BigDecimal>  getCreditMinusDebetSum(List<SSVoucher> pVouchers) {
        Map<SSAccount, BigDecimal> iSums = new HashMap<>();

        for (SSVoucher iVoucher: pVouchers) {
            for (SSVoucherRow iVoucherRow: iVoucher.getRows()) {
                SSAccount iAccount = iVoucherRow.getAccount();

                if (iVoucherRow.isValid() && !iVoucherRow.isCrossed()) {
                    BigDecimal s = iSums.get(iAccount);

                    if (s == null) {
                        iSums.put(iAccount, getCreditMinusDebet(iVoucherRow));
                    } else {
                        iSums.put(iAccount, s.add(getCreditMinusDebet(iVoucherRow)));
                    }
                }
            }
        }
        return iSums;
    }

    /**
     *
     * @param pVouchers
     */
    public static Map<SSAccount, BigDecimal>  getDebetMinusCreditSum(List<SSVoucher> pVouchers) {
        Map<SSAccount, BigDecimal> iSums = new HashMap<>();

        for (SSVoucher iVoucher: pVouchers) {
            for (SSVoucherRow iVoucherRow: iVoucher.getRows()) {
                SSAccount iAccount = iVoucherRow.getAccount();

                if (iVoucherRow.isValid() && !iVoucherRow.isCrossed()) {
                    BigDecimal s = iSums.get(iAccount);

                    if (s == null) {
                        iSums.put(iAccount, getDebetMinusCredit(iVoucherRow));
                    } else {
                        iSums.put(iAccount, s.add(getDebetMinusCredit(iVoucherRow)));
                    }
                }
            }
        }
        return iSums;
    }

    /**
     *
     * @param pAccountingYear
     * @param pVouchers
     */
    public static Map<SSAccount, BigDecimal>  getCreditMinusDebetSumPlusIB(SSNewAccountingYear pAccountingYear, List<SSVoucher> pVouchers) {
        Map<SSAccount, BigDecimal> iSums = getCreditMinusDebetSum(pVouchers);
        Map<SSAccount, BigDecimal> iInBalance = pAccountingYear.getInBalance();

        for (Map.Entry<SSAccount, BigDecimal> ssAccountBigDecimalEntry : iInBalance.entrySet()) {
            BigDecimal s = iSums.get(ssAccountBigDecimalEntry.getKey());

            if (s == null) {
                iSums.put(ssAccountBigDecimalEntry.getKey(),
                        ssAccountBigDecimalEntry.getValue());
            } else {
                iSums.put(ssAccountBigDecimalEntry.getKey(),
                        s.add(ssAccountBigDecimalEntry.getValue()));
            }
        }
        return iSums;
    }

    /**
     *
     * @param pAccountingYear
     * @param pVouchers
     */
    public static Map<SSAccount, BigDecimal> getDebetMinusCreditSumPlusIB(SSNewAccountingYear pAccountingYear, List<SSVoucher> pVouchers) {
        Map<SSAccount, BigDecimal> iSums = getDebetMinusCreditSum(pVouchers);
        Map<SSAccount, BigDecimal> iInBalance = pAccountingYear.getInBalance();

        for (Map.Entry<SSAccount, BigDecimal> ssAccountBigDecimalEntry : iInBalance.entrySet()) {
            BigDecimal s = iSums.get(ssAccountBigDecimalEntry.getKey());

            if (s == null) {
                iSums.put(ssAccountBigDecimalEntry.getKey(),
                        ssAccountBigDecimalEntry.getValue());
            } else {
                iSums.put(ssAccountBigDecimalEntry.getKey(),
                        s.add(ssAccountBigDecimalEntry.getValue()));
            }
        }
        return iSums;
    }

    /**
     *
     * @param iVoucher
     * @param iAccount
     */
    public static BigDecimal getDebetSumForAccount(SSVoucher iVoucher, SSAccount iAccount) {
        BigDecimal sum = new BigDecimal(0);

        for (SSVoucherRow iVoucherRow: iVoucher.getRows()) {
            if (iVoucherRow.isValid() && iVoucherRow.getDebet() != null
                    && !iVoucherRow.isCrossed()
                    && iVoucherRow.getAccount().equals(iAccount)) {
                sum = sum.add(iVoucherRow.getDebet());
            }
        }
        return sum;
    }

    /**
     *
     * @param iVoucher
     * @param iAccount
     */
    public static BigDecimal getCreditSumForAccount(SSVoucher iVoucher, SSAccount iAccount) {
        BigDecimal sum = new BigDecimal(0);

        for (SSVoucherRow iVoucherRow: iVoucher.getRows()) {
            if (iVoucherRow.isValid() && iVoucherRow.getCredit() != null
                    && !iVoucherRow.isCrossed()
                    && iVoucherRow.getAccount().equals(iAccount)) {
                sum = sum.add(iVoucherRow.getCredit());
            }
        }
        return sum;
    }

    /**
     *
     *
     */
    public static int getMaxNumber() {
        return se.swedsoft.bookkeeping.data.system.SSAccountingContext.getLastVoucherNumber();
    }

    /**
     * Retuns if the database contains a voucher with the specified number
     *
     * @param iNumber
     * @return {@code true} if a voucher with the specified number exists, {@code false} othervise.
     */
    public static boolean hasVoucher(Integer iNumber) {
        return se.swedsoft.bookkeeping.data.system.SSAccountingContext.hasVoucher(iNumber);
    }

    /**
     * Retuns if the database contains a voucher with the specified number
     *
     * @param iVouchers
     * @param iNumber
     * @return {@code true} if a voucher with the specified number exists, {@code false} othervise.
     */
    public static boolean hasVoucher(List<SSVoucher> iVouchers, Integer iNumber) {
        for (SSVoucher iVoucher:  iVouchers) {
            if (iVoucher.getNumber() == iNumber) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     * @param iVouchers
     */
    public static Optional<SSVoucher> getFirst(List<SSVoucher> iVouchers) {

        if (iVouchers.isEmpty()) {
            return Optional.empty();
        }

        SSVoucher iCurrent = iVouchers.get(0);

        for (SSVoucher iVoucher : iVouchers) {
            if (iVoucher.getNumber() < iCurrent.getNumber()) {
                iCurrent = iVoucher;
            }
        }

        return Optional.of(iCurrent);
    }

    /**
     *
     * @param iVouchers
     */
    public static Optional<SSVoucher> getLast(List<SSVoucher> iVouchers) {

        if (iVouchers.isEmpty()) {
            return Optional.empty();
        }

        SSVoucher iCurrent = iVouchers.get(0);

        for (SSVoucher iVoucher : iVouchers) {
            if (iVoucher.getNumber() > iCurrent.getNumber()) {
                iCurrent = iVoucher;
            }
        }

        return Optional.of(iCurrent);
    }

    /**
     * Returns vouchers whose date falls within [pFrom, pTo] inclusive.
     *
     * @param pVouchers the vouchers to filter
     * @param pFrom     the start date
     * @param pTo       the end date
     * @return filtered list
     */
    public static List<SSVoucher> getVouchers(List<SSVoucher> pVouchers, LocalDate pFrom, LocalDate pTo) {
        return pVouchers.stream()
                .filter(iVoucher -> inPeriod(iVoucher, pFrom, pTo))
                .collect(Collectors.toList());
    }

    /**
     *
     * @param iVoucherRow
     */
    public static BigDecimal getCreditMinusDebet(SSVoucherRow iVoucherRow) {
        BigDecimal debet = iVoucherRow.getDebet();
        BigDecimal credit = iVoucherRow.getCredit();

        if (debet == null) {
            debet = new BigDecimal(0);
        }
        if (credit == null) {
            credit = new BigDecimal(0);
        }

        return credit.subtract(debet);
    }

    /**
     *
     * @param iVoucherRow
     */
    public static BigDecimal getDebetMinusCredit(SSVoucherRow iVoucherRow) {
        BigDecimal debet = iVoucherRow.getDebet();
        BigDecimal credit = iVoucherRow.getCredit();

        if (debet == null) {
            debet = new BigDecimal(0);
        }
        if (credit == null) {
            credit = new BigDecimal(0);
        }

        return debet.subtract(credit);
    }

    /**
     * Set the debet - credit for the row such as:
     *
     * if value > 0
     *      debet = value
     * else
     *      credit = value
     *
     * @param iVoucherRow
     * @param iValue
     */
    public static void setDebetMinusCredit(SSVoucherRow iVoucherRow, BigDecimal iValue) {
        if (iValue == null) {
            return;
        }

        if (iValue.signum() > 0) {
            iVoucherRow.setDebet(iValue);
        } else {
            iVoucherRow.setCredit(iValue.negate());
        }
    }

    /**
     * Set the credit - debey for the row such as:
     *
     * if value > 0
     *      credit = value
     * else
     *      debet = value
     *
     * @param iVoucherRow
     * @param iValue
     */
    public static void setCreditMinusDebet(SSVoucherRow iVoucherRow, BigDecimal iValue) {
        if (iValue == null) {
            return;
        }

        if (iValue.signum() > 0) {
            iVoucherRow.setCredit(iValue);
        } else {
            iVoucherRow.setDebet(iValue.negate());
        }
    }

    /**
     * Returns true if the voucher contains the supplied account
     *
     * @param pVoucher
     * @param pAccount
     * @return if the voucher has the account
     */
    public static boolean hasAccount(SSVoucher pVoucher, SSAccount pAccount) {

        for (SSVoucherRow iVoucherRow : pVoucher.getRows()) {
            SSAccount iAccount = iVoucherRow.getAccount();

            if (iAccount != null && iAccount.equals(pAccount)) {
                return true;
            }
        }

        return false;
    }

    /**
     *
     * @param iVoucher
     * @param iOperand
     */
    public static void multiplyRowsBy(SSVoucher iVoucher, BigDecimal iOperand) {

        for (SSVoucherRow iVoucherRow : iVoucher.getRows()) {

            BigDecimal iDebet = iVoucherRow.getDebet();
            BigDecimal iCredit = iVoucherRow.getCredit();

            if (iDebet != null) {
                iDebet = iDebet.multiply(iOperand);
            }
            if (iCredit != null) {
                iCredit = iCredit.multiply(iOperand);
            }

            iVoucherRow.setDebet(iDebet);
            iVoucherRow.setCredit(iCredit);
        }

    }

    /**
     *
     * @param iVoucher
     * @param iAccount
     * @param iProject
     * @param iResultunit
     */
    public static Optional<SSVoucherRow> findRow(SSVoucher iVoucher, SSAccount iAccount, SSNewProject iProject, SSNewResultUnit iResultunit) {

        for (SSVoucherRow iRow : iVoucher.getRows()) {
            SSAccount    iRowAccount = iRow.getAccount();
            SSNewProject    iRowProject = iRow.getProject();
            SSNewResultUnit iRowResultUnit = iRow.getResultUnit();

            if ((iAccount == iRowAccount
                    || (iAccount != null && iAccount.equals(iRowAccount)))
                            && (iProject == iRowProject
                                    || (iProject != null && iProject.equals(iRowProject)))
                                    && (iResultunit == iRowResultUnit
                                            || (iResultunit != null
                                                    && iResultunit.equals(iRowResultUnit)))) {
                return Optional.of(iRow);
            }
        }
        return Optional.empty();
    }

    /**
     *
     * @param iVoucher
     */
    public static SSVoucher compress(SSVoucher iVoucher) {
        SSVoucher iNew = new SSVoucher();

        iNew.setNumber(iVoucher.getNumber());
        iNew.setDescription(iVoucher.getDescription());
        iNew.setLocalDate(iVoucher.getLocalDate());
        iNew.setCorrects(iVoucher.getCorrects());
        iNew.setCorrectedBy(iVoucher.getCorrectedBy());

        for (SSVoucherRow iRow : iVoucher.getRows()) {
            Optional<SSVoucherRow> iCurrentOpt = findRow(iNew, iRow.getAccount(), iRow.getProject(),
                    iRow.getResultUnit());

            if (iCurrentOpt.isEmpty()) {
                iNew.addVoucherRow(new SSVoucherRow(iRow));
            } else {
                SSVoucherRow iCurrent = iCurrentOpt.get();
                BigDecimal iCredit = iRow.getCredit();
                BigDecimal iDebet = iRow.getDebet();

                BigDecimal iValue = iCurrent.getValue();

                if (iDebet != null) {
                    iCurrent.setValue(iValue.add(iDebet));
                }
                if (iCredit != null) {
                    iCurrent.setValue(iValue.subtract(iCredit));
                }
            }

        }

        return iNew;
    }

    /**
     * Returns the latest voucher if any, otherwise null.
     *
     * @return The previous voucher.
     */
    public static LocalDate getNextVoucherLocalDate() {
        List<SSVoucher> iVouchers = new LinkedList<>(
                se.swedsoft.bookkeeping.data.system.SSAccountingContext.getVouchers());

        Collections.sort(iVouchers, (iVoucher1, iVoucher2) -> {

                if (iVoucher1 == null || iVoucher2 == null) {
                    return 0;
                }

                LocalDate iDate1 = iVoucher1.getLocalDate();
                LocalDate iDate2 = iVoucher2.getLocalDate();

                if (iDate1 == null || iDate2 == null) {
                    return 0;
                }

                return iDate2.compareTo(iDate1);

            });
        if (!iVouchers.isEmpty()) {
            LocalDate iDate = iVouchers.get(0).getLocalDate();

            if (iDate != null) {
                return iDate;
            }
        }

        SSNewAccountingYear iAccountingYear = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentYear();

        if (iAccountingYear != null && iAccountingYear.getLocalFrom() != null) {
            return iAccountingYear.getLocalFrom();
        }

        return SSDateUtil.today();
    }

    /**
     *
     * @param iFrom
     * @param iTo
     * @param iReverse
     */
    public static void copyRows(SSVoucher iFrom, SSVoucher iTo, boolean iReverse) {
        List<SSVoucherRow> iRows = iFrom.getRows();

        List<SSVoucherRow> iNew = new LinkedList<>();

        for (SSVoucherRow iRow : iRows) {

            if (iRow.isCrossed()) {
                continue;
            }

            SSVoucherRow iNewRow = new SSVoucherRow(iRow, iReverse);

            iNewRow.setAdded(false);
            iNewRow.setEditedSignature(null);
            iNewRow.setLocalEditedDate(null);

            iNew.add(iNewRow);
        }
        iTo.setVoucherRows(iNew);
    }
}
