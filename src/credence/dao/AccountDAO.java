/*
 * ====================================================================
 *  FILE     : AccountDAO.java   (package dao)
 *  PURPOSE  : All SQL queries for the accounts table.
 *
 *  CONCEPTS USED
 *    1. DAO pattern and PreparedStatement
 *    2. Polymorphism in build()   - one method returns Savings OR Current
 *    3. JDBC TRANSACTION support  - create() and updateBalance() receive the
 *       Connection from outside (see explanation below)
 *
 *  WHY DO create() AND updateBalance() TAKE A Connection PARAMETER?
 *    Example: a money transfer changes TWO accounts and adds TWO history rows.
 *    All four steps must succeed together or none should happen. For this,
 *    BankService opens ONE connection, turns off auto-commit, calls these
 *    methods with that same connection, and finally commits (or rolls back).
 * ====================================================================
 */
package credence.dao;

import credence.db.DBConnection;
import credence.model.Account;
import credence.model.CurrentAccount;
import credence.model.SavingsAccount;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AccountDAO {

    // ===== INSERT : create a new account, returns the new account number =====
    public long create(Connection con, int customerId, String type, double opening) throws SQLException {
        String sql = "INSERT INTO accounts(customer_id, type, balance) VALUES(?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, customerId);
            ps.setString(2, type);
            ps.setDouble(3, opening);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();   // MySQL creates the account number
            rs.next();
            return rs.getLong(1);
        }
    }

    // ===== SELECT : one account by number (null if not found) =====
    public Account find(long accNo) throws SQLException {
        String sql = "SELECT * FROM accounts WHERE acc_no = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, accNo);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return build(rs);
            }
            return null;
        }
    }

    // ===== SELECT : all accounts of one customer =====
    public List<Account> findByCustomer(int customerId) throws SQLException {
        List<Account> list = new ArrayList<>();
        String sql = "SELECT * FROM accounts WHERE customer_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(build(rs));
            }
        }
        return list;
    }

    // ===== SELECT : every account in the bank (interest thread + admin summary) =====
    public List<Account> findAll() throws SQLException {
        List<Account> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM accounts")) {
            while (rs.next()) {
                list.add(build(rs));
            }
        }
        return list;
    }

    // ===== UPDATE : save the new balance =====
    // uses the connection given by the service (so it can be rolled back together)
    public void updateBalance(Connection con, long accNo, double balance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE acc_no = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, balance);
            ps.setLong(2, accNo);
            ps.executeUpdate();
        }
    }

    // ===== POLYMORPHISM : right object for the right type =====
    // The method returns the PARENT type (Account), but the real object inside
    // is SavingsAccount or CurrentAccount depending on the 'type' column.
    // The rest of the project does not need to care which one it is.
    private Account build(ResultSet rs) throws SQLException {
        long accNo = rs.getLong("acc_no");
        int customerId = rs.getInt("customer_id");
        double balance = rs.getDouble("balance");
        if (rs.getString("type").equals("SAVINGS")) {
            return new SavingsAccount(accNo, customerId, balance);
        }
        return new CurrentAccount(accNo, customerId, balance);
    }
}
