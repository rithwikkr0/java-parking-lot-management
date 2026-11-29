# Shopping Mall Parking Lot Management System

A Java web application (Jakarta Servlet 6.0, JSP/JSTL, JDBC, and embedded H2) for managing shopping mall vehicle arrivals, slot allocation, departures, hourly fee billing, and daily revenue reporting.

![Parking Lot Manager Dashboard (Synthetic Demo)](docs/dashboard-demo.png)

---

## Features

- **Vehicle Registration & Slot Allocation**: Registers `Car` (₹30/hour) and `Bike` (₹15/hour) arrivals via `VehicleFactory` and allocates the lowest available slot across 10 managed slots (`#1`–`#10`) inside a JDBC transaction.
- **Entry & Exit Tracking**: Records entry/exit timestamps, calculates duration in minutes and billable hours (`Math.max(1, (totalSeconds + 3599) / 3600)`), and releases the occupied slot upon departure.
- **Validation & Thread Safety**: Rejects duplicate active registrations (`DuplicateVehicleException`), full-capacity arrivals (`ParkingFullException`), unknown exits (`VehicleNotFoundException`), and invalid registration lengths (`4–30` characters). Slot allocation and exit billing are synchronized in `ParkingService`.
- **Daily Revenue Reporting**: Aggregates completed sessions for the current date using Java Streams (`ParkingService.getDailyRevenue`) and logs report views asynchronously on a daemon thread (`AuditLogger`).
- **MVC Web Dashboard**: `ParkingServlet` (`@WebServlet("/parking")`) + `WEB-INF/views/dashboard.jsp` with JSTL tags and flash messages.

---

## Tech Stack

- **Language**: Java 17 (`maven.compiler.release = 17`, verified building & running on Eclipse Temurin JDK 25)
- **Web Layer**: Jakarta Servlet API 6.0 (`provided`), Jakarta JSTL 3.0 (`jakarta.servlet.jsp.jstl-api` + GlassFish JSTL)
- **Database**: Embedded H2 (`com.h2database:h2:2.5.252`) via JDBC (`ParkingRepository`)
- **Build & Packaging**: Apache Maven 3.x (`war` packaging -> `target/mall-parking.war`)
- **Application Server**: **Apache Tomcat 10.1+** (required for Jakarta EE 10 / `jakarta.servlet.*`; Tomcat 9 and older use `javax.servlet.*` and are incompatible)

---

## Prerequisites

- **JDK 17+** (verified with OpenJDK 25.0.4.1 LTS)
- **Apache Maven 3.8+** (verified with Maven 3.10.0)
- **Apache Tomcat 10.1.x** (verified with Tomcat 10.1.61)

---

## Database Setup & Configuration

No external database server is required. On servlet startup (`ParkingServlet.init()`), `Database.initialize()` automatically creates the embedded H2 database and reconciles slot state:

- **Database file**: `${user.home}/.mall-parking/parkingdb.mv.db`
- **JDBC URL**: `jdbc:h2:file:${user.home}/.mall-parking/parkingdb;DB_CLOSE_ON_EXIT=FALSE`
- **Default local embedded credentials**: username `sa`, password `""` (empty, hardcoded in `Database.java` for embedded file access)
- **Audit log**: `${user.home}/.mall-parking/audit.log`
- **Tables initialized**: `parking_slots` (10 rows, slots `1..10`) and `parking_records`

### Sample Environment Variables / Isolated Storage

`Database.java` currently resolves `System.getProperty("user.home")` rather than reading `.env` directly. To run an isolated instance or prepare externalized configuration, see [`.env.example`](.env.example) or pass `-Duser.home=<custom-dir>` via `CATALINA_OPTS`:

```powershell
$env:CATALINA_OPTS = "-Duser.home=C:\temp\parking-demo-home"
```

---

## Build & Deployment

### Build the WAR

```powershell
mvn clean package
```

Or use the included PowerShell helper:

```powershell
.\build.ps1
```

This produces `target/mall-parking.war`.

### Deploy to Apache Tomcat 10.1+

1. Copy `target/mall-parking.war` to `$TOMCAT_HOME/webapps/mall-parking.war` (or run `.\build.ps1 -Deploy -TomcatHome C:\path\to\tomcat`).
2. Start Tomcat (`startup.bat` / `catalina.bat run`) with `JAVA_HOME` pointing to JDK 17+.
3. Open `http://localhost:8080/mall-parking/` (redirects to `/mall-parking/parking`).

---

## Verification & Checks

The following build and live Tomcat 10.1.61 deployment smoke checks were executed using isolated storage and **synthetic vehicle data**:

| Check | Outcome | Details |
|---|---|---|
| `mvn clean package` | **Passed** | Compiled 16 Java source files (`javac` release 17) and packaged `target/mall-parking.war`. |
| Automated unit tests (`mvn test`) | **None Present** | `src/test` is not present in the project (`No tests to run`). |
| Live Tomcat 10.1.61 WAR deployment | **Passed** | `GET /mall-parking/parking` returned HTTP `200 OK`; H2 DB and `audit.log` initialized cleanly. |
| Synthetic Park / Exit / Fee / Revenue flow | **Passed** | Parked `KA01SYN101` (Car → Slot #1), `KA02SYN202` (Bike → Slot #2), `KA03SYN303` (Car → Slot #3); exited `KA01SYN101` (₹30.00 fee, Slot #1 released); verified duplicate `KA02SYN202` and missing `KA99NONE00` error handling; verified `?tab=revenue` (`₹30.0`, `1 completed sessions`). |

---

## Known Limitations

- Fixed capacity of 10 slots initialized in `Database.java`.
- Embedded H2 file mode assumes a single JVM/Tomcat process owns the database file.
- No automated JUnit tests exist in `src/test`; functional validation relies on live servlet/Tomcat smoke testing.
- Database credentials (`sa` / `""`) and directory path are currently defined in `Database.java` rather than externalized via environment variables.

---

## License

This project is licensed under the [MIT License](LICENSE).
