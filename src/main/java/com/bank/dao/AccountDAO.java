package com.bank.dao;

import com.bank.db.DBConnection;
import com.bank.model.Account;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AccountDAO {

    /** Creates a new account for a user with an auto-generated account number and an opening balance. */
    public String createAccount(int userId, String accountType, BigDecimal openingBalance) throws SQLException {
        String accountNumber = generateAccountNumber();
        String sql = "INSERT INTO accounts (account_number, user_id, account_type, balance, status) VALUES (?, ?, ?, ?, 'ACTIVE')";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            ps.setInt(2, userId);
            ps.setString(3, accountType);
            ps.setBigDecimal(4, openingBalance);
            ps.executeUpdate();
        }
        return accountNumber;
    }

    private String generateAccountNumber() {
        Random r = new Random();
        long num = 1000000000L + (long) (r.nextDouble() * 8999999999L);
        return String.valueOf(num);
    }

    public Account findByAccountNumber(String accountNumber) throws SQLException {
        String sql = "SELECT * FROM accounts WHERE account_number = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    public List<Account> findByUserId(int userId) throws SQLException {
        List<Account> list = new ArrayList<>();
        String sql = "SELECT * FROM accounts WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Account> findAll() throws SQLException {
        List<Account> list = new ArrayList<>();
        String sql = "SELECT * FROM accounts ORDER BY account_id";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    /** Deposit money into an account. Records a transaction row. */
    public void deposit(String accountNumber, BigDecimal amount, String description) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Account acc = lockAccountForUpdate(con, accountNumber);
                if (acc == null) throw new SQLException("Account not found: " + accountNumber);
                BigDecimal newBalance = acc.getBalance().add(amount);
                updateBalance(con, acc.getAccountId(), newBalance);
                insertTransaction(con, acc.getAccountId(), "DEPOSIT", amount, newBalance, description, null);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /** Withdraw money from an account. Throws SQLException if insufficient funds. */
    public void withdraw(String accountNumber, BigDecimal amount, String description) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Account acc = lockAccountForUpdate(con, accountNumber);
                if (acc == null) throw new SQLException("Account not found: " + accountNumber);
                if (acc.getBalance().compareTo(amount) < 0) {
                    throw new SQLException("Insufficient balance");
                }
                BigDecimal newBalance = acc.getBalance().subtract(amount);
                updateBalance(con, acc.getAccountId(), newBalance);
                insertTransaction(con, acc.getAccountId(), "WITHDRAW", amount, newBalance, description, null);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /** Transfers money from one account to another as a single atomic transaction. */
    public void transfer(String fromAccountNumber, String toAccountNumber, BigDecimal amount, String description) throws SQLException {
        if (fromAccountNumber.equals(toAccountNumber)) {
            throw new SQLException("Cannot transfer to the same account");
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Account from = lockAccountForUpdate(con, fromAccountNumber);
                if (from == null) throw new SQLException("Source account not found");
                if (from.getBalance().compareTo(amount) < 0) throw new SQLException("Insufficient balance");

                Account to = lockAccountForUpdate(con, toAccountNumber);
                if (to == null) throw new SQLException("Destination account not found");

                BigDecimal fromNewBalance = from.getBalance().subtract(amount);
                BigDecimal toNewBalance = to.getBalance().add(amount);

                updateBalance(con, from.getAccountId(), fromNewBalance);
                updateBalance(con, to.getAccountId(), toNewBalance);

                insertTransaction(con, from.getAccountId(), "TRANSFER_OUT", amount, fromNewBalance, description, toAccountNumber);
                insertTransaction(con, to.getAccountId(), "TRANSFER_IN", amount, toNewBalance, description, fromAccountNumber);

                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public boolean setStatus(int accountId, String status) throws SQLException {
        String sql = "UPDATE accounts SET status = ? WHERE account_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, accountId);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------- internal helpers ----------

    private Account lockAccountForUpdate(Connection con, String accountNumber) throws SQLException {
        String sql = "SELECT * FROM accounts WHERE account_number = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    private void updateBalance(Connection con, int accountId, BigDecimal newBalance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE account_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, newBalance);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }

    private void insertTransaction(Connection con, int accountId, String type, BigDecimal amount,
                                    BigDecimal balanceAfter, String description, String relatedAccount) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, type, amount, balance_after, description, related_account) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, type);
            ps.setBigDecimal(3, amount);
            ps.setBigDecimal(4, balanceAfter);
            ps.setString(5, description);
            ps.setString(6, relatedAccount);
            ps.executeUpdate();
        }
    }

    private Account mapRow(ResultSet rs) throws SQLException {
        Account a = new Account();
        a.setAccountId(rs.getInt("account_id"));
        a.setAccountNumber(rs.getString("account_number"));
        a.setUserId(rs.getInt("user_id"));
        a.setAccountType(rs.getString("account_type"));
        a.setBalance(rs.getBigDecimal("balance"));
        a.setStatus(rs.getString("status"));
        return a;
    }
}
