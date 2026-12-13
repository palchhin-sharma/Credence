/*
 * ====================================================================
 *  FILE     : InsufficientBalanceException.java   (package exception)
 *  PURPOSE  : Our own (custom) exception for "not enough money".
 *
 *  CONCEPT USED : Custom Exception  (extends Exception)
 *
 *  WHY A CUSTOM EXCEPTION?
 *    Java has no built-in exception for a banking rule like minimum balance.
 *    Making our own gives a meaningful name, and because it extends Exception
 *    (a CHECKED exception) the compiler FORCES every caller to handle it.
 *    This way a withdrawal can never silently break the minimum balance rule.
 * ====================================================================
 */
package credence.exception;

public class InsufficientBalanceException extends Exception {

    // We only pass the message to the parent class (super).
    // The message is shown to the user in a popup.
    public InsufficientBalanceException(String message) {
        super(message);
    }
}
