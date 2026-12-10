# LiftUp Gym – Membership Management System

A desktop gym membership system built with **Java Swing** and **MySQL**, made for our OOP2 project.

## Features

- **Accounts with roles**: Admin, Cashier, Trainer and Customer, each with their own dashboard
- **Memberships**: Monthly, Quarterly and Annual plans with fees managed by the admin
- **Payments and vouchers**: record payments and apply discount vouchers
- **Trainer appointments**: book sessions with a trainer
- **Fitness goals and workout progress**: members can set goals and log their progress
- **Guest passes and equipment reservations**
- **Staff codes**: the admin generates codes that staff need to create Cashier or Trainer accounts

## Requirements

- **Java 17 or newer** (JDK)
- **XAMPP** (or any MySQL / MariaDB server)
- **MySQL Connector/J**: download the `.jar` from https://dev.mysql.com/downloads/connector/j/ (choose "Platform Independent")

## Setup

### 1. Set up the database

1. Open the **XAMPP Control Panel** and start **Apache** and **MySQL**.
2. Go to http://localhost/phpmyadmin.
3. Click the **Import** tab, choose `schema.sql` from this repo, and click **Go**.
   This creates the `liftup_gym` database and all its tables.

The app connects using XAMPP's default login (user `root`, no password).
If your MySQL uses a different username or password, change them in `src/Db.java`.

### 2. Add the MySQL connector

Create a `lib` folder in the project root and put the Connector/J `.jar` file inside it.

**VS Code:** the Java extension picks up `lib/*.jar` automatically. You can also add it under
*Java Projects → Referenced Libraries → +*.

## Running the app

### From VS Code

Open `src/App.java` and click **Run** above the `main` method.

### From the terminal

Run these from the project root (Windows):

```
javac -cp "lib/*" -d out src/*.java
java -cp "out;lib/*" App
```

On macOS or Linux, use `out:lib/*` instead of `out;lib/*`.

## First run

When there are no users yet, the app asks you to create the **first Admin account**.
Log in as the admin to generate staff codes, manage plans and add vouchers.

If MySQL isn't running, the app still opens and saves data to a local `gym.dat` file instead.

## Project structure

```
GymApp/
├── schema.sql        # database tables (import into phpMyAdmin)
├── lib/              # put mysql-connector-j-*.jar here (not committed)
└── src/
    ├── App.java      # entry point and model classes (User, Admin, Customer, Membership, ...)
    ├── GymGUI.java   # the Swing user interface and database syncing
    ├── Db.java       # MySQL connection settings
    └── images/       # pictures used in the UI
```
