package com.bank.dao;

import com.bank.db.DBConnection;
import com.bank.model.TransactionRecord;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAO {

    /** Full transaction history for an account, most recent first. */
    public List<TransactionRecord> getHistory(int accountId) throws SQLException {
        return getHistory(accountId, Integer.MAX_VALUE);
    }

    /** Mini statement: last N transactions for an account. */
    public List<TransactionRecord> getHistory(int accountId, int limit) throws SQLException {
        List<TransactionRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE account_id = ? ORDER BY transaction_date DESC, transaction_id DESC LIMIT ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<TransactionRecord> findAll() throws SQLException {
        List<TransactionRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions ORDER BY transaction_date DESC, transaction_id DESC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    private TransactionRecord mapRow(ResultSet rs) throws SQLException {
        TransactionRecord t = new TransactionRecord();
        t.setTransactionId(rs.getInt("transaction_id"));
        t.setAccountId(rs.getInt("account_id"));
        t.setType(rs.getString("type"));
        t.setAmount(rs.getBigDecimal("amount"));
        t.setBalanceAfter(rs.getBigDecimal("balance_after"));
        t.setDescription(rs.getString("description"));
        t.setRelatedAccount(rs.getString("related_account"));
        t.setTransactionDate(rs.getTimestamp("transaction_date"));
        return t;
    }
}
