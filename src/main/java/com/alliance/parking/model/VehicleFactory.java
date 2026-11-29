package com.alliance.parking.model;

import java.util.Locale;

/** Creates the supported concrete vehicle class from a validated type name. */
public final class VehicleFactory {
    private VehicleFactory() { }

    public static Vehicle create(String registrationNumber, String type) {
        if (type == null) {
            throw new IllegalArgumentException("Select a vehicle type.");
        }
        return switch (type.trim().toLowerCase(Locale.ROOT)) {
            case "car" -> new Car(registrationNumber);
            case "bike" -> new Bike(registrationNumber);
            default -> throw new IllegalArgumentException("Vehicle type must be Car or Bike.");
        };
    }
}
