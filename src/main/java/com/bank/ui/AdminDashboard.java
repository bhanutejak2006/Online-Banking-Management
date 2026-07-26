package com.bank.ui;

import com.bank.dao.AccountDAO;
import com.bank.dao.TransactionDAO;
import com.bank.model.Account;
import com.bank.model.TransactionRecord;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import com.bank.db.DBConnection;

public class AdminDashboard extends JFrame {

    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    private DefaultTableModel usersModel;
    private DefaultTableModel accountsModel;
    private DefaultTableModel transactionsModel;

    public AdminDashboard(String adminUsername) {
        setTitle("Bank Management System - Admin Panel (" + adminUsername + ")");
        setSize(950, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        buildUI();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Users", buildUsersPanel());
        tabs.addTab("Accounts", buildAccountsPanel());
        tabs.addTab("Transactions", buildTransactionsPanel());
        add(tabs, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        bottomBar.add(logoutBtn);
        add(bottomBar, BorderLayout.SOUTH);

        loadUsers();
        loadAccounts();
        loadTransactions();
    }

    // ---------------------------------------------------------------
    // Users tab
    // ---------------------------------------------------------------
    private JPanel buildUsersPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        usersModel = new DefaultTableModel(new String[]{"User ID", "Username", "Full Name", "Email", "Phone"}, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(usersModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadUsers());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(refreshBtn);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }

    private void loadUsers() {
        usersModel.setRowCount(0);
        String sql = "SELECT user_id, username, full_name, email, phone FROM users ORDER BY user_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                usersModel.addRow(new Object[]{
                        rs.getInt("user_id"), rs.getString("username"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("phone")
                });
            }
        } catch (SQLException e) {
            showError(e);
        }
    }

    // ---------------------------------------------------------------
    // Accounts tab
    // ---------------------------------------------------------------
    private JPanel buildAccountsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        accountsModel = new DefaultTableModel(new String[]{"Account ID", "Account Number", "User ID", "Type", "Balance", "Status"}, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(accountsModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshBtn = new JButton("Refresh");
        JButton blockBtn = new JButton("Block Selected");
        JButton unblockBtn = new JButton("Unblock Selected");
        south.add(blockBtn);
        south.add(unblockBtn);
        south.add(refreshBtn);
        panel.add(south, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> loadAccounts());
        blockBtn.addActionListener(e -> changeSelectedAccountStatus(table, "BLOCKED"));
        unblockBtn.addActionListener(e -> changeSelectedAccountStatus(table, "ACTIVE"));

        return panel;
    }

    private void changeSelectedAccountStatus(JTable table, String status) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an account row first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int accountId = (int) accountsModel.getValueAt(row, 0);
        try {
            accountDAO.setStatus(accountId, status);
            loadAccounts();
            JOptionPane.showMessageDialog(this, "Account status updated to " + status + ".", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void loadAccounts() {
        accountsModel.setRowCount(0);
        try {
            List<Account> accounts = accountDAO.findAll();
            for (Account a : accounts) {
                accountsModel.addRow(new Object[]{
                        a.getAccountId(), a.getAccountNumber(), a.getUserId(),
                        a.getAccountType(), a.getBalance(), a.getStatus()
                });
            }
        } catch (SQLException e) {
            showError(e);
        }
    }

    // ---------------------------------------------------------------
    // Transactions tab
    // ---------------------------------------------------------------
    private JPanel buildTransactionsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        transactionsModel = new DefaultTableModel(new String[]{"Txn ID", "Account ID", "Type", "Amount", "Balance After", "Description", "Related Account", "Date"}, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(transactionsModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadTransactions());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(refreshBtn);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }

    private void loadTransactions() {
        transactionsModel.setRowCount(0);
        try {
            List<TransactionRecord> records = transactionDAO.findAll();
            for (TransactionRecord t : records) {
                transactionsModel.addRow(new Object[]{
                        t.getTransactionId(), t.getAccountId(), t.getType(), t.getAmount(),
                        t.getBalanceAfter(), t.getDescription(),
                        t.getRelatedAccount() == null ? "-" : t.getRelatedAccount(),
                        t.getTransactionDate()
                });
            }
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void showError(SQLException e) {
        JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
