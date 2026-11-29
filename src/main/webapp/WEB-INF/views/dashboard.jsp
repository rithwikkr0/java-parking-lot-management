<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Shopping Mall Parking Manager</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css">
</head>
<body>
<header class="topbar">
    <div class="brand-mark">P</div>
    <div>
        <p class="eyebrow">SHOPPING MALL OPERATIONS</p>
        <h1>Parking Lot Manager</h1>
    </div>
    <nav>
        <a href="${pageContext.request.contextPath}/parking">Dashboard</a>
        <a href="${pageContext.request.contextPath}/parking?tab=revenue">Daily revenue</a>
    </nav>
</header>

<main class="container">
    <c:if test="${not empty message}">
        <div class="notice success"><c:out value="${message}"/></div>
    </c:if>
    <c:if test="${not empty error}">
        <div class="notice danger"><c:out value="${error}"/></div>
    </c:if>
    <c:if test="${not empty loadError}">
        <div class="notice danger"><c:out value="${loadError}"/></div>
    </c:if>

    <section class="intro">
        <div>
            <p class="eyebrow">PARKING OVERVIEW</p>
            <h2>Keep every arrival and departure organized.</h2>
            <p class="muted">Ten managed slots · Automatic timestamps · Duration-based billing</p>
        </div>
        <div class="date-pill">Today: <c:out value="${report.date}"/></div>
    </section>

    <section class="summary-grid">
        <div class="summary-card">
            <span class="summary-label">Total slots</span>
            <strong>10</strong>
            <span class="summary-note">Parking capacity</span>
        </div>
        <div class="summary-card">
            <span class="summary-label">Occupied</span>
            <strong><c:out value="${occupiedCount}"/></strong>
            <span class="summary-note">Vehicles currently parked</span>
        </div>
        <div class="summary-card">
            <span class="summary-label">Available</span>
            <strong><c:out value="${availableCount}"/></strong>
            <span class="summary-note">Slots ready for use</span>
        </div>
        <div class="summary-card highlight-card">
            <span class="summary-label">Today's revenue</span>
            <strong>₹<c:out value="${report.totalRevenue}"/></strong>
            <span class="summary-note"><c:out value="${report.completedSessions}"/> completed sessions</span>
        </div>
    </section>

    <section class="action-grid">
        <article class="panel">
            <div class="panel-heading">
                <div><p class="eyebrow">VEHICLE ENTRY</p><h3>Register arrival</h3></div>
                <span class="panel-icon">＋</span>
            </div>
            <form method="post" action="${pageContext.request.contextPath}/parking" class="form-stack">
                <input type="hidden" name="action" value="park">
                <label for="registrationNumber">Registration number</label>
                <input id="registrationNumber" name="registrationNumber" placeholder="e.g. KA01AB1234" minlength="4" maxlength="30" required>
                <label for="vehicleType">Vehicle type</label>
                <select id="vehicleType" name="vehicleType" required>
                    <option value="Car">Car — ₹30/hour</option>
                    <option value="Bike">Bike — ₹15/hour</option>
                </select>
                <button type="submit">Assign parking slot</button>
            </form>
        </article>

        <article class="panel">
            <div class="panel-heading">
                <div><p class="eyebrow">VEHICLE EXIT</p><h3>Complete departure</h3></div>
                <span class="panel-icon exit-icon">↗</span>
            </div>
            <form method="post" action="${pageContext.request.contextPath}/parking" class="form-stack">
                <input type="hidden" name="action" value="exit">
                <label for="exitRegistrationNumber">Registration number</label>
                <input id="exitRegistrationNumber" name="registrationNumber" placeholder="Enter parked vehicle number" minlength="4" maxlength="30" required>
                <p class="helper">The system records the exit time, calculates the fee and releases the slot.</p>
                <button type="submit" class="secondary-button">Record exit &amp; calculate fee</button>
            </form>
        </article>
    </section>

    <section class="panel table-panel">
        <div class="panel-heading">
            <div><p class="eyebrow">LIVE OCCUPANCY</p><h3>Parking slot status</h3></div>
            <span class="small-note">Slots 1–10</span>
        </div>
        <div class="table-wrap">
            <table>
                <thead><tr><th>Slot</th><th>Status</th><th>Vehicle number</th><th>Type</th><th>Entry time</th></tr></thead>
                <tbody>
                <c:forEach items="${slots}" var="slot">
                    <tr>
                        <td class="slot-number">#<c:out value="${slot.slotNumber}"/></td>
                        <td><span class="status ${slot.occupied ? 'occupied' : 'available'}"><c:out value="${slot.occupied ? 'Occupied' : 'Available'}"/></span></td>
                        <td><c:out value="${slot.vehicleNumber}"/></td>
                        <td><c:out value="${slot.vehicleType}"/></td>
                        <td><c:out value="${slot.entryTimeText}"/></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty slots}"><tr><td colspan="5" class="empty-state">Slot information is not available.</td></tr></c:if>
                </tbody>
            </table>
        </div>
    </section>

    <section class="panel table-panel">
        <div class="panel-heading">
            <div><p class="eyebrow">PARKING HISTORY</p><h3>Recent sessions</h3></div>
            <span class="small-note">Latest 25 records</span>
        </div>
        <div class="table-wrap">
            <table>
                <thead><tr><th>Vehicle</th><th>Type</th><th>Slot</th><th>Entry</th><th>Exit</th><th>Status</th><th>Fee</th></tr></thead>
                <tbody>
                <c:forEach items="${recentRecords}" var="record">
                    <tr>
                        <td class="slot-number"><c:out value="${record.vehicleRegistrationNumber}"/></td>
                        <td><c:out value="${record.vehicleType}"/></td>
                        <td>#<c:out value="${record.slotNumber}"/></td>
                        <td><c:out value="${record.entryTimeText}"/></td>
                        <td><c:out value="${record.exitTimeText}"/></td>
                        <td><span class="status ${record.completed ? 'available' : 'occupied'}"><c:out value="${record.status}"/></span></td>
                        <td>₹<c:out value="${record.fee}"/></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty recentRecords}"><tr><td colspan="7" class="empty-state">No parking records yet. Register the first vehicle above.</td></tr></c:if>
                </tbody>
            </table>
        </div>
    </section>

    <section class="panel table-panel">
        <div class="panel-heading">
            <div><p class="eyebrow">DAILY REPORT</p><h3>Revenue for <c:out value="${report.date}"/></h3></div>
            <div class="revenue-total">₹<c:out value="${report.totalRevenue}"/></div>
        </div>
        <div class="table-wrap">
            <table>
                <thead><tr><th>Vehicle</th><th>Type</th><th>Slot</th><th>Duration</th><th>Billable hours</th><th>Exit time</th><th>Fee</th></tr></thead>
                <tbody>
                <c:forEach items="${report.records}" var="record">
                    <tr>
                        <td><c:out value="${record.vehicleRegistrationNumber}"/></td>
                        <td><c:out value="${record.vehicleType}"/></td>
                        <td>#<c:out value="${record.slotNumber}"/></td>
                        <td><c:out value="${record.durationMinutes}"/> min</td>
                        <td><c:out value="${record.billableHours}"/></td>
                        <td><c:out value="${record.exitTimeText}"/></td>
                        <td>₹<c:out value="${record.fee}"/></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty report.records}"><tr><td colspan="7" class="empty-state">No completed parking sessions for today.</td></tr></c:if>
                </tbody>
            </table>
        </div>
        <p class="footnote">Billing rule: minimum one hour; each additional partial hour is rounded up. Cars: ₹30/hour. Bikes: ₹15/hour.</p>
    </section>

    <footer>Java Micro-Project · Shopping Mall Parking Lot Management System · Data saved using JDBC and H2</footer>
</main>
</body>
</html>
