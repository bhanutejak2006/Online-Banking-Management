package com.bank.dao;

import com.bank.db.DBConnection;
import com.bank.model.User;
import com.bank.util.PasswordUtil;

import java.sql.*;

public class UserDAO {

    /** Registers a new user. Returns the generated user_id, or -1 if username already exists. */
    public int registerUser(User user, String plainPassword) throws SQLException {
        if (findByUsername(user.getUsername()) != null) {
            return -1; // username taken
        }
        String sql = "INSERT INTO users (username, password, full_name, email, phone) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, PasswordUtil.hash(plainPassword));
            ps.setString(3, user.getFullName());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getPhone());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return -1;
    }

    /** Returns the User if username/password match, otherwise null. */
    public User login(String username, String plainPassword) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password");
                    if (PasswordUtil.matches(plainPassword, storedHash)) {
                        return mapRow(rs);
                    }
                }
            }
        }
        return null;
    }

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    public boolean changePassword(int userId, String oldPlainPassword, String newPlainPassword) throws SQLException {
        String checkSql = "SELECT password FROM users WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement check = con.prepareStatement(checkSql)) {
            check.setInt(1, userId);
            try (ResultSet rs = check.executeQuery()) {
                if (!rs.next() || !PasswordUtil.matches(oldPlainPassword, rs.getString("password"))) {
                    return false; // old password wrong
                }
            }
            String updateSql = "UPDATE users SET password = ? WHERE user_id = ?";
            try (PreparedStatement update = con.prepareStatement(updateSql)) {
                update.setString(1, PasswordUtil.hash(newPlainPassword));
                update.setInt(2, userId);
                return update.executeUpdate() > 0;
            }
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        return u;
    }
}
