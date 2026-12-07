package se.swedsoft.bookkeeping.calc.math;


import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.data.base.SSSaleRow;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.persistence.Repositories;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.Optional;


/**
 * User: Andreas Lago
 * Date: 2006-jul-24
 * Time: 11:40:06
 */
public class SSProductMath {
    private SSProductMath() {}
    private static final int TENTHS_SCALE = 1;

    static BigDecimal quantityToDecimal(Integer iQuantity) {
        return BigDecimal.valueOf(iQuantity, TENTHS_SCALE);
    }

    /**
     * Calculates the quantity of a parcel component for a sale/purchase row.
     * Both quantities are in tenths, so the product is divided by
     * {@link SSProductQuantityValidator#TENTHS_PER_UNIT} and rounded half up.
     *
     * @param iComponentTenths the component quantity per parcel, in tenths
     * @param iRowTenths       the parcel quantity on the row, in tenths
     * @return the component quantity in tenths, 0 if any argument is null
     */
    public static int parcelQuantity(Integer iComponentTenths, Integer iRowTenths) {
        if (iComponentTenths == null || iRowTenths == null) {
            return 0;
        }
        return BigDecimal.valueOf((long) iComponentTenths * iRowTenths)
                .divide(BigDecimal.valueOf(SSProductQuantityValidator.TENTHS_PER_UNIT), 0, RoundingMode.HALF_UP)
                .intValueExact();
    }

    /**
     * Gets the product with the specific nr from the list, if any
     *
     * @param iProducts
     * @param iProductNr
     */
    public static Optional<SSProduct> getProduct(List<SSProduct> iProducts, String iProductNr) {
        for (SSProduct iCurrent: iProducts) {
            String iNumber = iCurrent.getNumber();

            if (iNumber != null && iNumber.equals(iProductNr)) {
                return Optional.of(iCurrent);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the products that isnt a parcel
     *
     */
    public static List<SSProduct> getNormalProducts() {
        List<SSProduct> iProducts = se.swedsoft.bookkeeping.data.system.SSProductContext.getProducts();
        List<SSProduct> iFiltered = new LinkedList<>();

        for (SSProduct iProduct : iProducts) {
            if (!iProduct.isParcel()) {
                iFiltered.add(iProduct);
            }
        }
        return iFiltered;
    }

    /**
     *
     * @param iProduct
     * @param iDate
     */
    public static BigDecimal getLastPurchasePrice(SSProduct iProduct, LocalDate iDate) {
        List<SSSupplierInvoice> iSupplierInvoices = new LinkedList<>(
                Repositories.supplierInvoices().findAll());

        Collections.sort(iSupplierInvoices,
                Comparator.comparing(SSSupplierInvoice::getLocalDate,
                        Comparator.nullsLast(Comparator.reverseOrder())));

        for (SSSupplierInvoice iSupplierInvoice : iSupplierInvoices) {
            if (iDate != null) {
                LocalDate supplierInvoiceDate = iSupplierInvoice.getLocalDate();
                if (supplierInvoiceDate != null && supplierInvoiceDate.isAfter(iDate)) {
                    continue;
                }
            }
            List<SSSupplierInvoiceRow> iRows = iSupplierInvoice.getRows();

            for (SSSupplierInvoiceRow iRow : iRows) {
                if (iRow.hasProduct(iProduct)) {
                    return iRow.getUnitprice();
                }
            }
        }

        return iProduct.getPurchasePrice();
    }

    /**
     *
     * @param iProducts
     */
    public static List<SSProduct> getStockProducts(List<SSProduct> iProducts) {
        List<SSProduct> iFiltered = new LinkedList<>();

        for (SSProduct iProduct : iProducts) {

            if (iProduct.isParcel()) {
                continue;
            }

            if (iProduct.isStockProduct()) {
                iFiltered.add(iProduct);
            }
        }
        return iFiltered;
    }

    /**
     *
     * @param iParcel
     * @param iProduct
     */
    public static Integer getProductCount(SSProduct iParcel, SSProduct iProduct) {
        Integer iCount = 0;

        for (SSProductRow iRow : iParcel.getParcelRows()) {
            if (iRow.hasProduct(iProduct)) {

                Integer iQuantity = iRow.getQuantity();

                if (iQuantity != null) {
                    iCount = iCount + iQuantity;
                }
            }

        }
        return iCount;
    }

    /**
     *
     * @param iProducts
     */
    public static Map<SSProduct, BigDecimal> getInprices(List<SSProduct> iProducts) {
        Map<SSProduct, BigDecimal> IInprices = new HashMap<>();

        for (SSProduct iProduct : iProducts) {
            IInprices.put(iProduct, getInprice(iProduct).orElse(null));
        }
        return IInprices;
    }

    /**
     *
     * @param iProducts
     * @param iDate
     */
    public static Map<SSProduct, BigDecimal> getInprices(List<SSProduct> iProducts, LocalDate iDate) {
        Map<SSProduct, BigDecimal> IInprices = new HashMap<>();

        for (SSProduct iProduct : iProducts) {
            IInprices.put(iProduct, getInprice(iProduct, iDate).orElse(null));
        }
        return IInprices;
    }

    /**
     *
     * @param iProduct
     */
    public static Optional<BigDecimal> getInprice(SSProduct iProduct) {
        return getInprice(iProduct, (LocalDate) null);
    }

    /**
     *
     * @param iProduct
     * @param iDate
     */
    public static Optional<BigDecimal> getInprice(SSProduct iProduct, LocalDate iDate) {
        // Paket produkt
        if (iProduct.isParcel()) {

            BigDecimal iInpriceSum = new BigDecimal(0);

            for (SSProductRow iRow : iProduct.getParcelRows()) {
                SSProduct iRowProduct = iRow.getProduct();

                // Undvik inf loop
                if (iProduct.equals(iRowProduct)) {
                    continue;
                }

                Integer iQuantity = iRow.getQuantity();

                // Lägg till inpriset för produkten multiplicerat med antalet
                if (iRowProduct == null || iQuantity == null) {
                    continue;
                }

                Optional<BigDecimal> iInprice = getInprice(iRowProduct, iDate);

                // Om endast en rad saknar inpris så kan vi inte räkna ut något inpris
                if (iInprice.isEmpty()) {
                    return Optional.empty();
                }

                BigDecimal iDecimalQuantity = quantityToDecimal(iQuantity);
                iInpriceSum = iInpriceSum.add(iInprice.get().multiply(iDecimalQuantity));

            }
            return Optional.of(iInpriceSum);
        }
        List<SSSupplierInvoice> iSupplierInvoices = Repositories.supplierInvoices().findAll();

        List<SSSupplierInvoice> iFiltered = new LinkedList<>(
                iSupplierInvoices);

        // Sortera efter datum i fallande ordning
        Collections.sort(iFiltered,
                Comparator.comparing(SSSupplierInvoice::getLocalDate,
                        Comparator.nullsLast(Comparator.reverseOrder())));

        for (SSSupplierInvoice iSupplierInvoice : iFiltered) {

            if (iDate == null || SSSupplierInvoiceMath.inPeriod(iSupplierInvoice, iDate)) {

                List<SSSupplierInvoiceRow> iRows = iSupplierInvoice.getRows();

                for (SSSupplierInvoiceRow iRow : iRows) {
                    if (iRow.hasProduct(iProduct)) {

                        BigDecimal iUnitPrice = iRow.getUnitprice();
                        BigDecimal iUnitFreight = iRow.getUnitFreight();

                        if (iUnitPrice == null) {
                            continue;
                        }

                        BigDecimal iValue;

                        if (iUnitFreight != null) {
                            iValue = iUnitPrice.add(iUnitFreight);
                        } else {
                            iValue = iUnitPrice;
                        }
                        BigDecimal iLocalValue = SSSupplierInvoiceMath.convertToLocal(
                                iSupplierInvoice, iValue);

                        return Optional.ofNullable(iLocalValue == null
                                ? iProduct.getStockPrice()
                                : iLocalValue);
                    }
                }
            }
        }
        return Optional.ofNullable(iProduct.getStockPrice());
    }

    /**
     *
     * @param iProduct
     */
    public static Optional<BigDecimal> getContribution(SSProduct iProduct) {
        Optional<BigDecimal> iInprice = getInprice(iProduct);

        if (iInprice.isEmpty() || iProduct.getSellingPrice() == null) {
            return Optional.empty();
        }

        // Enhetspros - Senaste inpris
        return Optional.of(iProduct.getSellingPrice().subtract(iInprice.get()));
    }

    /**
     *
     * @param iProduct
     * @param iDate
     */
    public static Optional<BigDecimal> getContribution(SSProduct iProduct, LocalDate iDate) {
        Optional<BigDecimal> iInprice = getInprice(iProduct, iDate);

        if (iInprice.isEmpty() || iProduct.getSellingPrice() == null) {
            return Optional.empty();
        }

        // Enhetspros - Senaste inpris
        return Optional.of(iProduct.getSellingPrice().subtract(iInprice.get()));
    }

    /**
     *
     * @param iProduct
     */
    public static Optional<BigDecimal> getContributionRate(SSProduct iProduct) {
        Optional<BigDecimal> iContribution = getContribution(iProduct);
        BigDecimal iSellingPrice = iProduct.getSellingPrice();

        if (iContribution.isEmpty() || iSellingPrice == null) {
            return Optional.empty();
        }

        if (iSellingPrice.signum() == 0) {
            return Optional.empty();
        }

        // TB / Enhetspris
        return Optional.of(iContribution.get().divide(iSellingPrice, 20, RoundingMode.HALF_UP).scaleByPowerOfTen(
                2));
    }

    /**
     *
     * @param iProduct
     * @param iDate
     */
    public static Optional<BigDecimal> getContributionRate(SSProduct iProduct, LocalDate iDate) {
        Optional<BigDecimal> iContribution = getContribution(iProduct, iDate);
        BigDecimal iSellingPrice = iProduct.getSellingPrice();

        if (iContribution.isEmpty() || iSellingPrice == null) {
            return Optional.empty();
        }

        if (iSellingPrice.signum() == 0) {
            return Optional.empty();
        }

        // TB / Enhetspris
        return Optional.of(iContribution.get().divide(iSellingPrice, 20, RoundingMode.HALF_UP).scaleByPowerOfTen(
                2));
    }

    /**
     * Returns the contribution rate for the specified product on the given date.
     *
     * @param iProduct      the product
     * @param iDate         the reference date (not used in the calculation, kept for API symmetry)
     * @param iContribution the pre-calculated contribution
     * @return the contribution rate, or empty if it cannot be calculated
     */
    public static Optional<BigDecimal> getContributionRate(SSProduct iProduct, LocalDate iDate,
            BigDecimal iContribution) {
        BigDecimal iSellingPrice = iProduct.getSellingPrice();

        if (iContribution == null || iSellingPrice == null) {
            return Optional.empty();
        }

        if (iSellingPrice.signum() == 0) {
            return Optional.empty();
        }

        // TB / Enhetspris
        return Optional.of(iContribution.divide(iSellingPrice, 20, RoundingMode.HALF_UP).scaleByPowerOfTen(
                2));
    }

    /**
     *
     * @param iProduct
     */
    public static Integer getSaleCount(SSProduct iProduct) {
        return getSaleCount(iProduct, null, null);
    }

    /**
     *
     * @param iProduct
     * @param iLocalFrom
     * @param iLocalTo
     */
    public static Integer getSaleCount(SSProduct iProduct, LocalDate iLocalFrom, LocalDate iLocalTo) {
        List<SSInvoice>       iInvoices = se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices();
        List<SSCreditInvoice> iCreditInvoices = se.swedsoft.bookkeeping.data.system.SSSalesContext.getCreditInvoices();

        Integer iSaleCount = 0;

        for (SSInvoice iInvoice : iInvoices) {

            if (SSInvoiceMath.inPeriod(iInvoice, iLocalFrom, iLocalTo)) {
                Integer iCount = SSInvoiceMath.getProductCount(iInvoice, iProduct);

                if (iCount != null) {
                    iSaleCount += iCount;
                }
            }
        }

        for (SSCreditInvoice iCreditInvoice : iCreditInvoices) {
            if (SSCreditInvoiceMath.inPeriod(iCreditInvoice, iLocalFrom, iLocalTo)) {
                Integer iCount = SSCreditInvoiceMath.getProductCount(iCreditInvoice,
                        iProduct);

                if (iCount != null) {
                    iSaleCount -= iCount;
                }
            }
        }
        return iSaleCount;
    }

    /**
     *
     * @param iProduct
     */
    public static BigDecimal getAverageSellingPrice(SSProduct iProduct) {
        return getAverageSellingPrice(iProduct, null, null);
    }

    /**
     *
     * @param iProduct
     * @param iLocalFrom
     * @param iLocalTo
     */
    public static BigDecimal getAverageSellingPrice(SSProduct iProduct, LocalDate iLocalFrom, LocalDate iLocalTo) {
        List<SSInvoice>       iInvoices = se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices();
        List<SSCreditInvoice> iCreditInvoices = se.swedsoft.bookkeeping.data.system.SSSalesContext.getCreditInvoices();

        BigDecimal iSum = new BigDecimal(0);
        Integer    iCount = 0;

        for (SSInvoice iInvoice : iInvoices) {
            if (iLocalFrom == null || iLocalTo == null
                    || SSInvoiceMath.inPeriod(iInvoice, iLocalFrom, iLocalTo)) {

                List<SSSaleRow> iRows = SSInvoiceMath.getRowsForProduct(iInvoice, iProduct);

                for (SSSaleRow iRow : iRows) {
                    Integer    iQuantity = iRow.getQuantity();
                    BigDecimal iUnitprice = iRow.getUnitprice();
                    BigDecimal iDiscount = iRow.getNormalizedDiscount();

                    if (iQuantity == null || iUnitprice == null) {
                        continue;
                    }

                    BigDecimal iDecimalQuantity = quantityToDecimal(iQuantity);
                    BigDecimal iValue = iUnitprice.multiply(iDecimalQuantity);

                    if (iDiscount != null) {
                        iValue = iValue.subtract(iValue.multiply(iDiscount));
                    }

                    iValue = SSInvoiceMath.convertToLocal(iInvoice, iValue);

                    iSum = iSum.add(iValue);

                    iCount = iCount + iQuantity;
                }

            }
        }
        for (SSCreditInvoice iCreditInvoice : iCreditInvoices) {
            if (iLocalFrom == null || iLocalTo == null
                    || SSCreditInvoiceMath.inPeriod(iCreditInvoice, iLocalFrom, iLocalTo)) {

                List<SSSaleRow> iRows = SSCreditInvoiceMath.getRowsForProduct(
                        iCreditInvoice, iProduct);

                for (SSSaleRow iRow : iRows) {
                    Integer    iQuantity = iRow.getQuantity();
                    BigDecimal iUnitprice = iRow.getUnitprice();
                    BigDecimal iDiscount = iRow.getNormalizedDiscount();

                    if (iQuantity == null || iUnitprice == null) {
                        continue;
                    }

                    BigDecimal iDecimalQuantity = quantityToDecimal(iQuantity);
                    BigDecimal iValue = iUnitprice.multiply(iDecimalQuantity);

                    if (iDiscount != null) {
                        iValue = iValue.subtract(iValue.multiply(iDiscount));
                    }

                    iValue = SSCreditInvoiceMath.convertToLocal(iCreditInvoice, iValue);

                    iSum = iSum.subtract(iValue);

                    iCount = iCount - iQuantity;
                }
            }
        }

        if (iCount == 0) {
            return iProduct.getSellingPrice();
        }

        if (iSum.signum() == 0) {
            return iSum;
        }

        return iSum.divide(new BigDecimal(iCount), 20, RoundingMode.HALF_UP);
    }

}
