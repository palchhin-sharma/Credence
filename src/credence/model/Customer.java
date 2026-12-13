/*
 * ====================================================================
 *  FILE     : Customer.java   (package model)
 *  PURPOSE  : Represents one bank customer (one row of the customers table).
 *
 *  CONCEPTS USED
 *    1. Inheritance            - extends Person
 *    2. Constructor overloading - two constructors with different parameters
 *    3. Method overriding      - getRole()
 *    4. Encapsulation          - private fields + getters
 * ====================================================================
 */
package credence.model;

public class Customer extends Person {

    // extra details that only a customer has
    private String passwordHash;   // we store the hash, never the real password
    private int failedAttempts;    // wrong password counter (for the 3-attempt lock)
    private boolean locked;        // true = admin must unlock this customer

    // ===== CONSTRUCTOR 1 : for a NEW customer =====
    // id is 0 because MySQL will create the id (AUTO_INCREMENT).
    public Customer(String name, String email, String phone, String passwordHash) {
        super(0, name, email, phone);   // super = call the parent (Person) constructor
        this.passwordHash = passwordHash;
    }

    // ===== CONSTRUCTOR 2 : for a customer READ FROM DATABASE =====
    // WHY two constructors (overloading): the same class is created in two situations
    // (registering and loading), and each situation has different data available.
    public Customer(int id, String name, String email, String phone,
                    String passwordHash, int failedAttempts, boolean locked) {
        super(id, name, email, phone);
        this.passwordHash = passwordHash;
        this.failedAttempts = failedAttempts;
        this.locked = locked;
    }

    public String getPasswordHash() { return passwordHash; }
    public int getFailedAttempts() { return failedAttempts; }
    public boolean isLocked() { return locked; }

    // ===== METHOD OVERRIDING =====
    // We fill the abstract method that the parent class left empty.
    @Override
    public String getRole() {
        return "Customer";
    }
}
