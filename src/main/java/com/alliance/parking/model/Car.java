package com.alliance.parking.model;

public final class Car extends Vehicle {
    public static final double HOURLY_RATE = 30.00;

    public Car(String registrationNumber) {
        super(registrationNumber);
    }

    @Override
    public String getVehicleType() {
        return "Car";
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
