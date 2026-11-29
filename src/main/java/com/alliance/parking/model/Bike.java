package com.alliance.parking.model;

public final class Bike extends Vehicle {
    public static final double HOURLY_RATE = 15.00;

    public Bike(String registrationNumber) {
        super(registrationNumber);
    }

    @Override
    public String getVehicleType() {
        return "Bike";
    }

    @Override
    public double getHourlyRate() {
        return HOURLY_RATE;
    }

    @Override
    public double calculateFee(long billableHours) {
        return billableHours * HOURLY_RATE;
    }
}
