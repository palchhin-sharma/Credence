/*
 * ====================================================================
 *  FILE     : CurrentAccount.java   (package model)
 *  PURPOSE  : A current account for business use: no minimum balance,
 *             but also no interest.
 *
 *  CONCEPTS USED
 *    1. Inheritance          - extends Account
 *    2. Method overriding    - getType(), getMinBalance()
 *    3. Polymorphism         - behaves differently from SavingsAccount
 *                              although both are used as "Account"
 *
 *  NOTE: It does NOT implement InterestBearing, so the InterestThread
 *  will skip this account automatically.
 * ====================================================================
 */
package credence.model;

public class CurrentAccount extends Account {

    public CurrentAccount(long accNo, int customerId, double balance) {
        super(accNo, customerId, balance);
    }

    @Override
    public String getType() { return "CURRENT"; }

    // no minimum balance rule
    @Override
    public double getMinBalance() { return 0; }
}
