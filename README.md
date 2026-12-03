# FixIt – Smart Vehicle Maintenance Predictor 🚗 🏍️

A college-level Java (JDBC) and MySQL application designed to track vehicle servicing, predict upcoming maintenance milestones using database triggers, enforce ACID transactions, and demonstrate core Object-Oriented Programming (OOP) principles.

---

## 📁 Project Structure

```
FIXIT/
├── .vscode/
│   └── settings.json           # VS Code Java configuration (source & lib paths)
├── bin/                        # Compiled .class bytecode
├── lib/
│   └── mysql-connector-j-8.4.0.jar  # MySQL JDBC Driver
├── src/
│   ├── DBConnection.java       # Singleton-style JDBC connection manager
│   ├── Vehicle.java            # OOP: Abstraction, Encapsulation, Inheritance, Polymorphism
│   ├── FixItDAO.java           # Data Access Object: CRUD, ACID transactions, JOIN, GROUP BY
│   ├── FixItGUI.java           # Swing GUI Dashboard (3 tabs: Register, Service, Analytics)
│   └── Main.java               # Console menu interface (Scanner-driven)
├── database.sql                # Schema, 3 tables, automated prediction trigger & sample data
└── README.md                   # Project documentation & run guide
```

---

## 🎯 Key Concepts & Academic Highlights

### 1. Object-Oriented Programming (OOP)
* **Abstraction**: `Vehicle` is an `abstract` class defining abstract methods `getServiceIntervalKm()` and `getBaseLabourCharge()`.
* **Encapsulation**: Private fields (`vehicleId`, `regNumber`, `ownerName`, `vehicleType`, `model`, `currentKm`) accessed via public getters and validated setters.
* **Inheritance**: Subclasses `Bike` and `Car` inherit all common attributes and behaviours from `Vehicle`.
* **Polymorphism**:
  * `Bike` overrides:
    * `getServiceIntervalKm()` → Returns **3,000 KM**
    * `getBaseLabourCharge()` → Returns **Rs. 300.00**
  * `Car` overrides:
    * `getServiceIntervalKm()` → Returns **10,000 KM**
    * `getBaseLabourCharge()` → Returns **Rs. 1,200.00**
  * Dynamic dispatch is used when calculating service estimates and logging service history.

### 2. Database Design & Automation (MySQL)
* **3 Relational Tables**:
  * `Vehicles`: Master table storing vehicle registration, owner, model, and current odometer reading.
  * `Service_History`: Child table logging individual service dates, odometer KM, charges, and parts costs.
  * `Maintenance_Reminders`: Tracks future predicted services.
* **MySQL `AFTER INSERT` Trigger (`trg_predict_maintenance`)**:
  * Automatically fires when a row is inserted into `Service_History`.
  * Computes `predicted_km = NEW.km_at_service + 5000`.
  * Computes `predicted_service_date = DATE_ADD(CURRENT_DATE, INTERVAL 6 MONTH)`.
  * Inserts the new prediction record into `Maintenance_Reminders`.

### 3. ACID Transactions (JDBC)
In `FixItDAO.addServiceRecord()`:
* **Atomicity & Consistency**: Both inserting a service history record AND updating the vehicle's odometer KM must succeed together.
* Uses `conn.setAutoCommit(false)` to start the transaction.
* Calls `conn.commit()` on success.
* Catches `SQLException` and calls `conn.rollback()` if any error occurs.
* Restores `conn.setAutoCommit(true)` in the `finally` block.

### 4. Advanced SQL Queries
* **SQL JOIN**: `viewReminders()` joins `Maintenance_Reminders` and `Vehicles` on `vehicle_id`.
* **SQL GROUP BY & SUM**: `showCostAnalysis()` aggregates total services, total labour, total parts, and grand total expenditure per vehicle and per vehicle category (`BIKE` vs `CAR`).

### 5. Full CRUD Operations
* **CREATE**: `registerVehicle()` inserts new records into `Vehicles`.
* **READ**: Polymorphic `getVehicle()`, `getRemindersTableModel()` (JOIN query), and `getCostAnalysisTableModel()` (GROUP BY query).
* **UPDATE (2 Columns)**: `updateVehicleDetails(vehicleId, newModel, newCurrentKm)` updates both `model` and `current_km` in `Vehicles`. Also `updateReminderStatus(reminderId, "COMPLETED")` updates reminder milestones.
* **DELETE**: `deleteVehicle(vehicleId)` deletes child records in `Maintenance_Reminders` and `Service_History` before deleting from `Vehicles` inside an ACID transaction.

---

## 🚀 Setup & Execution Guide

### Step 1: Initialize Database in MySQL

Open MySQL Command Line or terminal and run:

```bash
mysql -u root -p < database.sql
```

*(Enter your MySQL root password when prompted)*

### Step 2: Configure Password (If different from default)

In `src/DBConnection.java`, update the password, or set the environment variable:

```powershell
$env:DB_PASSWORD="your_mysql_password"
```

Or pass it as a JVM property when running:
```bash
java -Ddb.password=your_mysql_password -cp "bin;lib/*" Main
```

### Step 3: Compile the Project

From the project root folder:

```bash
javac -cp "lib/*;src" -d bin src/*.java
```

### Step 4: Run the Application

**Option A — Launch Swing GUI Dashboard:**
```bash
java -cp "bin;lib/*" FixItGUI
```

**Option B — Launch Console Menu:**
```bash
java -cp "bin;lib/*" Main
```

---

## 🖥️ Main Menu Options

```
----------------------------- MAIN MENU --------------------------------
  [1] Register New Vehicle (Car / Bike)
  [2] Search / View Vehicle Details (Polymorphic OOP Demonstration)
  [3] Add Service Record (ACID Transaction & Auto Predictor Trigger)
  [4] View Maintenance Reminders (SQL JOIN Query)
  [5] Service Cost Analysis & Report (SQL GROUP BY & SUM)
  [6] Exit
------------------------------------------------------------------------
```

---

## 🎓 College Viva / Evaluation Quick Reference

1. **Why use `setAutoCommit(false)`?**  
   By default, JDBC commits every individual query immediately. Setting `setAutoCommit(false)` begins an explicit transaction, allowing multiple related DML statements (inserting service log and updating current KM) to execute atomically. If any statement fails, `rollback()` undoes all partial changes.

2. **How does the Maintenance Predictor trigger work?**  
   The trigger `trg_predict_maintenance` is attached to `AFTER INSERT ON Service_History`. The moment a service entry is committed, MySQL executes the trigger body using `NEW.km_at_service + 5000` and `DATE_ADD(CURRENT_DATE, INTERVAL 6 MONTH)`, populating `Maintenance_Reminders` without requiring manual application calculation.

3. **How does Polymorphism help in calculating charges?**  
   The DAO simply calls `vehicle.getBaseLabourCharge()`. Whether the object at runtime is a `Bike` (returns Rs. 300) or a `Car` (returns Rs. 1200), the correct charge is calculated automatically without needing `if-else` or `switch` statements across the codebase.

