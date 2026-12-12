# CodeAlpha_HotelReservationSystem

Hotel Reservation System - CodeAlpha Java Programming Internship Project

## Project Overview

The **Hotel Reservation System** is a console-based Java application that allows users to manage hotel room bookings. Users can add new reservations, view available rooms, check room availability, cancel bookings, and generate reservation reports. The system demonstrates Java OOP concepts, file handling, and data management.

This project is designed as a learning example for Java programming, showing how to build a practical application with a command-line interface that persists data using file I/O.

## Features

| Feature | Description |
|---------|-------------|
| **Add Reservation** | Enter customer name, room number, room type, and dates |
| **View Reservations** | Display all current hotel reservations |
| **Check Availability** | Check if a room is available for specific dates |
| **Cancel Booking** | Remove a reservation by customer name or room number |
| **Room Status** | View room types and their current status |
| **Input Validation** | Validate dates, room numbers, and customer information |
| **Report Generation** | Generate summary reports of hotel occupancy |

## Requirements

- **Java**: JDK 8 or higher
- **No external libraries** required - uses standard Java JDK
- **File I/O** for persisting reservation data

## Installation

1. Navigate to the project directory
2. Compile the Java files
3. Run the application

The application requires no external dependencies and works with any standard Java installation.

## Usage

Upon running the application, a menu will be displayed:

1. **Add Reservation** - Enter customer details and room information
2. **View Reservations** - View all current hotel reservations
3. **Check Availability** - Check if a room is available for specific dates
4. **Cancel Booking** - Cancel an existing reservation
5. **Exit** - Exit the application

Choose an option (1-5):

The program will prompt you for hotel reservation details, including customer names, room numbers, room types, check-in/check-out dates, and will display current bookings and availability status.

## Project Structure

```
project-root/
├── src/
│   └── com.github.codealpha/
│       ├── Room.java           # Room data model class
│       ├── Reservation.java    # Reservation data class
│       └── HotelReservation.java  # Main CLI application
├── project_plan.md             # Project implementation plan
├── README.md                   # This file
└── .gitignore                  # Git ignore patterns
```

## Output Example

The application displays an attractive console output with reservation information:

```
================================================================
                    🏨 HOTEL RESERVATION SYSTEM 🏨
================================================================

Hotel Reservation Menu:
1. Add Reservation - Enter customer and room details
2. View Reservations - Display all current reservations
3. Check Availability - Check room availability for dates
4. Cancel Booking - Cancel an existing reservation
5. Exit - Exit the application

Choose an option (1-5): 1

Enter customer name: John Smith
Enter room number: 101
Enter room type: Deluxe
Enter check-in date (YYYY-MM-DD): 2024-01-15
Enter check-out date (YYYY-MM-DD): 2024-01-20

✅ Reservation added successfully!

Hotel Reservation Menu:
1. Add Reservation - Enter customer and room details
2. View Reservations - Display all current reservations
3. Check Availability - Check room availability for dates
4. Cancel Booking - Cancel an existing reservation
5. Exit - Exit the application

Choose an option (1-5): 2

Current Reservations:
--------------------
Customer: John Smith
Room: 101 (Deluxe)
Check-in: 2024-01-15
Check-out: 2024-01-20
Status: Confirmed
--------------------

================================================================
```

## License

This project is created for CodeAlpha Java Programming Internship as a learning example.