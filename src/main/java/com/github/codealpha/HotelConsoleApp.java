package com.github.codealpha;

import java.util.List;
import java.util.Scanner;

/**
 * Console-based user interface for the Hotel Reservation System.
 * Delegates all business logic to {@link HotelService}; contains no
 * persistence or calculation logic itself.
 */
public class HotelConsoleApp {

    private final HotelService service;
    private final Scanner scanner;

    public HotelConsoleApp() {
        this.service = new HotelService();
        this.scanner = new Scanner(System.in);
    }

    public void run() {
        printWelcome();
        int choice;
        do {
            printMenu();
            System.out.print("Choose an option (1-7): ");
            try {
                choice = Integer.parseInt(scanner.nextLine().trim());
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

    /* ---------------------------------------------------------------- actions */

    private void addReservation() {
        printHeader("ADD NEW RESERVATION");
        try {
            System.out.print("Enter customer name: ");
            String customerName = scanner.nextLine().trim();

            System.out.print("Enter room number: ");
            String roomInput = scanner.nextLine().trim();
            HotelService.ValidationResult roomCheck = service.validateRoomNumber(roomInput);
            if (!roomCheck.ok) {
                printError(roomCheck.message);
                return;
            }
            int roomNumber = Integer.parseInt(roomCheck.value);
            Room room = service.findRoom(roomNumber);
            System.out.println("Room type: " + room.getRoomType() + " (auto-detected)");

            System.out.print("Enter check-in date (YYYY-MM-DD): ");
            String checkIn = scanner.nextLine().trim();
            System.out.print("Enter check-out date (YYYY-MM-DD): ");
            String checkOut = scanner.nextLine().trim();

            HotelService.Result<HotelService.Pricing> priceCheck;
            // validate dates first via service
            HotelService.ValidationResult dateCheck = service.validateDates(checkIn, checkOut);
            if (!dateCheck.ok) {
                printError(dateCheck.message);
                return;
            }
            String[] dates = dateCheck.value.split("\\|");

            if (!service.isRoomAvailable(roomNumber, dates[0], dates[1])) {
                printError("Room " + roomNumber + " is not available for the selected dates.");
                List<Reservation> conflicts = service.getConflicts(roomNumber, dates[0], dates[1]);
                if (!conflicts.isEmpty()) {
                    System.out.println("  Conflicting reservations:");
                    for (Reservation r : conflicts) {
                        System.out.println("    - " + r.getCustomerName() + " (" + r.getCheckInDate()
                                + " to " + r.getCheckOutDate() + ")");
                    }
                }
                return;
            }

            HotelService.Pricing pricing = service.calculatePrice(room.getRoomType(),
                    Reservation.calculateNights(dates[0], dates[1]));
            printBill(customerName, roomNumber, room.getRoomType(), dates[0], dates[1],
                    pricing.nights, pricing.subtotal, pricing.tax, pricing.total);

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
                HotelService.Result<Reservation> result = service.createReservation(
                        customerName, roomNumber, dates[0], dates[1], paymentMethod);
                if (result.ok) {
                    printSuccess("Reservation added successfully!");
                    printReceipt(result.value.getBookingId(), customerName, roomNumber,
                            room.getRoomType(), dates[0], dates[1], pricing.nights,
                            pricing.subtotal, pricing.tax, pricing.total, paymentMethod);
                } else {
                    printError(result.error);
                }
            } else {
                printInfo("Payment cancelled. No booking created.");
            }
        } catch (Exception e) {
            printError("Unexpected error: " + e.getMessage());
        }
    }

    private void viewReservations() {
        printHeader("CURRENT HOTEL RESERVATIONS");
        List<Reservation> paid = service.getPaidReservations();
        if (paid.isEmpty()) {
            printInfo("No current reservations.");
        } else {
            System.out.printf("%-10s %-20s %-8s %-10s %-12s %-12s %-10s %-10s%n",
                    "BOOKING ID", "CUSTOMER", "ROOM", "TYPE", "CHECK-IN", "CHECK-OUT", "NIGHTS", "TOTAL");
            printSeparator(92);
            for (Reservation r : paid) {
                System.out.printf("%-10s %-20s %-8d %-10s %-12s %-12s %-10d $%-9.2f%n",
                        r.getBookingId(),
                        truncate(r.getCustomerName(), 20),
                        r.getRoomNumber(),
                        truncate(r.getRoomType(), 10),
                        r.getCheckInDate(),
                        r.getCheckOutDate(),
                        r.getNights(),
                        r.getTotalAmount());
            }
            printSeparator(92);
            System.out.println("Total reservations: " + paid.size());
        }
        printFooter();
    }

    private void checkAvailability() {
        printHeader("CHECK ROOM AVAILABILITY");
        try {
            System.out.print("Enter room number to check: ");
            String roomInput = scanner.nextLine().trim();
            HotelService.ValidationResult roomCheck = service.validateRoomNumber(roomInput);
            if (!roomCheck.ok) {
                printError(roomCheck.message);
                return;
            }
            int roomNumber = Integer.parseInt(roomCheck.value);
            Room room = service.findRoom(roomNumber);
            System.out.println("Room " + roomNumber + " is a " + room.getRoomType() + " room.");

            System.out.print("Enter check-in date (YYYY-MM-DD): ");
            String checkIn = scanner.nextLine().trim();
            System.out.print("Enter check-out date (YYYY-MM-DD): ");
            String checkOut = scanner.nextLine().trim();

            HotelService.ValidationResult dateCheck = service.validateDates(checkIn, checkOut);
            if (!dateCheck.ok) {
                printError(dateCheck.message);
                return;
            }
            String[] dates = dateCheck.value.split("\\|");

            if (service.isRoomAvailable(roomNumber, dates[0], dates[1])) {
                long nights = Reservation.calculateNights(dates[0], dates[1]);
                HotelService.Pricing pricing = service.calculatePrice(room.getRoomType(), nights);
                printSuccess("Room " + roomNumber + " (" + room.getRoomType() + ") is AVAILABLE for "
                        + dates[0] + " to " + dates[1]);
                System.out.printf("  Estimated total: $%.2f (%d nights x rate + 18%% tax)%n",
                        pricing.total, nights);
            } else {
                printError("Room " + roomNumber + " (" + room.getRoomType() + ") is NOT available for "
                        + dates[0] + " to " + dates[1]);
                List<Reservation> conflicts = service.getConflicts(roomNumber, dates[0], dates[1]);
                if (!conflicts.isEmpty()) {
                    System.out.println("  Conflicting reservations:");
                    for (Reservation r : conflicts) {
                        System.out.println("    - " + r.getCustomerName() + " (" + r.getCheckInDate()
                                + " to " + r.getCheckOutDate() + ")");
                    }
                }
            }
        } catch (Exception e) {
            printError("Unexpected error: " + e.getMessage());
        }
    }

    private void cancelReservation() {
        printHeader("CANCEL RESERVATION");
        try {
            System.out.print("Enter customer name to cancel: ");
            String customerName = scanner.nextLine().trim();
            HotelService.Result<Boolean> result = service.cancelReservation(customerName);
            if (result.ok) {
                printSuccess("Reservation cancelled for: " + customerName);
            } else {
                printError(result.error);
            }
        } catch (Exception e) {
            printError("Unexpected error: " + e.getMessage());
        }
    }

    private void viewRoomStatus() {
        printHeader("ALL ROOMS STATUS");
        System.out.printf("%-8s %-10s %-12s %-20s %-12s %-12s%n",
                "ROOM", "TYPE", "STATUS", "CUSTOMER", "CHECK-IN", "CHECK-OUT");
        printSeparator(74);
        int available = 0, occupied = 0;
        for (Room room : service.getRooms()) {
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
        int total = service.getRooms().size();
        System.out.printf("Summary: %d rooms total | %d available | %d occupied (%.1f%% occupancy)%n",
                total, available, occupied,
                total == 0 ? 0 : (occupied * 100.0 / total));
        printFooter();
    }

    private void viewStatistics() {
        printHeader("HOTEL STATISTICS");
        HotelService.Stats s = service.getStats();
        System.out.println("Room Inventory:");
        System.out.println("  Total Rooms:    " + s.totalRooms);
        System.out.println("  Deluxe:         " + s.deluxe);
        System.out.println("  Standard:       " + s.standard);
        System.out.println("  Suite:          " + s.suite);
        System.out.println();
        System.out.println("Current Occupancy:");
        System.out.println("  Occupied:       " + s.occupied);
        System.out.println("  Available:      " + s.available);
        System.out.printf("  Occupancy Rate: %.1f%%%n", s.occupancyRate);
        System.out.println();
        System.out.println("Active Reservations: " + s.activeReservations);
        System.out.printf("Total Revenue:      $%.2f%n", s.totalRevenue);
        printFooter();
    }

    /* ---------------------------------------------------------------- printing */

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
                           long nights, double subtotal, double tax, double total) {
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
                              long nights, double subtotal, double tax, double total,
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

    private String truncate(String str, int maxLen) {
        if (str == null) return "";
        return str.length() > maxLen ? str.substring(0, maxLen - 3) + "..." : str;
    }

    public static void main(String[] args) {
        HotelConsoleApp app = new HotelConsoleApp();
        app.run();
    }
}
