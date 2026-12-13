/*
 * ====================================================================
 *  FILE     : InterestBearing.java   (package interfaces)
 *  PURPOSE  : Marks accounts that earn interest.
 *
 *  CONCEPT USED : Interface  (used as a "capability tag")
 *
 *  WHY A SEPARATE INTERFACE?
 *    Not every account earns interest. Savings account does, Current account
 *    does not. So interest is NOT written in the parent class Account.
 *    Only the classes that need it implement this interface.
 *    The InterestThread later asks "is this account InterestBearing?" using
 *    instanceof, and pays interest only to those accounts.
 * ====================================================================
 */
package credence.interfaces;

public interface InterestBearing {

    // yearly interest rate in percent
    double getInterestRate();

    // interest for one month, calculated on the current balance
    double calculateInterest();
}
