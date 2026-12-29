# FIXIT – Smart Vehicle Maintenance Predictor

**Keep every vehicle service on schedule with atomic transaction logging, rule-based milestone reminders, and real-time cost analytics.**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Swing](https://img.shields.io/badge/UI-Java%20Swing%20%2B%20CLI-2E7D32?style=flat-square)](#system-architecture--database)
[![JDBC](https://img.shields.io/badge/JDBC-mysql--connector--j%208.4.0-00758F?style=flat-square)](./lib/mysql-connector-j-8.4.0.jar)

FIXIT is a Java desktop and console application backed by MySQL that tracks vehicle servicing, schedules maintenance milestones via database triggers, and aggregates ownership costs using Object-Oriented Programming and ACID transactions.

---

## Project Overview

Vehicle owners and small workshops often track maintenance with paper receipts or spreadsheets, causing missed service intervals, desynchronized odometer readings, and poor visibility into total repair spending.

FIXIT centralizes vehicle profiles, service records, and maintenance reminders in a normalized MySQL database. Each service entry logs charges and updates the vehicle odometer atomically, while a database trigger automatically schedules the next milestone (`+5,000 KM` or `+6 months`).

---

## Key Features

- **Real-Time Input Validation:** Checks Indian registration plates (`XX-00-XX-0000`), alphabetic owner names, alphanumeric models, and numeric mileage as you type.
- **Polymorphic Vehicle Modeling:** Extends abstract [`Vehicle`](./src/Vehicle.java) into [`Bike`](./src/Bike.java) (`3,000 KM` / `Rs. 300.00` labour) and [`Car`](./src/Car.java) (`10,000 KM` / `Rs. 1,200.00` labour).
- **ACID Service Logging:** Writes to `Service_History` and updates `Vehicles.current_km` atomically (`setAutoCommit(false)`, `commit()`, `rollback()`).
- **Trigger-Based Reminders:** Fires MySQL trigger `trg_predict_maintenance` (`AFTER INSERT` on `Service_History`) to create `PENDING` reminders automatically.
- **Analytics & Inline CRUD:** Combines SQL `JOIN` reminders and `GROUP BY` cost summaries with inline cell edits, status toggling, and cascading deletes.
- **Zero-Setup Bootstrapper & Dual UI:** [`DBConnection`](./src/DBConnection.java) auto-initializes `fixit_db` on startup for both the Swing GUI ([`FixItGUI`](./src/FixItGUI.java)) and CLI ([`Main`](./src/Main.java)).

---

## How It Works

1. **Register:** Add a `CAR` or `BIKE` with validated registration, owner, model, and odometer mileage.
2. **Log Service:** Pick a vehicle, enter service mileage, parts details, and parts cost; subtype labour is added automatically.
3. **Schedule:** An ACID transaction commits the log and odometer update, firing the MySQL trigger to insert the next reminder.
4. **Analyze:** Review reminders and lifetime vehicle costs, edit entries inline, toggle statuses, or delete records.

```mermaid
flowchart LR
    A["Register Vehicle"] --> B["Log Service (Labour + Parts)"]
    B --> C{"ACID Transaction"}
    C -- "Commit" --> D["MySQL Trigger\ntrg_predict_maintenance"]
    C -- "Error" --> E["Rollback"]
    D --> F["Reminders & Cost Analytics"]
```

---

## Technology Stack

- **Language:** Java 21 (JDK 21)
- **User Interface:** Java Swing, AWT, Console CLI (`Scanner`)
- **Database & Driver:** MySQL 8.0, JDBC (`mysql-connector-j-8.4.0.jar`)
- **Tooling:** Visual Studio Code (`.vscode/` build and launch configs)

---

## System Architecture & Database

FIXIT follows a 3-layer design separating UI ([`FixItGUI`](./src/FixItGUI.java), [`Main`](./src/Main.java)), domain and JDBC data access ([`Vehicle`](./src/Vehicle.java), [`FixItDAO`](./src/FixItDAO.java), [`DBConnection`](./src/DBConnection.java)), and MySQL persistence (`fixit_db`). Child tables enforce `ON DELETE CASCADE` foreign keys and automated scheduling via [`database.sql`](./database.sql).

```mermaid
erDiagram
    VEHICLES ||--o{ SERVICE_HISTORY : "logs (ON DELETE CASCADE)"
    VEHICLES ||--o{ MAINTENANCE_REMINDERS : "schedules (ON DELETE CASCADE)"

    VEHICLES {
        int vehicle_id PK
        varchar reg_number UK
        varchar owner_name
        varchar vehicle_type
        varchar model
        int current_km
        timestamp created_at
    }
    SERVICE_HISTORY {
        int service_id PK
        int vehicle_id FK
        date service_date
        int km_at_service
        varchar service_details
        decimal labour_charge
        decimal parts_charge
        decimal total_cost
    }
    MAINTENANCE_REMINDERS {
        int reminder_id PK
        int vehicle_id FK
        date predicted_service_date
        int predicted_km
        varchar status
        timestamp created_at
    }
```

---

## Project Structure

```text
FIXIT/
├── .vscode/
│   ├── launch.json                      # VS Code run/debug profiles
│   └── settings.json                    # Java source, output & library paths
├── lib/
│   └── mysql-connector-j-8.4.0.jar      # MySQL JDBC driver
├── src/
│   ├── Vehicle.java                     # Abstract vehicle base class
│   ├── Bike.java                        # Bike entity (3,000 KM | Rs. 300.00)
│   ├── Car.java                         # Car entity (10,000 KM | Rs. 1,200.00)
│   ├── DBConnection.java                # JDBC connection & schema bootstrapper
│   ├── FixItDAO.java                    # CRUD, ACID transactions & SQL analytics
│   ├── FixItGUI.java                    # 3-tab Swing GUI dashboard
│   └── Main.java                        # Console menu application
├── database.sql                         # MySQL schema, trigger & sample data
└── README.md                            # Project documentation
```

---

## Getting Started

### Prerequisites

- **JDK 21** (or compatible Java 17+)
- **MySQL Server 8.0** running on `localhost:3306`

### 1. Clone the Repository

```bash
git clone https://github.com/Mathavan-N/FIXIT_Smart-Vehicle-Maintenance-Predictor.git
cd FIXIT_Smart-Vehicle-Maintenance-Predictor
```

### 2. Database Configuration

On startup, [`DBConnection`](./src/DBConnection.java) automatically creates `fixit_db`, all tables, the trigger, and two sample vehicles using `root` (trying `"root"` or an empty password).

If your MySQL `root` password is different, set it before launching:

```powershell
# PowerShell
$env:DB_PASSWORD="your_mysql_password"
```

Or pass it via JVM flag:

```bash
java -Ddb.password=your_mysql_password -cp "bin;lib/*" FixItGUI
```

*(Optional)* You can also initialize the database manually:

```bash
mysql -u root -p < database.sql
```

### 3. Compile & Run

**Windows (PowerShell / CMD):**

```powershell
javac -cp "lib/*;src" -d bin src/*.java

# Launch Swing GUI
java -cp "bin;lib/*" FixItGUI

# Or launch Console Menu
java -cp "bin;lib/*" Main
```

**Linux / macOS:**

```bash
javac -cp "lib/*:src" -d bin src/*.java
java -cp "bin:lib/*" FixItGUI   # Swing GUI
java -cp "bin:lib/*" Main       # Console Menu
```

---

## Future Enhancements

- **Automated Notifications:** Send email or SMS alerts prior to upcoming `Maintenance_Reminders` due dates.
- **Data-Driven Wear Forecasting:** Incorporate historical service frequency and mileage rate to refine maintenance intervals beyond fixed rules.
- **Service Receipt & Report Export:** Export per-vehicle service histories and cost summaries as CSV or PDF invoices.
- **REST API & Multi-User Support:** Expose backend operations through a REST service with role-based workshop authentication.
