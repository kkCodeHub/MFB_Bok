package se.swedsoft.bookkeeping.calc.math;


import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;

import java.util.Map;
import java.util.function.Supplier;


/**
 * Resolves the default account to use for a row when the product itself
 * has no account of its own configured.
 *
 * Resolution order:
 * 1. The document's own default account (e.g. "Konton och moms" / "Konton"-fliken
 *    for the invoice/order/purchase order currently being edited).
 * 2. The company's default account (Företagsinställningar, sida 5 "Konton").
 * 3. A hard coded fallback account number.
 */
public final class SSDefaultAccountMath {

    private SSDefaultAccountMath() {}

    /**
     * Resolves the account number to use for a row. Reads the company's
     * default account from the live {@code SSCompanyYearContext}.
     *
     * @param pProductAccountNr    the account number taken from the product, may be {@code null}
     * @param pDocumentDefaults    supplier for the currently edited document's own default accounts, may be {@code null}
     * @param pDefaultAccount      which default account to resolve (Sales/Purchases)
     * @param pHardcodedFallback   the account number to use if no other account could be resolved
     * @return the resolved account number, never {@code null}
     */
    public static Integer resolveAccountNr(Integer pProductAccountNr,
                                            Supplier<Map<SSDefaultAccount, Integer>> pDocumentDefaults,
                                            SSDefaultAccount pDefaultAccount,
                                            int pHardcodedFallback) {
        return resolveAccountNr(pProductAccountNr, pDocumentDefaults, pDefaultAccount,
                () -> {
                    SSNewCompany iCompany = SSCompanyYearContext.getCurrentCompany();

                    return iCompany == null ? null : iCompany.getDefaultAccount(pDefaultAccount);
                },
                pHardcodedFallback);
    }

    /**
     * Resolves the account number to use for a row. Overload that takes the
     * company's default account as a supplier, making the resolution logic
     * testable without a live {@code SSCompanyYearContext}.
     *
     * @param pProductAccountNr    the account number taken from the product, may be {@code null}
     * @param pDocumentDefaults    supplier for the currently edited document's own default accounts, may be {@code null}
     * @param pDefaultAccount      which default account to resolve (Sales/Purchases)
     * @param pCompanyAccountNr    supplier for the company's default account, may be {@code null}
     * @param pHardcodedFallback   the account number to use if no other account could be resolved
     * @return the resolved account number, never {@code null}
     */
    public static Integer resolveAccountNr(Integer pProductAccountNr,
                                            Supplier<Map<SSDefaultAccount, Integer>> pDocumentDefaults,
                                            SSDefaultAccount pDefaultAccount,
                                            Supplier<Integer> pCompanyAccountNr,
                                            int pHardcodedFallback) {
        // 1. The product already has its own account configured.
        if (pProductAccountNr != null) {
            return pProductAccountNr;
        }

        // 2. The document's own default account (e.g. flik "Konton och moms" -> Försäljning).
        if (pDocumentDefaults != null) {
            Map<SSDefaultAccount, Integer> iDocumentDefaults = pDocumentDefaults.get();

            if (iDocumentDefaults != null && iDocumentDefaults.get(pDefaultAccount) != null) {
                return iDocumentDefaults.get(pDefaultAccount);
            }
        }

        // 3. Företagsinställningar, sida 5 "Konton".
        if (pCompanyAccountNr != null) {
            Integer iCompanyAccountNr = pCompanyAccountNr.get();

            if (iCompanyAccountNr != null) {
                return iCompanyAccountNr;
            }
        }

        // 4. Hard coded fallback.
        return pHardcodedFallback;
    }
}
