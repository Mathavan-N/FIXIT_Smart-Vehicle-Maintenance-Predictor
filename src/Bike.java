/**
 * Bike - Concrete subclass of Vehicle
 * 
 * Represents motorcycle/two-wheeler entities in FixIt.
 * Service Interval: 3,000 KM
 * Base Labour Charge: Rs. 300.00
 */
public class Bike extends Vehicle {

    public Bike() {
        super("", "", "BIKE", "", 0);
    }

    public Bike(String regNumber, String ownerName, String model, int currentKm) {
        super(regNumber, ownerName, "BIKE", model, currentKm);
    }

    public Bike(int vehicleId, String regNumber, String ownerName, String model, int currentKm) {
        super(vehicleId, regNumber, ownerName, "BIKE", model, currentKm);
    }

    @Override
    public int getServiceIntervalKm() {
        return 3000; // Routine service interval: 3,000 KM
    }

    @Override
    public double getBaseLabourCharge() {
        return 300.00; // Base labour charge: Rs. 300.00
    }
}
