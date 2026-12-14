package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Represents a depot worker: the class responsible for processing
 * customers from the queue, calculating the collection fee for their
 * parcel, and releasing (marking as collected) that parcel.
 *
 * Fee formula:
 * fee = (weight * 0.5) + (volume * 0.1) + (daysInDepot * 0.2)
 * If the parcel ID starts with 'X', a 10% discount is applied.
 * The result is rounded to 2 decimal places.
 */
public class Worker {

    private String name;

    /**
     * Creates a worker.
     *
     * @param name the worker's name (must not be null or blank)
     * @throws IllegalArgumentException if name is null or blank
     */
    public Worker(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Worker name must not be null or blank.");
        }

        this.name = name;
    }

    /**
     * @return the worker's name
     */
    public String getName() {
        return name;
    }

    /**
     * Calculates the collection fee for the given parcel.
     */
    public double calculateFee(Parcel parcel) {
        if (parcel == null) {
            throw new IllegalArgumentException("Parcel must not be null.");
        }

        double fee = (parcel.getWeight() * 0.5)
                + (parcel.getVolume() * 0.1)
                + (parcel.getDaysInDepot() * 0.2);

        if (parcel.getId().startsWith("X")) {
            fee = fee * 0.9;
        }

        return BigDecimal.valueOf(fee)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /**
     * Processes the customer at the front of the queue.
     */
    public ProcessingResult processNextCustomer(
            CustomerQueue queue, ParcelMap parcels) {

    	if (queue == null) {
    	    throw new IllegalArgumentException("Queue must not be null.");
    	}

    	if (parcels == null) {
    	    throw new IllegalArgumentException("Parcel map must not be null.");
        }

        if (queue.isEmpty()) {
            return ProcessingResult.failure(
                    "No customers are waiting.");
        }

        Customer customer = queue.peek();

        Parcel parcel = parcels.getParcel(customer.getParcelId());

        if (parcel == null) {
            queue.dequeue();

            Log.getInstance().logEvent(
                    "Customer " + customer.getName()
                    + " could not collect parcel "
                    + customer.getParcelId()
                    + ": parcel not found.");

            return ProcessingResult.failure(
                    "Parcel " + customer.getParcelId()
                    + " not found.");
        }

        if (parcel.isCollected()) {
            queue.dequeue();

            Log.getInstance().logEvent(
                    "Customer " + customer.getName()
                    + " could not collect parcel "
                    + parcel.getId()
                    + ": already collected.");

            return ProcessingResult.failure(
                    "Parcel " + parcel.getId()
                    + " is already collected.");
        }

        queue.dequeue();

        double fee = calculateFee(parcel);

        parcel.setCollected(true);

        ProcessingResult result =
                ProcessingResult.success(customer, parcel, fee);

        Log.getInstance().logEvent(result.getMessage());

        return result;
    }
}
