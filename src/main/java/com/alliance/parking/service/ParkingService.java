package com.alliance.parking.service;

import com.alliance.parking.exception.DuplicateVehicleException;
import com.alliance.parking.exception.ParkingFullException;
import com.alliance.parking.exception.VehicleNotFoundException;
import com.alliance.parking.model.ParkingRecord;
import com.alliance.parking.model.ParkingSlotView;
import com.alliance.parking.model.RevenueReport;
import com.alliance.parking.model.Vehicle;
import com.alliance.parking.model.VehicleFactory;
import com.alliance.parking.repository.ParkingRepository;

import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/** Application service: validation, billing rules, and thread-safe operations. */
public class ParkingService {
    private final ParkingRepository repository = new ParkingRepository();
    private final AuditLogger auditLogger = new AuditLogger();

    /**
     * synchronized prevents two servlet request threads in this application instance
     * from being assigned the same slot at the same time.
     */
    public synchronized ParkingRecord parkVehicle(String registrationNumber, String vehicleType)
            throws ParkingFullException, DuplicateVehicleException {
        String registration = normalizeRegistration(registrationNumber);
        Vehicle vehicle = VehicleFactory.create(registration, vehicleType);
        try {
            ParkingRecord record = repository.parkVehicle(vehicle, LocalDateTime.now());
            auditLogger.log("ENTRY | vehicle=" + registration + " | type=" + vehicleType
                    + " | slot=" + record.getSlotNumber());
            return record;
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    public synchronized ParkingRecord exitVehicle(String registrationNumber)
            throws VehicleNotFoundException {
        String registration = normalizeRegistration(registrationNumber);
        try {
            ParkingRecord active = repository.findActiveByRegistration(registration);
            if (active == null) {
                throw new VehicleNotFoundException("No active parking session was found for " + registration + ".");
            }

            LocalDateTime exitTime = LocalDateTime.now();
            Duration duration = Duration.between(active.getEntryTime(), exitTime);
            if (duration.isNegative()) {
                duration = Duration.ZERO;
            }

            long totalSeconds = duration.getSeconds();
            long billableHours = Math.max(1, (totalSeconds + 3599) / 3600);
            long durationMinutes = duration.toMinutes();
            double fee = active.getVehicle().calculateFee(billableHours);
            repository.completeExit(active, exitTime, durationMinutes, billableHours, fee);

            ParkingRecord receipt = new ParkingRecord(active.getId(), active.getVehicle(),
                    active.getSlotNumber(), active.getEntryTime(), exitTime,
                    durationMinutes, billableHours, fee, true);
            auditLogger.log("EXIT | vehicle=" + registration + " | slot=" + active.getSlotNumber()
                    + " | billableHours=" + billableHours + " | fee=" + fee);
            return receipt;
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    public List<ParkingSlotView> getSlotStatus() {
        try {
            return repository.getSlotStatus();
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    public List<ParkingRecord> getRecentRecords() {
        try {
            return repository.getRecentRecords();
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    public RevenueReport getDailyRevenue(LocalDate date) {
        try {
            List<ParkingRecord> completed = repository.getCompletedBetween(
                    date.atStartOfDay(), date.plusDays(1).atStartOfDay());
            // CO4: collection processing with a lambda expression and the Stream API.
            double total = completed.stream().mapToDouble(record -> record.getFee()).sum();
            return new RevenueReport(date, completed, total);
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    /** CO3: start a small background thread to audit report access. */
    public void auditReportViewedAsync(LocalDate date) {
        Thread worker = new Thread(
                () -> auditLogger.log("REPORT_VIEW | date=" + date),
                "parking-report-audit");
        worker.setDaemon(true);
        worker.start();
    }

    private String normalizeRegistration(String registrationNumber) {
        if (registrationNumber == null || registrationNumber.isBlank()) {
            throw new IllegalArgumentException("Vehicle registration number cannot be blank.");
        }
        String normalized = registrationNumber.trim().replaceAll("\\s+", "")
                .toUpperCase(Locale.ROOT);
        if (normalized.length() < 4 || normalized.length() > 30) {
            throw new IllegalArgumentException("Registration number must contain 4 to 30 characters.");
        }
        return normalized;
    }

    private IllegalStateException databaseError(SQLException cause) {
        return new IllegalStateException("The parking database could not complete the request. "
                + "Check that the application has write access to the user home directory.", cause);
    }
}
