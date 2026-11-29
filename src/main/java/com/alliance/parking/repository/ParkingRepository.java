package com.alliance.parking.repository;

import com.alliance.parking.config.Database;
import com.alliance.parking.exception.DuplicateVehicleException;
import com.alliance.parking.exception.ParkingFullException;
import com.alliance.parking.model.ParkingRecord;
import com.alliance.parking.model.ParkingSlotView;
import com.alliance.parking.model.Vehicle;
import com.alliance.parking.model.VehicleFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** JDBC data-access layer. SQL is kept out of the servlet and JSP files. */
public class ParkingRepository {
    public ParkingRecord parkVehicle(Vehicle vehicle, LocalDateTime entryTime)
            throws SQLException, DuplicateVehicleException, ParkingFullException {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement duplicate = connection.prepareStatement(
                        "SELECT 1 FROM parking_records WHERE registration_number = ? AND status = 'ACTIVE'")) {
                    duplicate.setString(1, vehicle.getRegistrationNumber());
                    try (ResultSet result = duplicate.executeQuery()) {
                        if (result.next()) {
                            throw new DuplicateVehicleException("This vehicle is already parked.");
                        }
                    }
                }

                int slotNumber = findAvailableSlot(connection);
                if (slotNumber < 0) {
                    throw new ParkingFullException("All 10 parking slots are occupied.");
                }

                try (PreparedStatement occupy = connection.prepareStatement(
                        "UPDATE parking_slots SET occupied = TRUE WHERE slot_number = ? AND occupied = FALSE")) {
                    occupy.setInt(1, slotNumber);
                    if (occupy.executeUpdate() != 1) {
                        throw new SQLException("The selected slot is no longer available. Please retry.");
                    }
                }

                long id;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO parking_records(registration_number, vehicle_type, slot_number, "
                                + "entry_time, status) VALUES (?, ?, ?, ?, 'ACTIVE')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    insert.setString(1, vehicle.getRegistrationNumber());
                    insert.setString(2, vehicle.getVehicleType());
                    insert.setInt(3, slotNumber);
                    insert.setTimestamp(4, Timestamp.valueOf(entryTime));
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Database did not return a parking record ID.");
                        }
                        id = keys.getLong(1);
                    }
                }

                connection.commit();
                return new ParkingRecord(id, vehicle, slotNumber, entryTime,
                        null, 0, 0, 0.0, false);
            } catch (SQLException | DuplicateVehicleException | ParkingFullException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private int findAvailableSlot(Connection connection) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT slot_number FROM parking_slots WHERE occupied = FALSE ORDER BY slot_number")) {
            try (ResultSet result = query.executeQuery()) {
                return result.next() ? result.getInt("slot_number") : -1;
            }
        }
    }

    public ParkingRecord findActiveByRegistration(String registrationNumber) throws SQLException {
        String sql = "SELECT * FROM parking_records WHERE registration_number = ? AND status = 'ACTIVE' "
                + "ORDER BY id DESC FETCH FIRST 1 ROW ONLY";
        try (Connection connection = Database.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, registrationNumber);
            try (ResultSet result = query.executeQuery()) {
                return result.next() ? mapRecord(result) : null;
            }
        }
    }

    public void completeExit(ParkingRecord activeRecord, LocalDateTime exitTime,
                             long durationMinutes, long billableHours, double fee) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE parking_records SET exit_time = ?, duration_minutes = ?, billable_hours = ?, "
                                + "fee = ?, status = 'COMPLETED' WHERE id = ? AND status = 'ACTIVE'")) {
                    update.setTimestamp(1, Timestamp.valueOf(exitTime));
                    update.setLong(2, durationMinutes);
                    update.setLong(3, billableHours);
                    update.setDouble(4, fee);
                    update.setLong(5, activeRecord.getId());
                    if (update.executeUpdate() != 1) {
                        throw new SQLException("The active parking record changed. Please retry.");
                    }
                }

                try (PreparedStatement release = connection.prepareStatement(
                        "UPDATE parking_slots SET occupied = FALSE WHERE slot_number = ?")) {
                    release.setInt(1, activeRecord.getSlotNumber());
                    if (release.executeUpdate() != 1) {
                        throw new SQLException("Could not release the parking slot.");
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public List<ParkingSlotView> getSlotStatus() throws SQLException {
        String sql = "SELECT s.slot_number, s.occupied, r.registration_number, r.vehicle_type, r.entry_time "
                + "FROM parking_slots s LEFT JOIN parking_records r "
                + "ON r.slot_number = s.slot_number AND r.status = 'ACTIVE' "
                + "ORDER BY s.slot_number";
        List<ParkingSlotView> slots = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet result = query.executeQuery()) {
            while (result.next()) {
                Timestamp entry = result.getTimestamp("entry_time");
                slots.add(new ParkingSlotView(
                        result.getInt("slot_number"),
                        result.getBoolean("occupied"),
                        result.getString("registration_number"),
                        result.getString("vehicle_type"),
                        entry == null ? null : entry.toLocalDateTime()));
            }
        }
        return slots;
    }

    public List<ParkingRecord> getRecentRecords() throws SQLException {
        List<ParkingRecord> records = new ArrayList<>();
        String sql = "SELECT * FROM parking_records ORDER BY id DESC FETCH FIRST 25 ROWS ONLY";
        try (Connection connection = Database.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet result = query.executeQuery()) {
            while (result.next()) {
                records.add(mapRecord(result));
            }
        }
        return records;
    }

    public List<ParkingRecord> getCompletedBetween(LocalDateTime start, LocalDateTime end)
            throws SQLException {
        List<ParkingRecord> records = new ArrayList<>();
        String sql = "SELECT * FROM parking_records WHERE status = 'COMPLETED' "
                + "AND exit_time >= ? AND exit_time < ? ORDER BY exit_time DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setTimestamp(1, Timestamp.valueOf(start));
            query.setTimestamp(2, Timestamp.valueOf(end));
            try (ResultSet result = query.executeQuery()) {
                while (result.next()) {
                    records.add(mapRecord(result));
                }
            }
        }
        return records;
    }

    private ParkingRecord mapRecord(ResultSet result) throws SQLException {
        String type = result.getString("vehicle_type");
        Vehicle vehicle = VehicleFactory.create(result.getString("registration_number"), type);
        Timestamp exitTimestamp = result.getTimestamp("exit_time");
        boolean completed = "COMPLETED".equalsIgnoreCase(result.getString("status"));
        return new ParkingRecord(
                result.getLong("id"), vehicle, result.getInt("slot_number"),
                result.getTimestamp("entry_time").toLocalDateTime(),
                exitTimestamp == null ? null : exitTimestamp.toLocalDateTime(),
                result.getLong("duration_minutes"), result.getLong("billable_hours"),
                result.getDouble("fee"), completed);
    }
}
