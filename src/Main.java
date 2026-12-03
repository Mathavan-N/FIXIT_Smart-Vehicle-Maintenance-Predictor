import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Main - Console Entry Point for FixIt – Smart Vehicle Maintenance Predictor
 * 
 * Provides an interactive console menu (Options 1 to 5 + Exit) for:
 *   1. Register Vehicle (Car / Bike)
 *   2. Search & View Vehicle Details (Polymorphic details, Labour charges, Next service)
 *   3. Add Service Record (ACID Transaction + MySQL AFTER INSERT Trigger)
 *   4. View Maintenance Reminders (SQL JOIN)
 *   5. Service Cost Analysis (SQL GROUP BY & SUM)
 *   6. Exit
 */
public class Main {

    private static final FixItDAO dao = new FixItDAO();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        printHeader();

        // Check DB connection on launch
        if (!DBConnection.testConnection()) {
            System.out.println("[WARN] Could not connect to MySQL database 'fixit_db' on localhost:3306.");
            System.out.println("[INFO] Make sure your MySQL service is running and 'database.sql' has been executed.");
            System.out.println("[INFO] You can set the DB_PASSWORD environment variable or update DBConnection.java if needed.\n");
        } else {
            System.out.println("[OK] Connected to MySQL database 'fixit_db' successfully!\n");
        }

        boolean running = true;
        while (running) {
            displayMenu();
            int choice = readInt(scanner, "Enter your choice (1-6): ");

            switch (choice) {
                case 1:
                    handleRegisterVehicle(scanner);
                    break;
                case 2:
                    handleSearchVehicle(scanner);
                    break;
                case 3:
                    handleAddServiceRecord(scanner);
                    break;
                case 4:
                    handleViewReminders();
                    break;
                case 5:
                    handleCostAnalysis();
                    break;
                case 6:
                    System.out.println("\nThank you for using FixIt - Smart Vehicle Maintenance Predictor!");
                    System.out.println("Exiting system. Have a great day!\n");
                    running = false;
                    break;
                default:
                    System.out.println("[ERROR] Invalid choice! Please select an option between 1 and 6.");
            }

            if (running) {
                System.out.print("\nPress Enter to return to main menu...");
                scanner.nextLine();
            }
        }

        scanner.close();
    }

    private static void printHeader() {
        System.out.println("========================================================================");
        System.out.println("          FixIt - Smart Vehicle Maintenance Predictor                   ");
        System.out.println("      A JDBC & MySQL College Mini-Project with OOP & ACID Transactions  ");
        System.out.println("========================================================================");
    }

    private static void displayMenu() {
        System.out.println("\n----------------------------- MAIN MENU --------------------------------");
        System.out.println("  [1] Register New Vehicle (Car / Bike)");
        System.out.println("  [2] Search / View Vehicle Details (Polymorphic OOP Demonstration)");
        System.out.println("  [3] Add Service Record (ACID Transaction & Auto Predictor Trigger)");
        System.out.println("  [4] View Maintenance Reminders (SQL JOIN Query)");
        System.out.println("  [5] Service Cost Analysis & Report (SQL GROUP BY & SUM)");
        System.out.println("  [6] Exit");
        System.out.println("------------------------------------------------------------------------");
    }

    /**
     * Menu Option 1: Register New Vehicle
     */
    private static void handleRegisterVehicle(Scanner scanner) {
        System.out.println("\n--- [Option 1] Register New Vehicle ---");
        
        System.out.print("Select Vehicle Type (1 for BIKE, 2 for CAR): ");
        int typeChoice = readInt(scanner, "");
        while (typeChoice != 1 && typeChoice != 2) {
            System.out.print("Invalid choice. Enter 1 for BIKE or 2 for CAR: ");
            typeChoice = readInt(scanner, "");
        }

        String regNumber = readNonEmptyString(scanner, "Enter Registration Number (e.g. KA-01-AB-1234): ").toUpperCase();
        String ownerName = readNonEmptyString(scanner, "Enter Owner Name: ");
        String model = readNonEmptyString(scanner, "Enter Vehicle Model (e.g. Honda City / Yamaha R15): ");
        int currentKm = readPositiveInt(scanner, "Enter Current Odometer Reading (KM): ");

        Vehicle vehicle;
        if (typeChoice == 1) {
            vehicle = new Bike(regNumber, ownerName, model, currentKm);
        } else {
            vehicle = new Car(regNumber, ownerName, model, currentKm);
        }

        try {
            boolean success = dao.registerVehicle(vehicle);
            if (success) {
                System.out.println("\n[SUCCESS] Vehicle successfully registered with ID #" + vehicle.getVehicleId() + "!");
                System.out.println("  Type: " + vehicle.getVehicleType());
                System.out.println("  Base Labour Charge: Rs. " + vehicle.getBaseLabourCharge());
                System.out.println("  Recommended Service Interval: " + vehicle.getServiceIntervalKm() + " KM");
                System.out.println("  Next Service Recommended at: " + vehicle.getNextRecommendedKm() + " KM");
            } else {
                System.out.println("[ERROR] Registration failed. Ensure registration number is unique and database is running.");
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Database Error: " + e.getMessage());
        }
    }

    /**
     * Menu Option 2: Search Vehicle by Registration Number
     */
    private static void handleSearchVehicle(Scanner scanner) {
        System.out.println("\n--- [Option 2] Search Vehicle Details ---");
        String regNumber = readNonEmptyString(scanner, "Enter Vehicle Registration Number to search: ");

        try {
            Vehicle v = dao.getVehicle(regNumber);
            if (v == null) {
                System.out.println("[ERROR] No vehicle found with registration number: " + regNumber.toUpperCase());
                return;
            }

            System.out.println("\n--- Vehicle Details (Polymorphic Instance: " + v.getClass().getSimpleName() + ") ---");
            System.out.println("  Vehicle ID            : " + v.getVehicleId());
            System.out.println("  Registration No.      : " + v.getRegNumber());
            System.out.println("  Owner Name            : " + v.getOwnerName());
            System.out.println("  Vehicle Type          : " + v.getVehicleType());
            System.out.println("  Model                 : " + v.getModel());
            System.out.println("  Current Odometer      : " + String.format("%,d KM", v.getCurrentKm()));
            System.out.println("  Routine Interval (OOP): " + String.format("%,d KM", v.getServiceIntervalKm()));
            System.out.println("  Base Labour Charge    : Rs. " + String.format("%.2f", v.getBaseLabourCharge()));
            System.out.println("  Next Recommended KM   : " + String.format("%,d KM", v.getNextRecommendedKm()));
            System.out.println("------------------------------------------------------------------");
        } catch (SQLException e) {
            System.out.println("[ERROR] Database Error: " + e.getMessage());
        }
    }

    /**
     * Menu Option 3: Add Service Record (ACID Transaction)
     */
    private static void handleAddServiceRecord(Scanner scanner) {
        System.out.println("\n--- [Option 3] Add Service Record (ACID Transaction) ---");
        
        // Show available vehicles for ease of reference
        List<Vehicle> vehicles = dao.getAllVehicles();
        if (vehicles.isEmpty()) {
            System.out.println("[WARN] No vehicles found in database. Please register a vehicle first (Option 1).");
            return;
        }

        System.out.println("Registered Vehicles:");
        for (Vehicle v : vehicles) {
            System.out.printf("  [%d] %-14s | %-6s | %-15s | Current KM: %,d%n",
                    v.getVehicleId(), v.getRegNumber(), v.getVehicleType(), v.getModel(), v.getCurrentKm());
        }

        int vehicleId = readInt(scanner, "\nEnter Vehicle ID to service: ");
        Vehicle selected;
        try {
            selected = dao.getVehicle(vehicleId);
            if (selected == null) {
                System.out.println("[ERROR] Vehicle ID #" + vehicleId + " not found!");
                return;
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Database Error: " + e.getMessage());
            return;
        }

        System.out.printf("Selected: %s (%s, Current: %,d KM)%n", selected.getModel(), selected.getRegNumber(), selected.getCurrentKm());
        
        int serviceKm = readInt(scanner, "Enter Odometer KM at time of service: ");
        while (serviceKm < selected.getCurrentKm()) {
            System.out.printf("[WARN] Service KM cannot be less than current odometer (%,d KM). Enter valid KM: ", selected.getCurrentKm());
            serviceKm = readInt(scanner, "");
        }

        String details = readNonEmptyString(scanner, "Enter Service Details / Work Done (e.g. Engine Oil, Brake Pad Replacement): ");
        double partsCost = readPositiveDouble(scanner, "Enter Replacement Parts Cost (Rs.): ");

        double labourCharge = selected.getBaseLabourCharge();
        double totalCost = labourCharge + partsCost;

        System.out.println("\n--- Cost Breakdown ---");
        System.out.printf("  Base Labour Charge (%s): Rs. %.2f%n", selected.getVehicleType(), labourCharge);
        System.out.printf("  Replacement Parts Cost : Rs. %.2f%n", partsCost);
        System.out.printf("  Total Service Charge   : Rs. %.2f%n", totalCost);

        System.out.print("\nConfirm logging service record? (Y/N): ");
        String confirm = scanner.nextLine().trim();
        if (!confirm.equalsIgnoreCase("Y")) {
            System.out.println("Transaction cancelled by user.");
            return;
        }

        // Execute ACID transaction
        try {
            boolean ok = dao.addServiceRecord(vehicleId, serviceKm, details, partsCost);
            if (ok) {
                System.out.println("\n[SUCCESS] Service successfully logged!");
                System.out.println("   Odometer updated to: " + serviceKm + " KM");
                System.out.println("   Next Maintenance predicted at: " + (serviceKm + 5000) + " KM (within 6 months)");
            } else {
                System.out.println("[ERROR] Failed to log service record. Transaction was rolled back.");
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Database Error: " + e.getMessage());
        }
    }

    /**
     * Menu Option 4: View Maintenance Reminders
     */
    private static void handleViewReminders() {
        System.out.println("\n--- [Option 4] View Maintenance Reminders ---");
        dao.viewReminders();
    }

    /**
     * Menu Option 5: Service Cost Analysis Report
     */
    private static void handleCostAnalysis() {
        System.out.println("\n--- [Option 5] Service Cost Analysis & Report ---");
        dao.showCostAnalysis();
    }

    // --- Helper Input Methods to Prevent Scanner Exceptions ---

    private static int readInt(Scanner scanner, String prompt) {
        if (!prompt.isEmpty()) {
            System.out.print(prompt);
        }
        while (!scanner.hasNextInt()) {
            System.out.print("Invalid input! Please enter an integer: ");
            scanner.next();
        }
        int val = scanner.nextInt();
        scanner.nextLine(); // Consume newline
        return val;
    }

    private static int readPositiveInt(Scanner scanner, String prompt) {
        int val;
        do {
            val = readInt(scanner, prompt);
            if (val < 0) {
                System.out.print("Value cannot be negative. Try again: ");
            }
        } while (val < 0);
        return val;
    }

    private static double readPositiveDouble(Scanner scanner, String prompt) {
        System.out.print(prompt);
        while (true) {
            if (scanner.hasNextDouble()) {
                double val = scanner.nextDouble();
                scanner.nextLine(); // Consume newline
                if (val >= 0) {
                    return val;
                }
                System.out.print("Amount cannot be negative. Try again: ");
            } else {
                System.out.print("Invalid input! Please enter a valid decimal number: ");
                scanner.next();
            }
        }
    }

    private static String readNonEmptyString(Scanner scanner, String prompt) {
        System.out.print(prompt);
        String line = scanner.nextLine().trim();
        while (line.isEmpty()) {
            System.out.print("Input cannot be empty. Try again: ");
            line = scanner.nextLine().trim();
        }
        return line;
    }
}
