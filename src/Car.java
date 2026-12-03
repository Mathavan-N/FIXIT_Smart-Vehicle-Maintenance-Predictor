/**
 * Car - Concrete subclass of Vehicle
 * 
 * Represents automobile/four-wheeler entities in FixIt.
 * Service Interval: 10,000 KM
 * Base Labour Charge: Rs. 1,200.00
 */
public class Car extends Vehicle {

    public Car() {
        super("", "", "CAR", "", 0);
    }

    public Car(String regNumber, String ownerName, String model, int currentKm) {
        super(regNumber, ownerName, "CAR", model, currentKm);
    }

    public Car(int vehicleId, String regNumber, String ownerName, String model, int currentKm) {
        super(vehicleId, regNumber, ownerName, "CAR", model, currentKm);
    }

    @Override
    public int getServiceIntervalKm() {
        return 10000; // Routine service interval: 10,000 KM
    }

    @Override
    public double getBaseLabourCharge() {
        return 1200.00; // Base labour charge: Rs. 1,200.00
    }
}
