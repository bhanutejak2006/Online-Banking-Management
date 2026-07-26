package com.bank.dao;

import com.bank.db.DBConnection;
import com.bank.util.PasswordUtil;

import java.sql.*;

public class AdminDAO {

    /** Returns true if username/password match a row in the admins table. */
    public boolean login(String username, String plainPassword) throws SQLException {
        String sql = "SELECT password FROM admins WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return PasswordUtil.matches(plainPassword, rs.getString("password"));
                }
            }
        }
        return false;
    }

    public boolean addAdmin(String username, String plainPassword, String fullName) throws SQLException {
        String sql = "INSERT INTO admins (username, password, full_name) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, PasswordUtil.hash(plainPassword));
            ps.setString(3, fullName);
            return ps.executeUpdate() > 0;
        }
    }
}
