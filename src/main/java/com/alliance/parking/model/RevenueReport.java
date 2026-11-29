package com.alliance.parking.model;

import java.time.LocalDate;
import java.util.List;

public class RevenueReport {
    private final LocalDate date;
    private final List<ParkingRecord> records;
    private final double totalRevenue;

    public RevenueReport(LocalDate date, List<ParkingRecord> records, double totalRevenue) {
        this.date = date;
        this.records = List.copyOf(records);
        this.totalRevenue = totalRevenue;
    }

    public LocalDate getDate() { return date; }
    public List<ParkingRecord> getRecords() { return records; }
    public double getTotalRevenue() { return totalRevenue; }
    public int getCompletedSessions() { return records.size(); }
}
