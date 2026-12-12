package com.github.codealpha;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class HotelReservation {
    private List<Room> rooms;
    private List<Reservation> reservations;
    private Scanner scanner;

    public HotelReservation() {
        this.rooms = new ArrayList<>();
        this.reservations = new ArrayList<>();
        this.scanner = new Scanner(System.in);
        // Initialize with some sample rooms
        initializeRooms();
    }

    private void initializeRooms() {
        // Add 10 sample rooms of different types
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

    private Room findRoom(int roomNumber) {
        for (Room room : rooms) {
            if (room.getRoomNumber() == roomNumber) {
                return room;
            }
        }
        return null;
    }

    private boolean isRoomAvailable(int roomNumber, String checkIn, String checkOut) {
        Room room = findRoom(roomNumber);
        if (room == null || !room.isReserved()) {
            return true; // Room exists and is not reserved
        }
        // Check for overlapping reservations
        for (Reservation reservation : reservations) {
            if (reservation.getRoomNumber() == roomNumber) {
                // Simple date overlap check
                if (reservation.getCheckInDate().compareTo(checkOut) >= 0 ||
                    reservation.getCheckOutDate().compareTo(checkIn) <= 0) {
                    return false; // Overlapping reservation found
                }
            }
        }
        return true;
    }

    public void addReservation() {
        System.out.print("Enter customer name: ");
        String customerName = scanner.nextLine();
        System.out.print("Enter room number: ");
        int roomNumber = Integer.parseInt(scanner.nextLine());
        System.out.print("Enter room type (Deluxe/Standard/Suite): ");
        String roomType = scanner.nextLine();
        System.out.print("Enter check-in date (YYYY-MM-DD): ");
        String checkInDate = scanner.nextLine();
        System.out.print("Enter check-out date (YYYY-MM-DD): ");
        String checkOutDate = scanner.nextLine();

        if (isRoomAvailable(roomNumber, checkInDate, checkOutDate)) {
            Room room = findRoom(roomNumber);
            if (room != null) {
                room.setReserved(true);
                room.setCustomerName(customerName);
                room.setCheckInDate(checkInDate);
                room.setCheckOutDate(checkOutDate);
                reservations.add(new Reservation(customerName, roomNumber, roomType, checkInDate, checkOutDate));
                System.out.println("✅ Reservation added successfully!");
            } else {
                System.out.println("❌ Room not found!");
            }
        } else {
            System.out.println("❌ Room not available for the selected dates!");
        }
    }

    public void viewReservations() {
        System.out.println("========================================");
        System.out.println("      CURRENT HOTEL RESERVATIONS");
        System.out.println("========================================");
        if (reservations.isEmpty()) {
            System.out.println("No current reservations.");
        } else {
            for (Reservation reservation : reservations) {
                System.out.println("  Customer: " + reservation.getCustomerName());
                System.out.println("  Room: " + reservation.getRoomNumber() + " (" + reservation.getRoomType() + ")");
                System.out.println("  Check-in: " + reservation.getCheckInDate());
                System.out.println("  Check-out: " + reservation.getCheckOutDate());
                System.out.println("  --------------------------------------");
            }
        }
        System.out.println("========================================");
    }

    public void checkAvailability() {
        System.out.print("Enter room number to check: ");
        int roomNumber = Integer.parseInt(scanner.nextLine());
        Room room = findRoom(roomNumber);
        if (room == null) {
            System.out.println("❌ Room not found!");
            return;
        }
        System.out.print("Enter check-in date (YYYY-MM-DD): ");
        String checkInDate = scanner.nextLine();
        System.out.print("Enter check-out date (YYYY-MM-DD): ");
        String checkOutDate = scanner.nextLine();

        if (isRoomAvailable(roomNumber, checkInDate, checkOutDate)) {
            System.out.println("✅ Room " + roomNumber + " (" + room.getRoomType() + ") is available for " + checkInDate + " - " + checkOutDate);
        } else {
            System.out.println("❌ Room " + roomNumber + " (" + room.getRoomType() + ") is NOT available for " + checkInDate + " - " + checkOutDate);
        }
    }

    public void cancelReservation() {
        System.out.print("Enter customer name to cancel: ");
        String customerName = scanner.nextLine();
        boolean removed = false;
        for (Reservation reservation : reservations) {
            if (reservation.getCustomerName().equalsIgnoreCase(customerName)) {
                Room room = findRoom(reservation.getRoomNumber());
                if (room != null) {
                    room.setReserved(false);
                    room.setCustomerName("");
                    room.setCheckInDate("");
                    room.setCheckOutDate("");
                }
                reservations.remove(reservation);
                System.out.println("✅ Reservation cancelled for: " + customerName);
                removed = true;
                break;
            }
        }
        if (!removed) {
            System.out.println("❌ No reservation found for customer: " + customerName);
        }
    }

    public void run() {
        int choice;
        do {
            System.out.println("
=== Hotel Reservation System ===");
            System.out.println("1. Add Reservation");
            System.out.println("2. View Reservations");
            System.out.println("3. Check Availability");
            System.out.println("4. Cancel Booking");
            System.out.println("5. Exit");
            System.out.print("Choose an option (1-5): ");
            
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                choice = 0;
            }

            switch (choice) {
                case 1:
                    addReservation();
                    break;
                case 2:
                    viewReservations();
                    break;
                case 3:
                    checkAvailability();
                    break;
                case 4:
                    cancelReservation();
                    break;
                case 5:
                    System.out.println("Thank you for using the Hotel Reservation System!");
                    break;
                default:
                    System.out.println("Invalid option. Please choose 1-5.");
            }
        } while (choice != 5);
    }

    public static void main(String[] args) {
        HotelReservation system = new HotelReservation();
        system.run();
    }
}
