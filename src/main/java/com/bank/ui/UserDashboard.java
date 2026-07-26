package com.bank.ui;

import com.bank.dao.AccountDAO;
import com.bank.dao.TransactionDAO;
import com.bank.dao.UserDAO;
import com.bank.model.Account;
import com.bank.model.TransactionRecord;
import com.bank.model.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class UserDashboard extends JFrame {

    private final User currentUser;
    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final UserDAO userDAO = new UserDAO();

    private JComboBox<String> accountCombo;
    private JLabel balanceLabel;
    private CardLayout cardLayout;
    private JPanel cardPanel;
    private DefaultTableModel historyModel;
    private DefaultTableModel statementModel;

    public UserDashboard(User user) {
        this.currentUser = user;
        setTitle("Bank Management System - Welcome " + user.getFullName());
        setSize(850, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        buildUI();
        refreshAccountCombo();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        // ----- Top bar: account selector + balance -----
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.add(new JLabel("Account:"));
        accountCombo = new JComboBox<>();
        accountCombo.addActionListener(e -> updateBalanceLabel());
        topBar.add(accountCombo);
        balanceLabel = new JLabel("Balance: --");
        balanceLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        topBar.add(Box.createHorizontalStrut(20));
        topBar.add(balanceLabel);
        add(topBar, BorderLayout.NORTH);

        // ----- Left nav -----
        String[] navItems = {"Deposit", "Withdraw", "Transfer", "Transaction History", "Mini Statement", "Change Password"};
        JList<String> navList = new JList<>(navItems);
        navList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        navList.setFont(new Font("SansSerif", Font.PLAIN, 14));
        navList.setFixedCellHeight(40);
        JScrollPane navScroll = new JScrollPane(navList);
        navScroll.setPreferredSize(new Dimension(180, 0));
        add(navScroll, BorderLayout.WEST);

        // ----- Card panel (right side content) -----
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        cardPanel.add(buildDepositPanel(), "Deposit");
        cardPanel.add(buildWithdrawPanel(), "Withdraw");
        cardPanel.add(buildTransferPanel(), "Transfer");
        cardPanel.add(buildHistoryPanel(), "Transaction History");
        cardPanel.add(buildStatementPanel(), "Mini Statement");
        cardPanel.add(buildChangePasswordPanel(), "Change Password");
        add(cardPanel, BorderLayout.CENTER);

        navList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && navList.getSelectedValue() != null) {
                cardLayout.show(cardPanel, navList.getSelectedValue());
            }
        });
        navList.setSelectedIndex(0);

        // ----- Bottom bar: logout -----
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        bottomBar.add(logoutBtn);
        add(bottomBar, BorderLayout.SOUTH);
    }

    private void refreshAccountCombo() {
        accountCombo.removeAllItems();
        try {
            List<Account> accounts = accountDAO.findByUserId(currentUser.getUserId());
            for (Account a : accounts) {
                accountCombo.addItem(a.getAccountNumber());
            }
            if (accountCombo.getItemCount() > 0) {
                accountCombo.setSelectedIndex(0);
            }
            updateBalanceLabel();
        } catch (SQLException e) {
            showError(e);
        }
    }

    private String selectedAccountNumber() {
        return (String) accountCombo.getSelectedItem();
    }

    private void updateBalanceLabel() {
        String accNum = selectedAccountNumber();
        if (accNum == null) {
            balanceLabel.setText("Balance: --");
            return;
        }
        try {
            Account acc = accountDAO.findByAccountNumber(accNum);
            if (acc != null) {
                balanceLabel.setText("Balance: \u20B9 " + acc.getBalance().setScale(2, BigDecimal.ROUND_HALF_UP));
            }
        } catch (SQLException e) {
            showError(e);
        }
    }

    // ---------------------------------------------------------------
    // Deposit
    // ---------------------------------------------------------------
    private JPanel buildDepositPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = defaultGbc();

        JLabel title = sectionTitle("Deposit Money");
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);
        gbc.gridwidth = 1;

        gbc.gridy = 1; gbc.gridx = 0;
        panel.add(new JLabel("Amount:"), gbc);
        JTextField amountField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(amountField, gbc);

        gbc.gridy = 2; gbc.gridx = 0;
        panel.add(new JLabel("Note (optional):"), gbc);
        JTextField noteField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(noteField, gbc);

        JButton depositBtn = new JButton("Deposit");
        gbc.gridy = 3; gbc.gridx = 0; gbc.gridwidth = 2;
        panel.add(depositBtn, gbc);

        depositBtn.addActionListener(e -> {
            BigDecimal amount = parsePositiveAmount(amountField.getText());
            if (amount == null) {
                JOptionPane.showMessageDialog(this, "Enter a valid positive amount.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                String note = noteField.getText().trim();
                accountDAO.deposit(selectedAccountNumber(), amount, note.isEmpty() ? "Deposit" : note);
                updateBalanceLabel();
                amountField.setText("");
                noteField.setText("");
                JOptionPane.showMessageDialog(this, "Deposit successful.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                showError(ex);
            }
        });

        return wrapTop(panel);
    }

    // ---------------------------------------------------------------
    // Withdraw
    // ---------------------------------------------------------------
    private JPanel buildWithdrawPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = defaultGbc();

        JLabel title = sectionTitle("Withdraw Money");
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);
        gbc.gridwidth = 1;

        gbc.gridy = 1; gbc.gridx = 0;
        panel.add(new JLabel("Amount:"), gbc);
        JTextField amountField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(amountField, gbc);

        gbc.gridy = 2; gbc.gridx = 0;
        panel.add(new JLabel("Note (optional):"), gbc);
        JTextField noteField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(noteField, gbc);

        JButton withdrawBtn = new JButton("Withdraw");
        gbc.gridy = 3; gbc.gridx = 0; gbc.gridwidth = 2;
        panel.add(withdrawBtn, gbc);

        withdrawBtn.addActionListener(e -> {
            BigDecimal amount = parsePositiveAmount(amountField.getText());
            if (amount == null) {
                JOptionPane.showMessageDialog(this, "Enter a valid positive amount.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                String note = noteField.getText().trim();
                accountDAO.withdraw(selectedAccountNumber(), amount, note.isEmpty() ? "Withdrawal" : note);
                updateBalanceLabel();
                amountField.setText("");
                noteField.setText("");
                JOptionPane.showMessageDialog(this, "Withdrawal successful.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                showError(ex);
            }
        });

        return wrapTop(panel);
    }

    // ---------------------------------------------------------------
    // Transfer
    // ---------------------------------------------------------------
    private JPanel buildTransferPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = defaultGbc();

        JLabel title = sectionTitle("Transfer Money");
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);
        gbc.gridwidth = 1;

        gbc.gridy = 1; gbc.gridx = 0;
        panel.add(new JLabel("To Account Number:"), gbc);
        JTextField toAccField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(toAccField, gbc);

        gbc.gridy = 2; gbc.gridx = 0;
        panel.add(new JLabel("Amount:"), gbc);
        JTextField amountField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(amountField, gbc);

        gbc.gridy = 3; gbc.gridx = 0;
        panel.add(new JLabel("Note (optional):"), gbc);
        JTextField noteField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(noteField, gbc);

        JButton transferBtn = new JButton("Transfer");
        gbc.gridy = 4; gbc.gridx = 0; gbc.gridwidth = 2;
        panel.add(transferBtn, gbc);

        transferBtn.addActionListener(e -> {
            String toAcc = toAccField.getText().trim();
            if (toAcc.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter destination account number.", "Missing Information", JOptionPane.WARNING_MESSAGE);
                return;
            }
            BigDecimal amount = parsePositiveAmount(amountField.getText());
            if (amount == null) {
                JOptionPane.showMessageDialog(this, "Enter a valid positive amount.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                String note = noteField.getText().trim();
                accountDAO.transfer(selectedAccountNumber(), toAcc, amount, note.isEmpty() ? "Transfer" : note);
                updateBalanceLabel();
                toAccField.setText("");
                amountField.setText("");
                noteField.setText("");
                JOptionPane.showMessageDialog(this, "Transfer successful.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                showError(ex);
            }
        });

        return wrapTop(panel);
    }

    // ---------------------------------------------------------------
    // Transaction History
    // ---------------------------------------------------------------
    private JPanel buildHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(sectionTitle("Transaction History"), BorderLayout.NORTH);

        historyModel = new DefaultTableModel(new String[]{"Date", "Type", "Amount", "Balance After", "Description", "Related Account"}, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(historyModel);
        JScrollPane scroll = new JScrollPane(table);
        panel.add(scroll, BorderLayout.CENTER);

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadHistory());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(refreshBtn);
        panel.add(south, BorderLayout.SOUTH);

        panel.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentShown(java.awt.event.ComponentEvent e) { loadHistory(); }
        });

        return panel;
    }

    private void loadHistory() {
        historyModel.setRowCount(0);
        String accNum = selectedAccountNumber();
        if (accNum == null) return;
        try {
            Account acc = accountDAO.findByAccountNumber(accNum);
            if (acc == null) return;
            List<TransactionRecord> records = transactionDAO.getHistory(acc.getAccountId());
            for (TransactionRecord t : records) {
                historyModel.addRow(new Object[]{
                        t.getTransactionDate(), t.getType(), t.getAmount(),
                        t.getBalanceAfter(), t.getDescription(),
                        t.getRelatedAccount() == null ? "-" : t.getRelatedAccount()
                });
            }
        } catch (SQLException e) {
            showError(e);
        }
    }

    // ---------------------------------------------------------------
    // Mini Statement (last 5 transactions)
    // ---------------------------------------------------------------
    private JPanel buildStatementPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(sectionTitle("Mini Statement (Last 5 Transactions)"), BorderLayout.NORTH);

        statementModel = new DefaultTableModel(new String[]{"Date", "Type", "Amount", "Balance After"}, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(statementModel);
        JScrollPane scroll = new JScrollPane(table);
        panel.add(scroll, BorderLayout.CENTER);

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadMiniStatement());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(refreshBtn);
        panel.add(south, BorderLayout.SOUTH);

        panel.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentShown(java.awt.event.ComponentEvent e) { loadMiniStatement(); }
        });

        return panel;
    }

    private void loadMiniStatement() {
        statementModel.setRowCount(0);
        String accNum = selectedAccountNumber();
        if (accNum == null) return;
        try {
            Account acc = accountDAO.findByAccountNumber(accNum);
            if (acc == null) return;
            List<TransactionRecord> records = transactionDAO.getHistory(acc.getAccountId(), 5);
            for (TransactionRecord t : records) {
                statementModel.addRow(new Object[]{
                        t.getTransactionDate(), t.getType(), t.getAmount(), t.getBalanceAfter()
                });
            }
        } catch (SQLException e) {
            showError(e);
        }
    }

    // ---------------------------------------------------------------
    // Change Password
    // ---------------------------------------------------------------
    private JPanel buildChangePasswordPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = defaultGbc();

        JLabel title = sectionTitle("Change Password");
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);
        gbc.gridwidth = 1;

        gbc.gridy = 1; gbc.gridx = 0;
        panel.add(new JLabel("Current Password:"), gbc);
        JPasswordField oldPass = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(oldPass, gbc);

        gbc.gridy = 2; gbc.gridx = 0;
        panel.add(new JLabel("New Password:"), gbc);
        JPasswordField newPass = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(newPass, gbc);

        gbc.gridy = 3; gbc.gridx = 0;
        panel.add(new JLabel("Confirm New Password:"), gbc);
        JPasswordField confirmPass = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(confirmPass, gbc);

        JButton changeBtn = new JButton("Change Password");
        gbc.gridy = 4; gbc.gridx = 0; gbc.gridwidth = 2;
        panel.add(changeBtn, gbc);

        changeBtn.addActionListener(e -> {
            String oldP = new String(oldPass.getPassword());
            String newP = new String(newPass.getPassword());
            String confirmP = new String(confirmPass.getPassword());
            if (oldP.isEmpty() || newP.isEmpty()) {
                JOptionPane.showMessageDialog(this, "All fields are required.", "Missing Information", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!newP.equals(confirmP)) {
                JOptionPane.showMessageDialog(this, "New passwords do not match.", "Mismatch", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                boolean ok = userDAO.changePassword(currentUser.getUserId(), oldP, newP);
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Password changed successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    oldPass.setText(""); newPass.setText(""); confirmPass.setText("");
                } else {
                    JOptionPane.showMessageDialog(this, "Current password is incorrect.", "Failed", JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                showError(ex);
            }
        });

        return wrapTop(panel);
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------
    private GridBagConstraints defaultGbc() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        return gbc;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 16));
        return label;
    }

    private JPanel wrapTop(JPanel inner) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        wrapper.add(inner, BorderLayout.NORTH);
        return wrapper;
    }

    private BigDecimal parsePositiveAmount(String text) {
        try {
            BigDecimal amount = new BigDecimal(text.trim());
            if (amount.compareTo(BigDecimal.ZERO) <= 0) return null;
            return amount;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void showError(SQLException e) {
        JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
    }
}
