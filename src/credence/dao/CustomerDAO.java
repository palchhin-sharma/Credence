/*
 * ====================================================================
 *  FILE     : CustomerDAO.java   (package dao)
 *  PURPOSE  : All SQL queries related to customers (and admin login).
 *
 *  CONCEPTS USED
 *    1. DAO pattern (Data Access Object)
 *    2. JDBC with PreparedStatement
 *    3. try-with-resources (auto closing of connection)
 *    4. Collections (List / ArrayList)
 *
 *  WHY A DAO CLASS?
 *    All SQL is kept in the DAO classes. The screens (UI) and the rules
 *    (service) never write SQL. If the table changes, we fix only the DAO.
 *
 *  WHY PreparedStatement (the ? marks)?
 *    The user's text is sent separately from the SQL command, so a hacker
 *    cannot break the query by typing SQL in the text box (SQL injection).
 * ====================================================================
 */
package credence.dao;

import credence.db.DBConnection;
import credence.model.Customer;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    // ===== INSERT : save a new customer =====
    public int add(Customer c) throws SQLException {
        String sql = "INSERT INTO customers(name, email, phone, password) VALUES(?,?,?,?)";

        // try-with-resources: the connection and statement are closed automatically,
        // even if an error comes. This avoids "too many open connections".
        // RETURN_GENERATED_KEYS asks MySQL to give back the new AUTO_INCREMENT id.
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getName());           // 1st ? = name
            ps.setString(2, c.getEmail());          // 2nd ? = email
            ps.setString(3, c.getPhone());
            ps.setString(4, c.getPasswordHash());   // only the hash is saved
            ps.executeUpdate();                     // executeUpdate = INSERT/UPDATE/DELETE
            ResultSet rs = ps.getGeneratedKeys();
            rs.next();
            return rs.getInt(1);
        }
    }

    // ===== SELECT : find one customer by email =====
    // returns null when the email is not found
    public Customer findByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM customers WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();   // executeQuery = SELECT
            if (rs.next()) {
                return build(rs);
            }
            return null;
        }
    }

    // ===== SELECT : all customers (used by the admin screen) =====
    public List<Customer> findAll() throws SQLException {
        List<Customer> list = new ArrayList<>();   // List grows automatically, unlike an array
        String sql = "SELECT * FROM customers ORDER BY id";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {            // rs.next() moves to the next row
                list.add(build(rs));
            }
        }
        return list;
    }

    // ===== UPDATE : wrong password counter =====
    public void setFailedAttempts(int id, int attempts) throws SQLException {
        String sql = "UPDATE customers SET failed_attempts = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, attempts);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // ===== UPDATE : lock or unlock a customer =====
    // The counter is reset to 0 each time, so an unlocked customer gets 3 fresh tries.
    public void setLocked(int id, boolean locked) throws SQLException {
        String sql = "UPDATE customers SET locked = ?, failed_attempts = 0 WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, locked);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // ===== ADMIN LOGIN =====
    // true if a row with this username AND password hash exists in the admins table
    public boolean adminLogin(String username, String passwordHash) throws SQLException {
        String sql = "SELECT id FROM admins WHERE username = ? AND password = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            return ps.executeQuery().next();
        }
    }

    // ===== HELPER : convert one database row into a Customer object =====
    // WHY: this code is needed in two methods, so we write it once (no repetition).
    private Customer build(ResultSet rs) throws SQLException {
        return new Customer(rs.getInt("id"), rs.getString("name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("password"),
                rs.getInt("failed_attempts"), rs.getBoolean("locked"));
    }
}
