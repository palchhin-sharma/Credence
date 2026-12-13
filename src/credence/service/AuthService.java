/*
 * ====================================================================
 *  FILE     : AuthService.java   (package service)
 *  PURPOSE  : Business rules for REGISTER and LOGIN.
 *
 *  CONCEPTS USED
 *    1. Layered design  - UI -> Service -> DAO -> Database
 *    2. Exception handling - different exceptions for different problems
 *    3. Hashing         - passwords are compared as hashes
 *    4. Producer side of the BlockingQueue (sends a fraud alert)
 *
 *  WHY A SERVICE CLASS?
 *    The login screen only collects the text. The RULES (3 wrong attempts
 *    lock the account, validate phone, duplicate email...) live here, so
 *    they are in one place and not mixed with screen code or SQL.
 * ====================================================================
 */
package credence.service;

import credence.dao.CustomerDAO;
import credence.model.Customer;
import credence.util.Validator;

public class AuthService {

    // final constant: customer is locked after this many wrong passwords
    private static final int MAX_TRIES = 3;

    private CustomerDAO customerDAO = new CustomerDAO();

    // ===== REGISTER A NEW CUSTOMER =====
    public void register(String name, String email, String phone, String password) throws Exception {

        // Step 1: validate every field using the Validator class.
        // Each failure throws an exception; the screen catches it and shows the message.
        if (!Validator.isValidName(name)) {
            throw new IllegalArgumentException("Name must have at least 3 letters");
        }
        if (!Validator.isValidEmail(email)) {
            throw new IllegalArgumentException("Enter a valid email");
        }
        if (!Validator.isValidPhone(phone)) {
            throw new IllegalArgumentException("Phone must be 10 digits and start with 6-9");
        }
        if (!Validator.isValidPassword(password)) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }

        // Step 2: one email = one customer
        if (customerDAO.findByEmail(email) != null) {
            throw new IllegalArgumentException("This email is already registered");
        }

        // Step 3: save. Only the HASH of the password goes to the database.
        Customer c = new Customer(name.trim(), email.trim(), phone, Validator.hashPassword(password));
        customerDAO.add(c);
    }

    // ===== CUSTOMER LOGIN (with 3-attempt lock) =====
    public Customer login(String email, String password) throws Exception {

        Customer c = customerDAO.findByEmail(email);
        if (c == null) {
            throw new IllegalArgumentException("No customer found with this email");
        }

        // a locked customer is stopped here, even with the correct password
        if (c.isLocked()) {
            throw new IllegalStateException("Your account is locked. Please contact the bank admin.");
        }

        // compare the HASH of the typed password with the saved hash
        if (!c.getPasswordHash().equals(Validator.hashPassword(password))) {

            int tries = c.getFailedAttempts() + 1;
            customerDAO.setFailedAttempts(c.getId(), tries);   // remember the wrong try in the DB

            if (tries >= MAX_TRIES) {
                customerDAO.setLocked(c.getId(), true);

                // PRODUCER: put a message in the queue. FraudWatchThread (the consumer)
                // will save it in the alerts table. Account number 0 = "not about an account".
                BankService.alertQueue.add(new String[]{"0",
                        "Customer " + c.getEmail() + " locked after 3 wrong passwords"});

                throw new IllegalStateException("Too many wrong attempts. Your account is now locked.");
            }
            throw new IllegalArgumentException("Wrong password. Attempts left: " + (MAX_TRIES - tries));
        }

        // correct password: forgive the earlier wrong attempts
        customerDAO.setFailedAttempts(c.getId(), 0);
        return c;
    }

    // ===== ADMIN LOGIN =====
    // returns the admin username if correct
    public String adminLogin(String username, String password) throws Exception {
        if (!customerDAO.adminLogin(username, Validator.hashPassword(password))) {
            throw new IllegalArgumentException("Wrong admin username or password");
        }
        return username;
    }
}
