package com.alliance.parking.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Read-only view of a slot and its active vehicle, if any. */
public class ParkingSlotView {
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM, HH:mm");

    private final int slotNumber;
    private final boolean occupied;
    private final String vehicleNumber;
    private final String vehicleType;
    private final LocalDateTime entryTime;

    public ParkingSlotView(int slotNumber, boolean occupied, String vehicleNumber,
                           String vehicleType, LocalDateTime entryTime) {
        this.slotNumber = slotNumber;
        this.occupied = occupied;
        this.vehicleNumber = vehicleNumber;
        this.vehicleType = vehicleType;
        this.entryTime = entryTime;
    }

    public int getSlotNumber() { return slotNumber; }
    public boolean isOccupied() { return occupied; }
    public String getVehicleNumber() { return vehicleNumber == null ? "—" : vehicleNumber; }
    public String getVehicleType() { return vehicleType == null ? "—" : vehicleType; }
    public String getEntryTimeText() {
        return entryTime == null ? "—" : entryTime.format(DISPLAY_FORMAT);
    }
}
