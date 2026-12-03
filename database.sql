-- =====================================================================
-- Project: FixIt – Smart Vehicle Maintenance Predictor
-- Database Initialization Script (MySQL)
-- Description: Creates database, schema tables, automated prediction
--              trigger, and sample records.
-- =====================================================================

-- 1. Create and Select Database
CREATE DATABASE IF NOT EXISTS fixit_db;
USE fixit_db;

-- 2. Drop existing triggers and tables (for clean schema setup)
DROP TRIGGER IF EXISTS trg_predict_maintenance;
DROP TABLE IF EXISTS Maintenance_Reminders;
DROP TABLE IF EXISTS Service_History;
DROP TABLE IF EXISTS Vehicles;

-- ---------------------------------------------------------------------
-- Table 1: Vehicles
-- Stores details about vehicles registered in the system.
-- ---------------------------------------------------------------------
CREATE TABLE Vehicles (
    vehicle_id INT AUTO_INCREMENT PRIMARY KEY,
    reg_number VARCHAR(20) NOT NULL UNIQUE,
    owner_name VARCHAR(100) NOT NULL,
    vehicle_type VARCHAR(20) NOT NULL, -- 'CAR' or 'BIKE'
    model VARCHAR(100) NOT NULL,
    current_km INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- Table 2: Service_History
-- Logs maintenance and service records for vehicles.
-- ---------------------------------------------------------------------
CREATE TABLE Service_History (
    service_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id INT NOT NULL,
    service_date DATE NOT NULL,
    km_at_service INT NOT NULL,
    service_details VARCHAR(255) NOT NULL,
    labour_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    parts_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_cost DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    FOREIGN KEY (vehicle_id) REFERENCES Vehicles(vehicle_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- Table 3: Maintenance_Reminders
-- Stores predicted service reminders generated automatically by trigger.
-- ---------------------------------------------------------------------
CREATE TABLE Maintenance_Reminders (
    reminder_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id INT NOT NULL,
    predicted_service_date DATE NOT NULL,
    predicted_km INT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (vehicle_id) REFERENCES Vehicles(vehicle_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- Trigger: trg_predict_maintenance
-- Automatically predicts and inserts the next maintenance milestone
-- whenever a new service entry is added into Service_History:
--  - Predicted KM = NEW.km_at_service + 5000
--  - Predicted Date = DATE_ADD(CURRENT_DATE, INTERVAL 6 MONTH)
-- ---------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER trg_predict_maintenance
AFTER INSERT ON Service_History
FOR EACH ROW
BEGIN
    INSERT INTO Maintenance_Reminders (vehicle_id, predicted_service_date, predicted_km, status)
    VALUES (
        NEW.vehicle_id,
        DATE_ADD(CURRENT_DATE, INTERVAL 6 MONTH),
        NEW.km_at_service + 5000,
        'PENDING'
    );
END$$

DELIMITER ;

-- ---------------------------------------------------------------------
-- Sample Data: 2 sample rows in Vehicles (1 Car and 1 Bike)
-- ---------------------------------------------------------------------
INSERT INTO Vehicles (reg_number, owner_name, vehicle_type, model, current_km) VALUES
('KA-01-AB-1234', 'John Doe', 'CAR', 'Honda City', 15000),
('KA-05-CD-5678', 'Jane Smith', 'BIKE', 'Yamaha R15', 6000);

-- Verification Queries (Optional)
-- SELECT * FROM Vehicles;
-- SELECT * FROM Service_History;
-- SELECT * FROM Maintenance_Reminders;

