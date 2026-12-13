/*
 * ====================================================================
 *  FILE     : Transactable.java   (package interfaces)
 *  PURPOSE  : A rule (contract) for anything that can hold money.
 *
 *  CONCEPT USED : Interface  (100% abstraction)
 *
 *  WHY AN INTERFACE?
 *    An interface only says WHAT must be done (deposit, withdraw),
 *    not HOW. The class Account implements it and writes the actual code.
 *    Tomorrow if we add a "Wallet" or "FixedDeposit" class, it must also
 *    follow the same two methods.
 * ====================================================================
 */
package credence.interfaces;

import credence.exception.InsufficientBalanceException;

public interface Transactable {

    // put money in
    void deposit(double amount);

    // take money out. 'throws' warns the caller that the balance may be too low.
    void withdraw(double amount) throws InsufficientBalanceException;
}
