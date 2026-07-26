# Bank Management System (Java Swing + MySQL)

A complete desktop banking application built with **Java Swing** (GUI) and **MySQL** (database via JDBC).

## Features
- User Login / Admin Login (same login screen, radio button toggle)
- Account creation (self-service registration screen — creates a `users` row + a `accounts` row)
- Deposit
- Withdraw
- Transfer money (atomic, uses a JDBC transaction so both sides always update together)
- Transaction history (full ledger per account)
- Mini statement (last 5 transactions)
- Password change
- Admin panel (view all Users / Accounts / Transactions, block/unblock accounts)

## Database
Table structure (see `schema.sql`):
- `users` — login credentials + profile info
- `accounts` — one or more bank accounts per user, with balance & status
- `transactions` — full ledger (deposits, withdrawals, transfer in/out)
- `admins` — separate login table for bank staff

## Project layout
```
bank-app/
├── pom.xml                     Maven build file (pulls in mysql-connector-j)
├── schema.sql                  Run this in MySQL first
├── README.md
└── src/main/java/com/bank/
    ├── Main.java                Application entry point
    ├── db/DBConnection.java     JDBC connection settings (EDIT THIS)
    ├── util/PasswordUtil.java   SHA-256 password hashing
    ├── model/                   User, Account, TransactionRecord (POJOs)
    ├── dao/                     UserDAO, AccountDAO, TransactionDAO, AdminDAO (all SQL lives here)
    └── ui/                      LoginFrame, RegisterFrame, UserDashboard, AdminDashboard
```

## Setup

### 1. Create the database
Make sure MySQL Server is running, then:
```bash
mysql -u root -p < schema.sql
```
This creates the `bankdb` database, all four tables, and a default admin account:
- **Admin username:** `admin`
- **Admin password:** `admin123`

### 2. Configure the JDBC connection
Open `src/main/java/com/bank/db/DBConnection.java` and set your MySQL username/password:
```java
private static final String USER = "root";
private static final String PASSWORD = "your_mysql_password";
```

### 3. Build and run (Maven)
```bash
cd bank-app
mvn clean package
java -jar target/bank-app.jar
```
The `maven-shade-plugin` bundles the MySQL driver into the jar automatically, so no classpath juggling is required.

### Alternative: run without Maven
If you don't have Maven, download the MySQL Connector/J jar manually
(`mysql-connector-j-8.3.0.jar` from https://dev.mysql.com/downloads/connector/j/), then:
```bash
javac -d out -cp mysql-connector-j-8.3.0.jar $(find src -name "*.java")
java -cp "out:mysql-connector-j-8.3.0.jar" com.bank.Main
```
(on Windows use `;` instead of `:` in the classpath)

## Using the app
1. **Create New Account** on the login screen to register a user — this also opens a bank account
   and shows you the generated account number.
2. Log in with the **User** radio button using your username/password.
3. Use the left-hand navigation to Deposit, Withdraw, Transfer, view Transaction History /
   Mini Statement, or Change Password.
4. Log in with the **Admin** radio button (`admin` / `admin123`) to open the Admin Panel and
   view/manage all Users, Accounts, and Transactions across the bank.

## Notes
- Passwords are stored as SHA-256 hashes (not reversible), never in plain text.
- Transfers and withdrawals use `SELECT ... FOR UPDATE` + a single JDBC transaction with
  commit/rollback, so a transfer can never leave money "half moved."
- A user can have multiple accounts; the dashboard's account dropdown lets you switch between them.
