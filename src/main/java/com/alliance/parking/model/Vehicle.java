package com.alliance.parking.model;

import java.util.Locale;

/** Abstract parent class for every supported vehicle type. */
public abstract class Vehicle implements FeeCalculator {
    private final String registrationNumber;

    protected Vehicle(String registrationNumber) {
        this.registrationNumber = registrationNumber.trim().toUpperCase(Locale.ROOT);
    }

    public final String getRegistrationNumber() {
        return registrationNumber;
    }

    /** Overloaded fee helper for a future discount rule; the normal rate is unchanged. */
    public double calculateFee(long billableHours, double discountPercent) {
        if (discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("Discount must be between 0 and 100 percent.");
        }
        return calculateFee(billableHours) * (1.0 - discountPercent / 100.0);
    }

    public abstract String getVehicleType();

    public abstract double getHourlyRate();
}
