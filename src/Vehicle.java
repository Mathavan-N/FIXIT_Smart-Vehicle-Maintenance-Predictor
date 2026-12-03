/**
 * ============================================================================
 * FixIt – Smart Vehicle Maintenance Predictor
 * OOP Demonstration: Abstraction, Encapsulation, Inheritance, and Polymorphism
 * ============================================================================
 */

/**
 * 1. ABSTRACTION & ENCAPSULATION:
 * Abstract class Vehicle defines the template and common attributes for any
 * vehicle.
 * Encapsulation is achieved via private fields exposed through public getters
 * and setters.
 */
public abstract class Vehicle {

    // Encapsulated private attributes
    private int vehicleId;
    private String regNumber;
    private String ownerName;
    private String vehicleType;
    private String model;
    private int currentKm;

    // Default constructor
    public Vehicle() {
    }

    // Parameterized constructor without vehicleId (for registration before DB
    // assignment)
    public Vehicle(String regNumber, String ownerName, String vehicleType, String model, int currentKm) {
        this.regNumber = regNumber;
        this.ownerName = ownerName;
        this.vehicleType = vehicleType;
        this.model = model;
        this.currentKm = Math.max(0, currentKm);
    }

    // Full parameterized constructor (for records fetched from DB)
    public Vehicle(int vehicleId, String regNumber, String ownerName, String vehicleType, String model, int currentKm) {
        this.vehicleId = vehicleId;
        this.regNumber = regNumber;
        this.ownerName = ownerName;
        this.vehicleType = vehicleType;
        this.model = model;
        this.currentKm = Math.max(0, currentKm);
    }

    // --- Abstract Methods (Must be implemented by subclasses - ABSTRACTION &
    // POLYMORPHISM) ---

    /**
     * Recommended service interval in Kilometers.
     * 
     * @return recommended service interval in KM
     */
    public abstract int getServiceIntervalKm();

    /**
     * Standard labour charge for routine servicing.
     * 
     * @return base labour charge in INR
     */
    public abstract double getBaseLabourCharge();

    // --- Concrete Helper Methods ---

    /**
     * Calculates the estimated next maintenance odometer milestone.
     */
    public int getNextRecommendedKm() {
        return this.currentKm + getServiceIntervalKm();
    }

    /**
     * Calculates estimated total service cost given parts cost.
     * Demonstrates polymorphic behaviour of getBaseLabourCharge().
     */
    public double calculateEstimatedCost(double partsCost) {
        return getBaseLabourCharge() + partsCost;
    }

    // --- Encapsulated Getters & Setters ---

    public int getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(int vehicleId) {
        this.vehicleId = vehicleId;// setter
    }

    public String getRegNumber() {
        return regNumber;// getter
    }

    public void setRegNumber(String regNumber) {
        this.regNumber = regNumber;// setter
    }

    public String getOwnerName() {
        return ownerName;// getter
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getCurrentKm() {
        return currentKm;
    }

    public void setCurrentKm(int currentKm) {
        if (currentKm < 0) {
            throw new IllegalArgumentException("Odometer reading cannot be negative.");
        }
        this.currentKm = currentKm;
    }

    @Override
    public String toString() {
        return String.format(
                "ID: %d | Reg: %s | Owner: %s | Type: %s | Model: %s | Current KM: %,d | Service Interval: %,d KM | Base Labour: Rs. %.2f",
                vehicleId, regNumber, ownerName, vehicleType, model, currentKm, getServiceIntervalKm(),
                getBaseLabourCharge());
    }
}
