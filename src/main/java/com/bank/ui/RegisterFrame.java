package com.bank.ui;

import com.bank.dao.AccountDAO;
import com.bank.dao.UserDAO;
import com.bank.model.User;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;

public class RegisterFrame extends JFrame {

    private JTextField fullNameField, emailField, phoneField, usernameField, openingBalanceField;
    private JPasswordField passwordField, confirmPasswordField;
    private JComboBox<String> accountTypeCombo;

    public RegisterFrame() {
        setTitle("Create New Account");
        setSize(450, 520);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        buildUI();
    }

    private void buildUI() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        JLabel title = new JLabel("Open a New Bank Account");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        panel.add(title, gbc);
        gbc.gridwidth = 1;

        fullNameField = addField(panel, gbc, row++, "Full Name:");
        emailField = addField(panel, gbc, row++, "Email:");
        phoneField = addField(panel, gbc, row++, "Phone:");
        usernameField = addField(panel, gbc, row++, "Username:");

        gbc.gridx = 0; gbc.gridy = row;
        panel.add(new JLabel("Password:"), gbc);
        passwordField = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        panel.add(new JLabel("Confirm Password:"), gbc);
        confirmPasswordField = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(confirmPasswordField, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        panel.add(new JLabel("Account Type:"), gbc);
        accountTypeCombo = new JComboBox<>(new String[]{"SAVINGS", "CURRENT"});
        gbc.gridx = 1;
        panel.add(accountTypeCombo, gbc);
        row++;

        openingBalanceField = addField(panel, gbc, row++, "Opening Deposit:");
        openingBalanceField.setText("0.00");

        JButton createBtn = new JButton("Create Account");
        JButton cancelBtn = new JButton("Cancel");
        JPanel btnPanel = new JPanel(new FlowLayout());
        btnPanel.add(createBtn);
        btnPanel.add(cancelBtn);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        panel.add(btnPanel, gbc);

        add(panel);

        createBtn.addActionListener(e -> doRegister());
        cancelBtn.addActionListener(e -> dispose());
    }

    private JTextField addField(JPanel panel, GridBagConstraints gbc, int row, String label) {
        gbc.gridx = 0; gbc.gridy = row;
        panel.add(new JLabel(label), gbc);
        JTextField field = new JTextField(15);
        gbc.gridx = 1;
        panel.add(field, gbc);
        return field;
    }

    private void doRegister() {
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        String accountType = (String) accountTypeCombo.getSelectedItem();

        if (fullName.isEmpty() || username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Full name, username and password are required.",
                    "Missing Information", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match.",
                    "Password Mismatch", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal openingBalance;
        try {
            openingBalance = new BigDecimal(openingBalanceField.getText().trim());
            if (openingBalance.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Opening deposit must be a valid non-negative number.",
                    "Invalid Amount", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            UserDAO userDAO = new UserDAO();
            User user = new User();
            user.setUsername(username);
            user.setFullName(fullName);
            user.setEmail(email);
            user.setPhone(phone);

            int userId = userDAO.registerUser(user, password);
            if (userId == -1) {
                JOptionPane.showMessageDialog(this, "Username already exists. Please choose another.",
                        "Registration Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }

            AccountDAO accountDAO = new AccountDAO();
            String accountNumber = accountDAO.createAccount(userId, accountType, openingBalance);

            JOptionPane.showMessageDialog(this,
                    "Account created successfully!\nYour account number is: " + accountNumber +
                            "\nYou can now log in with your username and password.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
