package com.github.codealpha;

import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Hotel Reservation System - A console-based hotel management application.
 * Supports booking, viewing, checking availability, canceling reservations,
 * payment simulation, bill generation, and file-based data persistence.
 */
public class HotelReservation {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String DATA_DIR = "data";
    private static final String RESERVATIONS_FILE = DATA_DIR + "/reservations.csv";

    // Room rates per night
    private static final double RATE_DELUXE = 100.0;
    private static final double RATE_STANDARD = 75.0;
    private static final double RATE_SUITE = 150.0;
    private static final double TAX_RATE = 0.18; // 18% tax

    private final List<Room> rooms;
    private final List<Reservation> reservations;
    private final Scanner scanner;

    public HotelReservation() {
        this.rooms = new ArrayList<>();
        this.reservations = new ArrayList<>();
        this.scanner = new Scanner(System.in);
        initializeRooms();
        loadReservations();
    }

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
     * Load reservations from CSV file on startup and sync room occupancy.
     */
    private void loadReservations() {
        File dir = new File(DATA_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File file = new File(RESERVATIONS_FILE);
        if (!file.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                Reservation r = Reservation.fromCSVLine(line);
                if (r != null) {
                    reservations.add(r);
                    if ("PAID".equalsIgnoreCase(r.getPaymentStatus())) {
                        Room room = findRoom(r.getRoomNumber());
                        if (room != null) {
                            room.setReserved(true);
                            room.setCustomerName(r.getCustomerName());
                            room.setCheckInDate(r.getCheckInDate());
                            room.setCheckOutDate(r.getCheckOutDate());
                        }
                    }
                }
            }
        } catch (IOException e) {
            printError("Could not load reservations: " + e.getMessage());
        }
    }

    /**
     * Save all reservations to CSV file after every add/cancel operation.
     */
    private void saveReservations() {
        File dir = new File(DATA_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        try (PrintWriter pw = new PrintWriter(new FileWriter(RESERVATIONS_FILE))) {
            for (Reservation r : reservations) {
                pw.println(r.toCSVLine());
            }
        } catch (IOException e) {
            printError("Could not save reservations: " + e.getMessage());
        }
    }

    private Room findRoom(int roomNumber) {
        for (Room room : rooms) {
            if (room.getRoomNumber() == roomNumber) {
                return room;
            }
        }
        return null;
    }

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
            return false;
        }

        if (!room.isReserved()) {
            return true;
        }

        for (Reservation reservation : reservations) {
            if (reservation.getRoomNumber() == roomNumber
                    && "PAID".equalsIgnoreCase(reservation.getPaymentStatus())) {
                LocalDate existingCheckIn = LocalDate.parse(reservation.getCheckInDate(), DATE_FORMATTER);
                LocalDate existingCheckOut = LocalDate.parse(reservation.getCheckOutDate(), DATE_FORMATTER);
                if (existingCheckIn.isBefore(checkOut) && existingCheckOut.isAfter(checkIn)) {
                    return false;
                }
            }
        }
        return true;
    }

    private LocalDate parseDate(String dateStr, String fieldName) {
        try {
            return LocalDate.parse(dateStr, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                String.format("Invalid %s format. Please use YYYY-MM-DD (e.g., 2024-12-25)", fieldName));
        }
    }

    private String validateCustomerName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        return name.trim();
    }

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

    private double calculateBill(String roomType, int nights) {
        double rate = switch (roomType) {
            case "Deluxe" -> RATE_DELUXE;
            case "Standard" -> RATE_STANDARD;
            case "Suite" -> RATE_SUITE;
            default -> RATE_DELUXE;
        };
        return rate * nights;
    }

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

            LocalDate checkIn = parseDate(checkInStr, "check-in date");
            LocalDate checkOut = parseDate(checkOutStr, "check-out date");
            validateDates(checkIn, checkOut);

            if (isRoomAvailable(roomNumber, checkInStr, checkOutStr)) {
                long nights = calculateNights(checkInStr, checkOutStr);
                double subtotal = calculateBill(room.getRoomType(), (int) nights);
                double tax = subtotal * TAX_RATE;
                double total = subtotal + tax;

                printBill(customerName, roomNumber, room.getRoomType(), checkInStr, checkOutStr,
                        (int) nights, subtotal, tax, total);

                System.out.println("\nPayment Methods:");
                System.out.println("1. Cash");
                System.out.println("2. Card");
                System.out.println("3. UPI");
                System.out.print("Select payment method (1-3): ");
                String paymentChoice = scanner.nextLine().trim();
                String paymentMethod = switch (paymentChoice) {
                    case "1" -> "Cash";
                    case "2" -> "Card";
                    case "3" -> "UPI";
                    default -> "Cash";
                };

                System.out.print("\nConfirm payment? (Y/N): ");
                String confirm = scanner.nextLine().trim();

                if (confirm.equalsIgnoreCase("Y")) {
                    String bookingId = "HB" + (1000 + reservations.size() + 1);
                    Reservation reservation = new Reservation(bookingId, customerName, roomNumber,
                            room.getRoomType(), checkInStr, checkOutStr);
                    reservation.setPaymentStatus("PAID");
                    reservation.setTotalAmount(total);
                    reservation.setPaymentMethod(paymentMethod);

                    room.setReserved(true);
                    room.setCustomerName(customerName);
                    room.setCheckInDate(checkInStr);
                    room.setCheckOutDate(checkOutStr);
                    reservations.add(reservation);

                    saveReservations();

                    printSuccess("Reservation added successfully!");
                    printReceipt(bookingId, customerName, roomNumber, room.getRoomType(),
                            checkInStr, checkOutStr, (int) nights, subtotal, tax, total, paymentMethod);
                } else {
                    printInfo("Payment cancelled. No booking created.");
                }
            } else {
                printError("Room " + roomNumber + " is not available for the selected dates.");
                showConflicts(roomNumber, checkInStr, checkOutStr);
            }
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

    private void showConflicts(int roomNumber, String checkInStr, String checkOutStr) {
        System.out.println("\n  Conflicting reservations:");
        for (Reservation r : reservations) {
            if (r.getRoomNumber() == roomNumber && "PAID".equalsIgnoreCase(r.getPaymentStatus())) {
                System.out.println("    - " + r.getCustomerName() + " (" + r.getCheckInDate()
                        + " to " + r.getCheckOutDate() + ")");
            }
        }
    }

    public void viewReservations() {
        printHeader("CURRENT HOTEL RESERVATIONS");

        List<Reservation> paid = new ArrayList<>();
        for (Reservation r : reservations) {
            if ("PAID".equalsIgnoreCase(r.getPaymentStatus())) {
                paid.add(r);
            }
        }

        if (paid.isEmpty()) {
            printInfo("No current reservations.");
        } else {
            System.out.printf("%-10s %-20s %-8s %-10s %-12s %-12s %-10s %-10s%n",
                    "BOOKING ID", "CUSTOMER", "ROOM", "TYPE", "CHECK-IN", "CHECK-OUT", "NIGHTS", "TOTAL");
            printSeparator(92);
            for (Reservation r : paid) {
                long nights = calculateNights(r.getCheckInDate(), r.getCheckOutDate());
                System.out.printf("%-10s %-20s %-8d %-10s %-12s %-12s %-10d $%-9.2f%n",
                        r.getBookingId(),
                        truncate(r.getCustomerName(), 20),
                        r.getRoomNumber(),
                        truncate(r.getRoomType(), 10),
                        r.getCheckInDate(),
                        r.getCheckOutDate(),
                        nights,
                        r.getTotalAmount());
            }
            printSeparator(92);
            System.out.println("Total reservations: " + paid.size());
        }
        printFooter();
    }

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
                long nights = calculateNights(checkInStr, checkOutStr);
                double estimate = calculateBill(room.getRoomType(), (int) nights);
                printSuccess("Room " + roomNumber + " (" + room.getRoomType() + ") is AVAILABLE for "
                        + checkInStr + " to " + checkOutStr);
                System.out.printf("  Estimated total: $%.2f (%.0f nights x rate + 18%% tax)%n", estimate, nights);
            } else {
                printError("Room " + roomNumber + " (" + room.getRoomType() + ") is NOT available for "
                        + checkInStr + " to " + checkOutStr);
                showConflicts(roomNumber, checkInStr, checkOutStr);
            }
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

    public void cancelReservation() {
        printHeader("CANCEL RESERVATION");

        try {
            System.out.print("Enter customer name to cancel: ");
            String customerName = validateCustomerName(scanner.nextLine());

            boolean removed = false;
            for (int i = 0; i < reservations.size(); i++) {
                Reservation reservation = reservations.get(i);
                if (reservation.getCustomerName().equalsIgnoreCase(customerName)
                        && "PAID".equalsIgnoreCase(reservation.getPaymentStatus())) {
                    Room room = findRoom(reservation.getRoomNumber());
                    if (room != null) {
                        room.setReserved(false);
                        room.setCustomerName("");
                        room.setCheckInDate("");
                        room.setCheckOutDate("");
                    }
                    reservation.setPaymentStatus("CANCELLED");
                    reservations.remove(i);
                    saveReservations();
                    printSuccess("Reservation cancelled for: " + customerName);
                    removed = true;
                    break;
                }
            }
            if (!removed) {
                printError("No active reservation found for customer: " + customerName);
            }
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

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

    public void viewStatistics() {
        printHeader("HOTEL STATISTICS");

        int totalRooms = rooms.size();
        long deluxeCount = rooms.stream().filter(r -> "Deluxe".equals(r.getRoomType())).count();
        long standardCount = rooms.stream().filter(r -> "Standard".equals(r.getRoomType())).count();
        long suiteCount = rooms.stream().filter(r -> "Suite".equals(r.getRoomType())).count();

        int occupied = (int) rooms.stream().filter(Room::isReserved).count();
        int available = totalRooms - occupied;
        double occupancyRate = totalRooms > 0 ? (occupied * 100.0 / totalRooms) : 0;

        double totalRevenue = 0;
        for (Reservation r : reservations) {
            if ("PAID".equalsIgnoreCase(r.getPaymentStatus())) {
                totalRevenue += r.getTotalAmount();
            }
        }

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
        System.out.printf("Total Revenue:      $%.2f%n", totalRevenue);
        printFooter();
    }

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

        scanner.close();
    }

    private void printWelcome() {
        System.out.println("\n+==========================================================+");
        System.out.println("|     HOTEL RESERVATION SYSTEM v2.1                        |");
        System.out.println("|     Welcome to CodeAlpha Hotel Management                |");
        System.out.println("|     With Payment Simulation & Data Persistence           |");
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

    private void printBill(String customer, int room, String type,
                           String checkIn, String checkOut,
                           int nights, double subtotal, double tax, double total) {
        System.out.println("\n+----------------------------------------------------------+");
        System.out.println("|                    BILL ESTIMATE                         |");
        System.out.println("+----------------------------------------------------------+");
        System.out.printf("|  Customer: %-46s |%n", customer);
        System.out.printf("|  Room:     %-46s |%n", room + " (" + type + ")");
        System.out.printf("|  Stay:     %-46s |%n", checkIn + " to " + checkOut);
        System.out.printf("|  Nights:   %-46d |%n", nights);
        System.out.printf("|  Rate/night: %-41s |%n", type);
        System.out.printf("|  Subtotal:   $%-43.2f |%n", subtotal);
        System.out.printf("|  Tax (18%%):   $%-43.2f |%n", tax);
        System.out.printf("|  TOTAL:      $%-43.2f |%n", total);
        System.out.println("+----------------------------------------------------------+");
    }

    private void printReceipt(String bookingId, String customer, int room, String type,
                              String checkIn, String checkOut,
                              int nights, double subtotal, double tax, double total,
                              String paymentMethod) {
        System.out.println("\n+==========================================================+");
        System.out.println("|                    PAYMENT RECEIPT                       |");
        System.out.println("+==========================================================+");
        System.out.printf("|  Booking ID:    %-42s |%n", bookingId);
        System.out.printf("|  Customer:      %-42s |%n", customer);
        System.out.printf("|  Room:          %-42s |%n", room + " (" + type + ")");
        System.out.printf("|  Stay:          %-42s |%n", checkIn + " to " + checkOut);
        System.out.printf("|  Nights:        %-42d |%n", nights);
        System.out.printf("|  Subtotal:      $%-41.2f |%n", subtotal);
        System.out.printf("|  Tax (18%%):      $%-41.2f |%n", tax);
        System.out.printf("|  Total Paid:    $%-41.2f |%n", total);
        System.out.printf("|  Payment Method: %-39s |%n", paymentMethod);
        System.out.printf("|  Status:        %-42s |%n", "PAID");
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
