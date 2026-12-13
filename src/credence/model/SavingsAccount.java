/*
 * ====================================================================
 *  FILE     : SavingsAccount.java   (package model)
 *  PURPOSE  : A savings account: needs minimum balance and earns interest.
 *
 *  CONCEPTS USED
 *    1. Inheritance             - extends Account
 *    2. Interface               - implements InterestBearing
 *    3. Method overriding       - getType(), getMinBalance()
 *    4. static final constant   - the interest rate
 *
 *  Java allows only ONE parent class, but MANY interfaces. That is why
 *  "extends Account implements InterestBearing" is written together.
 * ====================================================================
 */
package credence.model;

import credence.interfaces.InterestBearing;

public class SavingsAccount extends Account implements InterestBearing {

    // static final = one fixed value shared by all savings accounts
    private static final double RATE = 4.0;   // percent per year

    public SavingsAccount(long accNo, int customerId, double balance) {
        super(accNo, customerId, balance);
    }

    @Override
    public String getType() { return "SAVINGS"; }

    // savings account must always keep Rs.500
    @Override
    public double getMinBalance() { return 500; }

    @Override
    public double getInterestRate() { return RATE; }

    // ===== MONTHLY INTEREST =====
    // formula: balance x rate / 12 months / 100
    // Math.round(x * 100) / 100.0 keeps only 2 decimal places (paise).
    @Override
    public double calculateInterest() {
        double interest = balance * RATE / 12 / 100;
        return Math.round(interest * 100) / 100.0;
    }
}
