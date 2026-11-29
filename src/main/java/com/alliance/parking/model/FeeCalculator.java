package com.alliance.parking.model;

/** Contract implemented by each vehicle type to calculate its parking fee. */
public interface FeeCalculator {
    double calculateFee(long billableHours);
}
