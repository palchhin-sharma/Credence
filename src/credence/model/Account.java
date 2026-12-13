/*
 * ====================================================================
 *  FILE     : Account.java   (package model)
 *  PURPOSE  : Parent class for all bank accounts. It contains the common
 *             deposit and withdraw logic.
 *
 *  CONCEPTS USED
 *    1. Abstract class   - a plain "Account" does not exist, it is always
 *                          Savings or Current
 *    2. Interface        - implements Transactable
 *    3. Polymorphism     - getType() and getMinBalance() are written
 *                          differently by every child class
 *    4. protected fields - children can use them directly
 *    5. Exception handling - throws our custom exception
 *
 *  THIS CLASS HOLDS THE BUSINESS RULES, not the screen and not the SQL.
 *  That is good design: each class has only one job.
 * ====================================================================
 */
package credence.model;

import credence.exception.InsufficientBalanceException;
import credence.interfaces.Transactable;

public abstract class Account implements Transactable {

    // protected = visible to this class and to its children (Savings, Current)
    protected long accNo;
    protected int customerId;
    protected double balance;

    public Account(long accNo, int customerId, double balance) {
        this.accNo = accNo;
        this.customerId = customerId;
        this.balance = balance;
    }

    public long getAccNo() { return accNo; }
    public int getCustomerId() { return customerId; }
    public double getBalance() { return balance; }

    // ===== ABSTRACT METHODS (POLYMORPHISM) =====
    // WHY: each account type answers these in its own way.
    // The rest of the project just calls account.getMinBalance() and
    // Java automatically picks the right version at run time.
    public abstract String getType();
    public abstract double getMinBalance();

    // ===== DEPOSIT =====
    @Override
    public void deposit(double amount) {
        // validation: a deposit of zero or a negative number makes no sense
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        balance = balance + amount;
    }

    // ===== WITHDRAW =====
    @Override
    public void withdraw(double amount) throws InsufficientBalanceException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        // BUSINESS RULE: after withdrawing, the balance must not go below the minimum.
        // getMinBalance() is 500 for Savings and 0 for Current (polymorphism).
        if (balance - amount < getMinBalance()) {
            throw new InsufficientBalanceException(
                "Not enough balance. You must keep at least Rs." + getMinBalance() + " in a "
                + getType() + " account.");
        }
        balance = balance - amount;
    }
}
