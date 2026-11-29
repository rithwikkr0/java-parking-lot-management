package com.alliance.parking.web;

import com.alliance.parking.config.Database;
import com.alliance.parking.exception.DuplicateVehicleException;
import com.alliance.parking.exception.ParkingFullException;
import com.alliance.parking.exception.VehicleNotFoundException;
import com.alliance.parking.model.ParkingRecord;
import com.alliance.parking.model.ParkingSlotView;
import com.alliance.parking.model.RevenueReport;
import com.alliance.parking.service.ParkingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** CO5: Servlet controller for HTTP requests and JSP views. */
@WebServlet("/parking")
public class ParkingServlet extends HttpServlet {
    private ParkingService parkingService;

    @Override
    public void init() throws ServletException {
        try {
            Database.initialize();
            parkingService = new ParkingService();
        } catch (SQLException e) {
            throw new ServletException("Could not initialize the parking database.", e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        LocalDate today = LocalDate.now();
        try {
            List<ParkingSlotView> slots = parkingService.getSlotStatus();
            request.setAttribute("slots", slots);
            long occupiedCount = slots.stream().filter(ParkingSlotView::isOccupied).count();
            request.setAttribute("occupiedCount", occupiedCount);
            request.setAttribute("availableCount", slots.size() - occupiedCount);
            request.setAttribute("recentRecords", parkingService.getRecentRecords());
            RevenueReport report = parkingService.getDailyRevenue(today);
            request.setAttribute("report", report);
            if ("revenue".equalsIgnoreCase(request.getParameter("tab"))) {
                parkingService.auditReportViewedAsync(today);
            }
        } catch (RuntimeException e) {
            getServletContext().log("Could not load parking dashboard", e);
            request.setAttribute("loadError", "Dashboard data could not be loaded. Check the server log.");
            request.setAttribute("slots", List.of());
            request.setAttribute("occupiedCount", 0);
            request.setAttribute("availableCount", 0);
            request.setAttribute("recentRecords", List.of());
            request.setAttribute("report", new RevenueReport(today, List.of(), 0.0));
        }

        HttpSession session = request.getSession();
        moveFlash(session, request, "flashMessage", "message");
        moveFlash(session, request, "flashError", "error");
        request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        String action = request.getParameter("action");

        try {
            if ("park".equals(action)) {
                ParkingRecord record = parkingService.parkVehicle(
                        request.getParameter("registrationNumber"),
                        request.getParameter("vehicleType"));
                session.setAttribute("flashMessage", "Vehicle " + record.getVehicleRegistrationNumber()
                        + " assigned to Slot " + record.getSlotNumber() + ". Entry time: "
                        + record.getEntryTimeText() + ".");
            } else if ("exit".equals(action)) {
                ParkingRecord receipt = parkingService.exitVehicle(request.getParameter("registrationNumber"));
                session.setAttribute("flashMessage", "Exit recorded for "
                        + receipt.getVehicleRegistrationNumber() + ". Duration: "
                        + receipt.getDurationMinutes() + " minute(s); billable hours: "
                        + receipt.getBillableHours() + "; fee: ₹"
                        + String.format(java.util.Locale.ROOT, "%.2f", receipt.getFee()) + ".");
            } else {
                throw new IllegalArgumentException("Choose a valid parking operation.");
            }
        } catch (ParkingFullException | DuplicateVehicleException | VehicleNotFoundException
                 | IllegalArgumentException e) {
            session.setAttribute("flashError", e.getMessage());
        } catch (Exception e) {
            getServletContext().log("Parking operation failed", e);
            session.setAttribute("flashError",
                    "The operation could not be completed. Check the application/server log.");
        }

        response.sendRedirect(request.getContextPath() + "/parking");
    }

    private void moveFlash(HttpSession session, HttpServletRequest request,
                           String sessionName, String requestName) {
        Object value = session.getAttribute(sessionName);
        if (value != null) {
            request.setAttribute(requestName, value);
            session.removeAttribute(sessionName);
        }
    }
}
