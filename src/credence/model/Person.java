/*
 * ====================================================================
 *  FILE     : Person.java   (package model)
 *  PURPOSE  : Parent class that holds the details common to every person.
 *
 *  CONCEPTS USED
 *    1. Abstract class   - we never create a plain "Person", only a Customer
 *    2. Encapsulation    - fields are private, access only through getters
 *    3. Inheritance      - Customer extends this class
 *
 *  WHY?
 *    id, name, email and phone are needed by every kind of user.
 *    Writing them once here avoids repeating the same code (code reuse).
 * ====================================================================
 */
package credence.model;

public abstract class Person {

    // ===== ENCAPSULATION: private data =====
    // Nobody outside can change these directly. This protects the data.
    private int id;
    private String name;
    private String email;
    private String phone;

    // ===== CONSTRUCTOR =====
    // child classes call this using super(...)
    public Person(int id, String name, String email, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    // ===== GETTERS (read-only access) =====
    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }

    // ===== ABSTRACT METHOD =====
    // WHY: the parent cannot know the role, so every child MUST write its own version.
    public abstract String getRole();
}
