/*
 * ====================================================================
 *  FILE     : TransactionDAO.java   (package dao)
 *  PURPOSE  : SQL for two tables:
 *               transactions - history of every deposit/withdraw/transfer
 *               alerts       - suspicious activity found by the fraud thread
 *
 *  CONCEPTS USED
 *    1. DAO pattern, PreparedStatement, try-with-resources
 *    2. JDBC transaction support (add() receives a Connection)
 *    3. Collections - List<String[]>
 *
 *  WHY String[] INSTEAD OF A NEW CLASS?
 *    A statement row is only displayed in a table and never changed, so a
 *    simple String array is enough. It keeps the project small and simple.
 * ====================================================================
 */
package credence.dao;

import credence.db.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAO {

    // ===== INSERT : write one line in the account history =====
    // The Connection comes from BankService so this insert is part of the same
    // database transaction as the balance update (both saved, or both undone).
    public void add(Connection con, long accNo, String type, double amount,
                    double balanceAfter, String note) throws SQLException {
        String sql = "INSERT INTO transactions(acc_no, type, amount, balance_after, note) VALUES(?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, accNo);
            ps.setString(2, type);
            ps.setDouble(3, amount);
            ps.setDouble(4, balanceAfter);
            ps.setString(5, note);
            ps.executeUpdate();
        }
    }

    // ===== SELECT : statement of one account (newest first) =====
    // each row is {time, type, amount, balance after, note}
    public List<String[]> findByAccount(long accNo) throws SQLException {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE acc_no = ? ORDER BY id DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, accNo);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new String[]{rs.getString("txn_time"), rs.getString("type"),
                        String.format("%.2f", rs.getDouble("amount")),         // 2 decimal places
                        String.format("%.2f", rs.getDouble("balance_after")),
                        rs.getString("note")});
            }
        }
        return list;
    }

    // ===== INSERT : save a fraud alert (called by FraudWatchThread) =====
    public void addAlert(long accNo, String message) throws SQLException {
        String sql = "INSERT INTO alerts(acc_no, message) VALUES(?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, accNo);
            ps.setString(2, message);
            ps.executeUpdate();
        }
    }

    // ===== SELECT : all alerts for the admin screen =====
    // each row is {id, accNo, message, time}
    public List<String[]> findAlerts() throws SQLException {
        List<String[]> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM alerts ORDER BY id DESC")) {
            while (rs.next()) {
                list.add(new String[]{rs.getString("id"), rs.getString("acc_no"),
                        rs.getString("message"), rs.getString("created_on")});
            }
        }
        return list;
    }
}
