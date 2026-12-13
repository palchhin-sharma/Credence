/*
 * ====================================================================
 *  FILE     : DBConnection.java   (package db)
 *  PURPOSE  : Gives a connection to the MySQL database.
 *
 *  CONCEPTS USED HERE
 *    1. JDBC (Java Database Connectivity)  - DBMS
 *    2. static block and static method     - OOP
 *
 *  WHY A SEPARATE CLASS?
 *    The URL, user name and password are written only here.
 *    If the MySQL password changes, we edit ONE place, not 10 files.
 * ====================================================================
 */
package credence.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    // ===== DATABASE DETAILS (change USER and PASSWORD to your own) =====
    // final = value can never change while the program runs.
    private static final String URL = "jdbc:mysql://localhost:3306/credence_db";
    private static final String USER = "root";
    private static final String PASSWORD = "Pal@2108";

    // ===== STATIC BLOCK =====
    // WHY: It runs only ONCE, when the class is loaded for the first time.
    // Here we load the MySQL driver so JDBC knows how to talk to MySQL.
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println("MySQL driver jar not found. Put it in the lib folder.");
        }
    }

    // ===== GET CONNECTION =====
    // WHY static: we can call DBConnection.getConnection() without creating an object.
    // Every DAO class calls this method whenever it needs to run an SQL query.
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
