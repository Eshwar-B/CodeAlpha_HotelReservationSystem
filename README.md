# CodeAlpha_HotelReservationSystem

Hotel Reservation System — CodeAlpha Java Programming Internship Project

A console + web hotel reservation application that lets users search rooms by
category and availability, create reservations with payment simulation, view and
cancel bookings, and inspect occupancy statistics. All bookings and room
availability are persisted to disk so data survives application restarts.

Built as a single self-contained Java application with an embedded HTTP server
and a vanilla HTML/CSS/JS frontend — no external application server or database
required.

> ⚠️ This is an educational demonstration application. Payments are strictly
> simulated — no real money or real payment gateway is involved.

---

## Features

| Feature | Description |
|---------|-------------|
| 🏨 Room listings | Browse all rooms with type (Standard / Deluxe / Suite) and availability |
| 🔍 Availability search | Search available rooms for a check-in / check-out date range |
| 📝 Create reservation | Book a room with customer name, dates, and payment method |
| 💳 Payment simulation | Simulated Cash / Card / UPI payment with bill and receipt |
| 📋 View reservations | See all active (PAID) reservations with totals |
| ❌ Cancel booking | Cancel a reservation and release the room back to available |
| 📊 Statistics | Room inventory, occupancy rate, active reservations, total revenue |
| 🛡️ Double-booking prevention | Overlapping date ranges for the same room are rejected |
| 📅 Date validation | Check-in/check-out validated (future dates, check-in before check-out) |
| 💾 File persistence | Reservations saved to `data/reservations.json`; survives restarts |
| 💻 Console UI | Original menu-driven console application still works |
| 🌐 Web UI | Modern responsive browser interface |

---

## Technologies used

- **Java 21** (compiles/runs on Java 24)
- **Maven 3.9.9** (build)
- **Gson 2.10.1** — JSON file persistence
- **JUnit 5 (junit-jupiter 5.10.0)** — unit testing
- **`com.sun.net.httpserver.HttpServer`** — embedded HTTP server (built into the JDK, zero extra dependency)
- **Frontend:** vanilla HTML5 / CSS3 / JavaScript (no framework)

---

## Architecture overview

The application is layered so the business logic is independent of the UI:

```
+---------------------+      HTTP/JSON API      +---------------------+
|  Browser (HTML/JS)  | <=====================> |  HotelServer        |
|  (webapp/)          |                         |  (embedded HttpServer)|
+---------------------+                         +---------------------+
                                                          |
                                                          v
                                                  +---------------------+
                                                  |  HotelService       |
                                                  |  (pure business logic)|
                                                  +---------------------+
                                                          |
                                                          v
                                                  +---------------------+
                                                  |  HotelRepository    |
                                                  |  (JSON file I/O)    |
                                                  +---------------------+
                                                          |
                                                          v
                                                  data/reservations.json
```

- `Room` / `Reservation` — data models
- `HotelService` — validation, double-booking prevention, pricing, cancellations (no console I/O)
- `HotelRepository` — JSON persistence via Gson, atomic-ish saves
- `HotelServer` — REST API + static frontend server
- `HotelConsoleApp` / `HotelReservation` — original console menu

---

## Project structure

```
hotel_reservation_system/
├── pom.xml
├── README.md
├── start.sh                  # POSIX startup script
├── start.bat                 # Windows startup script
├── src/
│   ├── main/
│   │   ├── java/com/github/codealpha/
│   │   │   ├── Room.java
│   │   │   ├── Reservation.java
│   │   │   ├── HotelService.java      # business logic + validation
│   │   │   ├── HotelRepository.java   # JSON persistence
│   │   │   ├── HotelServer.java       # embedded HTTP server + REST API
│   │   │   ├── HotelConsoleApp.java   # console menu UI
│   │   │   └── HotelReservation.java  # original entry point (thin wrapper)
│   │   └── resources/
│   │       └── webapp/
│   │           ├── index.html
│   │           ├── style.css
│   │           └── app.js
│   └── test/
│       └── java/com/github/codealpha/
│           └── HotelServiceTest.java  # 17 unit tests
└── data/                     # created at runtime: reservations.json
```

---

## Prerequisites

- **Java JDK 21 or newer** (tested with Java 24)
- **Maven 3.9.9** (or any recent Maven) — for building and running tests
- Network access is required only the first time to download Maven dependencies (Gson, JUnit)

No external database or application server is required.

---

## Installation

From the project root:

```bash
# 1. Build (compiles, runs tests, packages a JAR)
mvn -q package

# 2. Run the web server (starts embedded HTTP server + serves frontend)
java -cp "target/classes;<gson-jar-path>" com.github.codealpha.HotelServer 8088

# 3. Open the frontend
#    http://localhost:8088/
```

On Windows, replace `<gson-jar-path>` with the path to the downloaded Gson jar, e.g.:

```
%USERPROFILE%\.m2\repository\com\google\code\gson\gson\2.10.1\gson-2.10.1.jar
```

The provided `start.bat` / `start.sh` scripts locate Java, Maven, and Gson
automatically and handle the build + startup:

```bash
# POSIX (Git Bash / macOS / Linux)
./start.sh              # default port 8088
./start.sh 9090         # custom port

# Windows
start.bat               # default port 8088
start.bat 9090          # custom port
```

---

## Configuration

No configuration file is required. The app uses sensible defaults:

| Item | Default |
|------|---------|
| Server port | 8088 (configurable via `start.sh <port>` / `start.bat <port>`) |
| Data directory | `data/` (created in the project folder) |
| Reservations file | `data/reservations.json` |
| Sample rooms | 10 rooms (4 Deluxe, 4 Standard, 2 Suite), numbers 101–204 |
| Room rates (per night) | Deluxe $100, Standard $75, Suite $150 |
| Tax rate | 18% |

---

## Database setup

Persistence is file-based (JSON), so there is no database to install or
configure. On first startup, `data/reservations.json` is created automatically.

- To **reset all data** (start from a clean hotel), delete the `data/` folder
  and restart the application.
- To **back up** data, copy `data/reservations.json`.

---

## Startup commands

```bash
# Build and run tests
mvn test

# Package
mvn package

# Start the web server (default port 8088)
java -cp "target/classes;<gson-jar>" com.github.codealpha.HotelServer

# Or use the convenience script
./start.sh            # POSIX
start.bat             # Windows
```

**Application URL:** http://localhost:8088/

---

## Test commands

```bash
mvn test
```

**Result (verified):** 17 tests run, 0 failures, 0 errors.

Tests cover: room queries, category filtering, date validation, double-booking
prevention, non-overlapping re-booking, cancellation releasing a room, pricing
calculations, and occupancy statistics.

---

## Feature usage instructions

1. **Open the app:** http://localhost:8088/
2. **Dashboard:** view room inventory, occupancy rate, and revenue at a glance.
3. **Rooms:** browse all rooms; filter by Standard / Deluxe / Suite.
4. **Book a Room:** enter customer name, room number, check-in/check-out dates,
   and payment method (simulated). Review the bill estimate and confirm.
5. **My Reservations:** list active reservations; cancel any booking to release
   the room.
6. **Console mode:** run `HotelConsoleApp` / `HotelReservation` for the
   original menu-driven terminal application.

---

## Sample demonstration workflow

1. `./start.sh` → opens http://localhost:8088/
2. Dashboard shows 10 rooms, 0% occupancy.
3. Go to **Rooms** → filter "Suite" → see the 2 Suite rooms.
4. Go to **Book a Room** → "Jane Doe", Room 105, 2027-05-01 to 2027-05-03,
   payment "Card" → confirm → see booking confirmation with Booking ID.
5. Go to **My Reservations** → the new booking appears.
6. Click **Cancel** on the booking → room returns to Available.
7. Dashboard occupancy updates accordingly.

---

## Troubleshooting

| Problem | Likely cause | Fix |
|---------|--------------|-----|
| `Could not find java` | Java not on PATH / JAVA_HOME not set | Set JAVA_HOME or install JDK 21+ |
| `Could not find maven (mvn)` | Maven not installed | Install Maven or use the wrapper under `~/.m2/wrapper/...` |
| `Could not find gson jar` | Dependencies not downloaded | Run `mvn package` once to fetch Gson |
| Port already in use | Another app on 8088 | Use `./start.sh <other-port>` |
| Changes not persisting | `data/` folder read-only | Ensure the project folder is writable |

---

## Known limitations

- Single-user demo: no authentication or multi-user support.
- Prices and payments are simulated; not connected to a real payment gateway.
- Concurrency: designed for one demo user at a time (no row-level locking).
- File-based persistence: not suitable for high-write production workloads.

---

## Deployment instructions

This is a localhost demonstration application. To make it reachable on a
network, bind the server to `0.0.0.0` instead of localhost (modify
`HotelServer` to accept a bind address) and open the chosen port on the
firewall. Do **not** expose it to the internet without authentication — there
is no access control in this demo.

No paid services or subscriptions are required. Do not deploy to paid tiers
or create paid resources.

---

## API documentation

All endpoints return JSON. Base path: `/api`.

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/rooms` | GET | List all rooms (number, type, reserved status) |
| `/api/rooms/available?checkIn=...&checkOut=...` | GET | Rooms available for a date range |
| `/api/reservations` | GET | List active (PAID) reservations |
| `/api/reservations` | POST | Create a reservation (body: customerName, roomNumber, checkIn, checkOut, paymentMethod) |
| `/api/reservations/cancel` | POST | Cancel by customer name (body: customerName) |
| `/api/stats` | GET | Occupancy and revenue statistics |

Example create-reservation request:

```json
POST /api/reservations
{
  "customerName": "Jane Doe",
  "roomNumber": 103,
  "checkIn": "2027-04-10",
  "checkOut": "2027-04-12",
  "paymentMethod": "Card"
}
```

---

## Screenshot section

> Genuine screenshots of the running application can be captured by starting
> the server (`./start.sh`) and opening http://localhost:8088/ in a browser.
> The dashboard shows room inventory/occupancy stats; the Rooms page lists
> Standard/Deluxe/Suite rooms; the Book page captures customer, dates, and
> simulated payment and produces a booking confirmation with receipt.

---

## License

Created for the CodeAlpha Java Programming Internship as a learning example.
