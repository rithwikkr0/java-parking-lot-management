package com.alliance.parking.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Represents one parking session stored in the database. */
public class ParkingRecord {
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    private final long id;
    private final Vehicle vehicle;
    private final int slotNumber;
    private final LocalDateTime entryTime;
    private final LocalDateTime exitTime;
    private final long durationMinutes;
    private final long billableHours;
    private final double fee;
    private final boolean completed;

    public ParkingRecord(long id, Vehicle vehicle, int slotNumber,
                         LocalDateTime entryTime, LocalDateTime exitTime,
                         long durationMinutes, long billableHours,
                         double fee, boolean completed) {
        this.id = id;
        this.vehicle = vehicle;
        this.slotNumber = slotNumber;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.durationMinutes = durationMinutes;
        this.billableHours = billableHours;
        this.fee = fee;
        this.completed = completed;
    }

    public long getId() { return id; }
    public Vehicle getVehicle() { return vehicle; }
    public String getVehicleRegistrationNumber() { return vehicle.getRegistrationNumber(); }
    public String getVehicleType() { return vehicle.getVehicleType(); }
    public int getSlotNumber() { return slotNumber; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public long getDurationMinutes() { return durationMinutes; }
    public long getBillableHours() { return billableHours; }
    public double getFee() { return fee; }
    public boolean isCompleted() { return completed; }
    public String getStatus() { return completed ? "COMPLETED" : "ACTIVE"; }

    public String getEntryTimeText() {
        return entryTime == null ? "—" : entryTime.format(DISPLAY_FORMAT);
    }

    public String getExitTimeText() {
        return exitTime == null ? "Still parked" : exitTime.format(DISPLAY_FORMAT);
    }
}
