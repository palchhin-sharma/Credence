/*
 * ====================================================================
 *  FILE     : LoanDAO.java   (package dao)
 *  PURPOSE  : All SQL queries for the loans table.
 *
 *  CONCEPTS USED
 *    1. DAO pattern and PreparedStatement
 *    2. Code reuse with a private helper method (query)
 *    3. Collections - List<Loan>
 * ====================================================================
 */
package credence.dao;

import credence.db.DBConnection;
import credence.model.Loan;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LoanDAO {

    // ===== INSERT : new loan request (status becomes PENDING by default in MySQL) =====
    public void add(int customerId, long accNo, double amount, int years) throws SQLException {
        String sql = "INSERT INTO loans(customer_id, acc_no, amount, years) VALUES(?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setLong(2, accNo);
            ps.setDouble(3, amount);
            ps.setInt(4, years);
            ps.executeUpdate();
        }
    }

    // ===== SELECT : loans of one customer =====
    public List<Loan> findByCustomer(int customerId) throws SQLException {
        return query("SELECT * FROM loans WHERE customer_id = " + customerId + " ORDER BY id DESC");
    }

    // ===== SELECT : all loans (admin screen) =====
    public List<Loan> findAll() throws SQLException {
        return query("SELECT * FROM loans ORDER BY id DESC");
    }

    // ===== SELECT : one loan by id (null if not found) =====
    public Loan findById(int id) throws SQLException {
        List<Loan> list = query("SELECT * FROM loans WHERE id = " + id);
        if (list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    // ===== UPDATE : PENDING -> APPROVED or REJECTED =====
    public void updateStatus(int id, String status) throws SQLException {
        String sql = "UPDATE loans SET status = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // ===== HELPER : runs a SELECT and converts every row into a Loan object =====
    // WHY: three methods above need the same loop, so it is written only once.
    // SAFE because only int numbers from our own code are added to the SQL,
    // never text typed by the user.
    private List<Loan> query(String sql) throws SQLException {
        List<Loan> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Loan(rs.getInt("id"), rs.getInt("customer_id"),
                        rs.getLong("acc_no"), rs.getDouble("amount"),
                        rs.getInt("years"), rs.getString("status"),
                        rs.getString("applied_on")));
            }
        }
        return list;
    }
}
