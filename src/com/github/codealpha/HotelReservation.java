package com.github.codealpha;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Hotel Reservation System - A console-based hotel management application.
 * Supports booking, viewing, checking availability, and canceling reservations.
 */
public class HotelReservation {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final List<Room> rooms;
    private final List<Reservation> reservations;
    private final Scanner scanner;

    public HotelReservation() {
        this.rooms = new ArrayList<>();
        this.reservations = new ArrayList<>();
        this.scanner = new Scanner(System.in);
        initializeRooms();
    }

    /**
     * Initialize the hotel with sample rooms of different types.
     */
    private void initializeRooms() {
        rooms.add(new Room(101, "Deluxe"));
        rooms.add(new Room(102, "Deluxe"));
        rooms.add(new Room(103, "Standard"));
        rooms.add(new Room(104, "Standard"));
        rooms.add(new Room(105, "Suite"));
        rooms.add(new Room(106, "Suite"));
        rooms.add(new Room(201, "Deluxe"));
        rooms.add(new Room(202, "Standard"));
        rooms.add(new Room(203, "Standard"));
        rooms.add(new Room(204, "Deluxe"));
    }

    /**
     * Find a room by its number.
     */
    private Room findRoom(int roomNumber) {
        for (Room room : rooms) {
            if (room.getRoomNumber() == roomNumber) {
                return room;
            }
        }
        return null;
    }

    /**
     * Check if a room is available for the given date range.
     * Uses proper date overlap detection: two ranges overlap if
     * (existingCheckIn < newCheckOut) AND (existingCheckOut > newCheckIn)
     */
    private boolean isRoomAvailable(int roomNumber, String checkInStr, String checkOutStr) {
        Room room = findRoom(roomNumber);
        if (room == null) {
            return false;
        }

        LocalDate checkIn, checkOut;
        try {
            checkIn = LocalDate.parse(checkInStr, DATE_FORMATTER);
            checkOut = LocalDate.parse(checkOutStr, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return false; // Invalid dates
        }

        // Room is not reserved at all - available
        if (!room.isReserved()) {
            return true;
        }

        // Check for overlapping reservations
        for (Reservation reservation : reservations) {
            if (reservation.getRoomNumber() == roomNumber) {
                LocalDate existingCheckIn = LocalDate.parse(reservation.getCheckInDate(), DATE_FORMATTER);
                LocalDate existingCheckOut = LocalDate.parse(reservation.getCheckOutDate(), DATE_FORMATTER);

                // Overlap exists if: existingCheckIn < newCheckOut AND existingCheckOut > newCheckIn
                if (existingCheckIn.isBefore(checkOut) && existingCheckOut.isAfter(checkIn)) {
                    return false; // Overlapping reservation found
                }
            }
        }
        return true; // No overlapping reservations found
    }

    /**
     * Validate and parse a date string.
     */
    private LocalDate parseDate(String dateStr, String fieldName) {
        try {
            return LocalDate.parse(dateStr, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                String.format("Invalid %s format. Please use YYYY-MM-DD (e.g., 2024-12-25)", fieldName)
            );
        }
    }

    /**
     * Validate customer name is not empty.
     */
    private String validateCustomerName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        return name.trim();
    }

    /**
     * Validate room number is positive and exists.
     */
    private int validateRoomNumber(String input) {
        try {
            int roomNumber = Integer.parseInt(input.trim());
            if (roomNumber <= 0) {
                throw new IllegalArgumentException("Room number must be a positive integer.");
            }
            if (findRoom(roomNumber) == null) {
                throw new IllegalArgumentException("Room " + roomNumber + " does not exist.");
            }
            return roomNumber;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Room number must be a valid integer.");
        }
    }

    /**
     * Validate dates: check-in must be before check-out, both must be today or future.
     */
    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        LocalDate today = LocalDate.now();
        if (checkIn.isBefore(today)) {
            throw new IllegalArgumentException("Check-in date cannot be in the past. Today is " + today);
        }
        if (checkOut.isBefore(today)) {
            throw new IllegalArgumentException("Check-out date cannot be in the past. Today is " + today);
        }
        if (checkIn.isAfter(checkOut)) {
            throw new IllegalArgumentException("Check-in date must be before check-out date.");
        }
        if (checkIn.equals(checkOut)) {
            throw new IllegalArgumentException("Check-in and check-out dates cannot be the same (minimum 1 night stay).");
        }
    }

    /**
     * Add a new reservation with full validation.
     */
    public void addReservation() {
        printHeader("ADD NEW RESERVATION");

        try {
            System.out.print("Enter customer name: ");
            String customerName = validateCustomerName(scanner.nextLine());

            System.out.print("Enter room number: ");
            int roomNumber = validateRoomNumber(scanner.nextLine());

            Room room = findRoom(roomNumber);
            System.out.println("Room type: " + room.getRoomType() + " (auto-detected)");

            System.out.print("Enter check-in date (YYYY-MM-DD): ");
            String checkInStr = scanner.nextLine().trim();

            System.out.print("Enter check-out date (YYYY-MM-DD): ");
            String checkOutStr = scanner.nextLine().trim();

            // Parse and validate dates
            LocalDate checkIn = parseDate(checkInStr, "check-in date");
            LocalDate checkOut = parseDate(checkOutStr, "check-out date");
            validateDates(checkIn, checkOut);

            // Check availability
            if (isRoomAvailable(roomNumber, checkInStr, checkOutStr)) {
                room.setReserved(true);
                room.setCustomerName(customerName);
                room.setCheckInDate(checkInStr);
                room.setCheckOutDate(checkOutStr);
                reservations.add(new Reservation(customerName, roomNumber, room.getRoomType(), checkInStr, checkOutStr));
                printSuccess("Reservation added successfully!");
                printReservationSummary(customerName, roomNumber, room.getRoomType(), checkInStr, checkOutStr);
            } else {
                printError("Room " + roomNumber + " is not available for the selected dates.");
                // Show conflicting reservations
                showConflicts(roomNumber, checkInStr, checkOutStr);
            }
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

    /**
     * Show conflicting reservations for a room and date range.
     */
    private void showConflicts(int roomNumber, String checkInStr, String checkOutStr) {
        System.out.println("\n  Conflicting reservations:");
        for (Reservation r : reservations) {
            if (r.getRoomNumber() == roomNumber) {
                System.out.println("    - " + r.getCustomerName() + " (" + r.getCheckInDate() + " to " + r.getCheckOutDate() + ")");
            }
        }
    }

    /**
     * View all current reservations with improved formatting.
     */
    public void viewReservations() {
        printHeader("CURRENT HOTEL RESERVATIONS");

        if (reservations.isEmpty()) {
            printInfo("No current reservations.");
        } else {
            System.out.printf("%-20s %-8s %-10s %-12s %-12s%n",
                "CUSTOMER", "ROOM", "TYPE", "CHECK-IN", "CHECK-OUT");
            printSeparator(62);
            for (Reservation r : reservations) {
                System.out.printf("%-20s %-8d %-10s %-12s %-12s%n",
                    truncate(r.getCustomerName(), 20),
                    r.getRoomNumber(),
                    truncate(r.getRoomType(), 10),
                    r.getCheckInDate(),
                    r.getCheckOutDate());
            }
            printSeparator(62);
            System.out.println("Total reservations: " + reservations.size());
        }
        printFooter();
    }

    /**
     * Check availability of a specific room for given dates.
     */
    public void checkAvailability() {
        printHeader("CHECK ROOM AVAILABILITY");

        try {
            System.out.print("Enter room number to check: ");
            int roomNumber = validateRoomNumber(scanner.nextLine());

            Room room = findRoom(roomNumber);
            System.out.println("Room " + roomNumber + " is a " + room.getRoomType() + " room.");

            System.out.print("Enter check-in date (YYYY-MM-DD): ");
            String checkInStr = scanner.nextLine().trim();

            System.out.print("Enter check-out date (YYYY-MM-DD): ");
            String checkOutStr = scanner.nextLine().trim();

            LocalDate checkIn = parseDate(checkInStr, "check-in date");
            LocalDate checkOut = parseDate(checkOutStr, "check-out date");
            validateDates(checkIn, checkOut);

            if (isRoomAvailable(roomNumber, checkInStr, checkOutStr)) {
                printSuccess("Room " + roomNumber + " (" + room.getRoomType() + ") is AVAILABLE for "
                    + checkInStr + " to " + checkOutStr);
            } else {
                printError("Room " + roomNumber + " (" + room.getRoomType() + ") is NOT available for "
                    + checkInStr + " to " + checkOutStr);
                showConflicts(roomNumber, checkInStr, checkOutStr);
            }
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

    /**
     * Cancel a reservation by customer name.
     */
    public void cancelReservation() {
        printHeader("CANCEL RESERVATION");

        try {
            System.out.print("Enter customer name to cancel: ");
            String customerName = validateCustomerName(scanner.nextLine());

            boolean removed = false;
            for (int i = 0; i < reservations.size(); i++) {
                Reservation reservation = reservations.get(i);
                if (reservation.getCustomerName().equalsIgnoreCase(customerName)) {
                    Room room = findRoom(reservation.getRoomNumber());
                    if (room != null) {
                        room.setReserved(false);
                        room.setCustomerName("");
                        room.setCheckInDate("");
                        room.setCheckOutDate("");
                    }
                    reservations.remove(i);
                    printSuccess("Reservation cancelled for: " + customerName);
                    removed = true;
                    break;
                }
            }
            if (!removed) {
                printError("No reservation found for customer: " + customerName);
            }
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

    /**
     * View all rooms with their current status.
     */
    public void viewRoomStatus() {
        printHeader("ALL ROOMS STATUS");

        System.out.printf("%-8s %-10s %-12s %-20s %-12s %-12s%n",
            "ROOM", "TYPE", "STATUS", "CUSTOMER", "CHECK-IN", "CHECK-OUT");
        printSeparator(74);

        int available = 0, occupied = 0;
        for (Room room : rooms) {
            String status = room.isReserved() ? "OCCUPIED" : "AVAILABLE";
            if (room.isReserved()) occupied++; else available++;

            System.out.printf("%-8d %-10s %-12s %-20s %-12s %-12s%n",
                room.getRoomNumber(),
                truncate(room.getRoomType(), 10),
                status,
                truncate(room.getCustomerName(), 20),
                room.getCheckInDate().isEmpty() ? "-" : room.getCheckInDate(),
                room.getCheckOutDate().isEmpty() ? "-" : room.getCheckOutDate());
        }
        printSeparator(74);
        System.out.printf("Summary: %d rooms total | %d available | %d occupied (%.1f%% occupancy)%n",
            rooms.size(), available, occupied,
            rooms.isEmpty() ? 0 : (occupied * 100.0 / rooms.size()));
        printFooter();
    }

    /**
     * Display occupancy statistics.
     */
    public void viewStatistics() {
        printHeader("HOTEL STATISTICS");

        int totalRooms = rooms.size();
        long deluxeCount = rooms.stream().filter(r -> "Deluxe".equals(r.getRoomType())).count();
        long standardCount = rooms.stream().filter(r -> "Standard".equals(r.getRoomType())).count();
        long suiteCount = rooms.stream().filter(r -> "Suite".equals(r.getRoomType())).count();

        int occupied = (int) rooms.stream().filter(Room::isReserved).count();
        int available = totalRooms - occupied;
        double occupancyRate = totalRooms > 0 ? (occupied * 100.0 / totalRooms) : 0;

        System.out.println("Room Inventory:");
        System.out.println("  Total Rooms:    " + totalRooms);
        System.out.println("  Deluxe:         " + deluxeCount);
        System.out.println("  Standard:       " + standardCount);
        System.out.println("  Suite:          " + suiteCount);
        System.out.println();
        System.out.println("Current Occupancy:");
        System.out.println("  Occupied:       " + occupied);
        System.out.println("  Available:      " + available);
        System.out.printf("  Occupancy Rate: %.1f%%%n", occupancyRate);
        System.out.println();
        System.out.println("Active Reservations: " + reservations.size());
        printFooter();
    }

    /**
     * Main menu loop with enhanced options.
     */
    public void run() {
        int choice;
        printWelcome();

        do {
            printMenu();
            System.out.print("Choose an option (1-7): ");

            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                choice = 0;
            }

            switch (choice) {
                case 1 -> addReservation();
                case 2 -> viewReservations();
                case 3 -> checkAvailability();
                case 4 -> cancelReservation();
                case 5 -> viewRoomStatus();
                case 6 -> viewStatistics();
                case 7 -> printGoodbye();
                default -> printError("Invalid option. Please choose 1-7.");
            }
        } while (choice != 7);

        // Close scanner to prevent resource leak
        scanner.close();
    }

    // ==================== UI Helper Methods ====================

    private void printWelcome() {
        System.out.println("\n+==========================================================+");
        System.out.println("|     HOTEL RESERVATION SYSTEM v2.0                        |");
        System.out.println("|     Welcome to CodeAlpha Hotel Management                |");
        System.out.println("+==========================================================+");
    }

    private void printMenu() {
        System.out.println("\n+----------------------------------------------------------+");
        System.out.println("|                    MAIN MENU                            |");
        System.out.println("+----------------------------------------------------------+");
        System.out.println("|  1. Add Reservation                                     |");
        System.out.println("|  2. View All Reservations                               |");
        System.out.println("|  3. Check Room Availability                             |");
        System.out.println("|  4. Cancel Booking                                      |");
        System.out.println("|  5. View All Rooms Status                               |");
        System.out.println("|  6. View Statistics                                     |");
        System.out.println("|  7. Exit                                                |");
        System.out.println("+----------------------------------------------------------+");
    }

    private void printHeader(String title) {
        System.out.println("\n+----------------------------------------------------------+");
        System.out.printf("| %-54s |%n", title);
        System.out.println("+----------------------------------------------------------+");
    }

    private void printFooter() {
        System.out.println("+----------------------------------------------------------+\n");
    }

    private void printSeparator(int length) {
        System.out.println("-".repeat(length));
    }

    private void printSuccess(String msg) {
        System.out.println("✅  " + msg);
    }

    private void printError(String msg) {
        System.out.println("❌  " + msg);
    }

    private void printInfo(String msg) {
        System.out.println("ℹ️   " + msg);
    }

    private void printGoodbye() {
        System.out.println("\n+==========================================================+");
        System.out.println("|  Thank you for using Hotel Reservation System!           |");
        System.out.println("|  Have a great day!                                       |");
        System.out.println("+==========================================================+\n");
    }

    private void printReservationSummary(String customer, int room, String type,
                                          String checkIn, String checkOut) {
        System.out.println("\n📋 Reservation Details:");
        System.out.println("   Customer: " + customer);
        System.out.println("   Room:     " + room + " (" + type + ")");
        System.out.println("   Stay:     " + checkIn + " to " + checkOut);
        System.out.println("   Nights:   " + calculateNights(checkIn, checkOut));
    }

    private long calculateNights(String checkIn, String checkOut) {
        try {
            return LocalDate.parse(checkIn, DATE_FORMATTER)
                .until(LocalDate.parse(checkOut, DATE_FORMATTER))
                .getDays();
        } catch (Exception e) {
            return 0;
        }
    }

    private String truncate(String str, int maxLen) {
        if (str == null) return "";
        return str.length() > maxLen ? str.substring(0, maxLen - 3) + "..." : str;
    }

    public static void main(String[] args) {
        HotelReservation system = new HotelReservation();
        system.run();
    }
}
