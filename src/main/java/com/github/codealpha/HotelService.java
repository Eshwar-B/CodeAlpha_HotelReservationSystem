package com.github.codealpha;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Pure business-logic layer for the Hotel Reservation System.
 * Contains no console I/O so it can be reused by both the console app and the
 * HTTP/web layer. Thread-safe enough for single-user demo use.
 */
public class HotelService {

    // Room rates per night (USD)
    private static final double RATE_DELUXE = 100.0;
    private static final double RATE_STANDARD = 75.0;
    private static final double RATE_SUITE = 150.0;
    private static final double TAX_RATE = 0.18; // 18%

    private final List<Room> rooms;
    private final List<Reservation> reservations;
    private final HotelRepository repository;

    public HotelService() {
        this(new HotelRepository());
    }

    public HotelService(HotelRepository repository) {
        this.rooms = new ArrayList<>();
        this.reservations = new ArrayList<>();
        this.repository = repository;
        initializeRooms();
        loadReservations();
    }

    /* ---------------------------------------------------------------- setup */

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

    private void loadReservations() {
        List<Reservation> loaded = repository.loadReservations();
        for (Reservation r : loaded) {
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

    /* ---------------------------------------------------------------- queries */

    public List<Room> getRooms() {
        return new ArrayList<>(rooms);
    }

    public List<Room> getAvailableRooms(String checkIn, String checkOut) {
        List<Room> available = new ArrayList<>();
        for (Room room : rooms) {
            if (isRoomAvailable(room.getRoomNumber(), checkIn, checkOut)) {
                available.add(room);
            }
        }
        return available;
    }

    public List<Room> getRoomsByCategory(String category) {
        List<Room> result = new ArrayList<>();
        for (Room room : rooms) {
            if (room.getRoomType().equalsIgnoreCase(category)) {
                result.add(room);
            }
        }
        return result;
    }

    public List<Reservation> getReservations() {
        return new ArrayList<>(reservations);
    }

    public List<Reservation> getPaidReservations() {
        return reservations.stream()
                .filter(r -> "PAID".equalsIgnoreCase(r.getPaymentStatus()))
                .collect(Collectors.toList());
    }

    public Room findRoom(int roomNumber) {
        for (Room room : rooms) {
            if (room.getRoomNumber() == roomNumber) {
                return room;
            }
        }
        return null;
    }

    public Reservation findReservation(String bookingId) {
        for (Reservation r : reservations) {
            if (r.getBookingId().equals(bookingId)) {
                return r;
            }
        }
        return null;
    }

    /* ---------------------------------------------------------------- validation */

    public ValidationResult validateCustomerName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return ValidationResult.error("Customer name cannot be empty.");
        }
        return ValidationResult.ok(name.trim());
    }

    public ValidationResult validateRoomNumber(String input) {
        if (input == null || input.trim().isEmpty()) {
            return ValidationResult.error("Room number is required.");
        }
        try {
            int roomNumber = Integer.parseInt(input.trim());
            if (roomNumber <= 0) {
                return ValidationResult.error("Room number must be a positive integer.");
            }
            if (findRoom(roomNumber) == null) {
                return ValidationResult.error("Room " + roomNumber + " does not exist.");
            }
            return ValidationResult.ok(String.valueOf(roomNumber));
        } catch (NumberFormatException e) {
            return ValidationResult.error("Room number must be a valid integer.");
        }
    }

    public ValidationResult validateDates(String checkInStr, String checkOutStr) {
        if (checkInStr == null || checkInStr.trim().isEmpty()
                || checkOutStr == null || checkOutStr.trim().isEmpty()) {
            return ValidationResult.error("Check-in and check-out dates are required.");
        }
        LocalDate checkIn, checkOut;
        try {
            checkIn = LocalDate.parse(checkInStr.trim(), Reservation.DATE_FORMATTER);
            checkOut = LocalDate.parse(checkOutStr.trim(), Reservation.DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return ValidationResult.error(
                    "Invalid date format. Please use YYYY-MM-DD (e.g., 2024-12-25).");
        }

        LocalDate today = LocalDate.now();
        if (checkIn.isBefore(today)) {
            return ValidationResult.error("Check-in date cannot be in the past. Today is " + today);
        }
        if (checkOut.isBefore(today)) {
            return ValidationResult.error("Check-out date cannot be in the past. Today is " + today);
        }
        if (checkIn.isAfter(checkOut)) {
            return ValidationResult.error("Check-in date must be before check-out date.");
        }
        if (checkIn.equals(checkOut)) {
            return ValidationResult.error("Check-in and check-out dates cannot be the same "
                    + "(minimum 1 night stay).");
        }
        return ValidationResult.ok(checkInStr.trim() + "|" + checkOutStr.trim());
    }

    /* ---------------------------------------------------------------- availability & pricing */

    public boolean isRoomAvailable(int roomNumber, String checkInStr, String checkOutStr) {
        Room room = findRoom(roomNumber);
        if (room == null) {
            return false;
        }
        LocalDate checkIn, checkOut;
        try {
            checkIn = LocalDate.parse(checkInStr, Reservation.DATE_FORMATTER);
            checkOut = LocalDate.parse(checkOutStr, Reservation.DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return false;
        }

        // If room is not currently reserved at all, it is available.
        if (!room.isReserved()) {
            return true;
        }

        // Check overlap against existing PAID reservations for this room.
        for (Reservation reservation : reservations) {
            if (reservation.getRoomNumber() == roomNumber
                    && "PAID".equalsIgnoreCase(reservation.getPaymentStatus())) {
                LocalDate existingCheckIn = LocalDate.parse(reservation.getCheckInDate(),
                        Reservation.DATE_FORMATTER);
                LocalDate existingCheckOut = LocalDate.parse(reservation.getCheckOutDate(),
                        Reservation.DATE_FORMATTER);
                // Overlap rule: existing [in, out) overlaps requested [checkIn, checkOut)
                if (existingCheckIn.isBefore(checkOut) && existingCheckOut.isAfter(checkIn)) {
                    return false;
                }
            }
        }
        return true;
    }

    public List<Reservation> getConflicts(int roomNumber, String checkInStr, String checkOutStr) {
        List<Reservation> conflicts = new ArrayList<>();
        LocalDate checkIn = LocalDate.parse(checkInStr, Reservation.DATE_FORMATTER);
        LocalDate checkOut = LocalDate.parse(checkOutStr, Reservation.DATE_FORMATTER);
        for (Reservation r : reservations) {
            if (r.getRoomNumber() == roomNumber && "PAID".equalsIgnoreCase(r.getPaymentStatus())) {
                LocalDate eIn = LocalDate.parse(r.getCheckInDate(), Reservation.DATE_FORMATTER);
                LocalDate eOut = LocalDate.parse(r.getCheckOutDate(), Reservation.DATE_FORMATTER);
                if (eIn.isBefore(checkOut) && eOut.isAfter(checkIn)) {
                    conflicts.add(r);
                }
            }
        }
        return conflicts;
    }

    public Pricing calculatePrice(String roomType, long nights) {
        double rate;
        switch (roomType) {
            case "Deluxe"  -> rate = RATE_DELUXE;
            case "Standard" -> rate = RATE_STANDARD;
            case "Suite"    -> rate = RATE_SUITE;
            default         -> rate = RATE_DELUXE;
        }
        BigDecimal subtotal = BigDecimal.valueOf(rate * nights)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(TAX_RATE))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);
        return new Pricing(rate, nights, subtotal.doubleValue(), tax.doubleValue(), total.doubleValue());
    }

    public static class Pricing {
        public final double ratePerNight;
        public final long nights;
        public final double subtotal;
        public final double tax;
        public final double total;
        public Pricing(double ratePerNight, long nights, double subtotal, double tax, double total) {
            this.ratePerNight = ratePerNight;
            this.nights = nights;
            this.subtotal = subtotal;
            this.tax = tax;
            this.total = total;
        }
    }

    /* ---------------------------------------------------------------- mutations */

    /**
     * Attempt to create a paid reservation. Returns a Result describing success
     * or the reason for failure. Never throws for invalid input.
     */
    public Result<Reservation> createReservation(String customerName, int roomNumber,
                                                 String checkInStr, String checkOutStr,
                                                 String paymentMethod) {
        ValidationResult nameCheck = validateCustomerName(customerName);
        if (!nameCheck.ok) {
            return Result.error(nameCheck.message);
        }
        customerName = nameCheck.value;

        Room room = findRoom(roomNumber);
        if (room == null) {
            return Result.error("Room " + roomNumber + " does not exist.");
        }

        ValidationResult dateCheck = validateDates(checkInStr, checkOutStr);
        if (!dateCheck.ok) {
            return Result.error(dateCheck.message);
        }
        String[] dates = dateCheck.value.split("\\|");
        String ci = dates[0];
        String co = dates[1];

        if (!isRoomAvailable(roomNumber, ci, co)) {
            return Result.error("Room " + roomNumber + " is not available for the selected dates.");
        }

        Pricing pricing = calculatePrice(room.getRoomType(),
                Reservation.calculateNights(ci, co));

        String bookingId = "HB" + (1000 + reservations.size() + 1);
        Reservation reservation = new Reservation(bookingId, customerName, roomNumber,
                room.getRoomType(), ci, co);
        reservation.setNights(pricing.nights);
        reservation.setSubtotal(pricing.subtotal);
        reservation.setTax(pricing.tax);
        reservation.setTotalAmount(pricing.total);
        reservation.setPaymentStatus("PAID");
        reservation.setPaymentMethod(paymentMethod == null || paymentMethod.isEmpty()
                ? "Cash" : paymentMethod);

        room.setReserved(true);
        room.setCustomerName(customerName);
        room.setCheckInDate(ci);
        room.setCheckOutDate(co);

        reservations.add(reservation);
        repository.saveReservations(reservations);

        return Result.success(reservation);
    }

    /**
     * Cancel a reservation by customer name (matches original console behaviour).
     * Releases the room back to available.
     */
    public Result<Boolean> cancelReservation(String customerName) {
        ValidationResult nameCheck = validateCustomerName(customerName);
        if (!nameCheck.ok) {
            return Result.error(nameCheck.message);
        }

        for (int i = 0; i < reservations.size(); i++) {
            Reservation reservation = reservations.get(i);
            if (reservation.getCustomerName().equalsIgnoreCase(customerName)
                    && "PAID".equalsIgnoreCase(reservation.getPaymentStatus())) {
                Room room = findRoom(reservation.getRoomNumber());
                if (room != null) {
                    room.release();
                }
                reservation.setPaymentStatus("CANCELLED");
                reservations.remove(i);
                repository.saveReservations(reservations);
                return Result.success(true);
            }
        }
        return Result.error("No active reservation found for customer: " + customerName);
    }

    /* ---------------------------------------------------------------- stats */

    public Stats getStats() {
        int totalRooms = rooms.size();
        long deluxe = rooms.stream().filter(r -> "Deluxe".equals(r.getRoomType())).count();
        long standard = rooms.stream().filter(r -> "Standard".equals(r.getRoomType())).count();
        long suite = rooms.stream().filter(r -> "Suite".equals(r.getRoomType())).count();
        int occupied = (int) rooms.stream().filter(Room::isReserved).count();
        int available = totalRooms - occupied;
        double occupancy = totalRooms > 0 ? (occupied * 100.0 / totalRooms) : 0;

        double totalRevenue = 0;
        for (Reservation r : reservations) {
            if ("PAID".equalsIgnoreCase(r.getPaymentStatus())) {
                totalRevenue += r.getTotalAmount();
            }
        }
        return new Stats(totalRooms, deluxe, standard, suite, occupied, available,
                occupancy, reservations.size(), totalRevenue);
    }

    public static class Stats {
        public final int totalRooms;
        public final long deluxe;
        public final long standard;
        public final long suite;
        public final int occupied;
        public final int available;
        public final double occupancyRate;
        public final int activeReservations;
        public final double totalRevenue;
        public Stats(int totalRooms, long deluxe, long standard, long suite,
                     int occupied, int available, double occupancyRate,
                     int activeReservations, double totalRevenue) {
            this.totalRooms = totalRooms;
            this.deluxe = deluxe;
            this.standard = standard;
            this.suite = suite;
            this.occupied = occupied;
            this.available = available;
            this.occupancyRate = occupancyRate;
            this.activeReservations = activeReservations;
            this.totalRevenue = totalRevenue;
        }
    }

    /* ---------------------------------------------------------------- result types */

    public static class ValidationResult {
        public final boolean ok;
        public final String message;
        public final String value;
        private ValidationResult(boolean ok, String message, String value) {
            this.ok = ok;
            this.message = message;
            this.value = value;
        }
        public static ValidationResult ok(String value) {
            return new ValidationResult(true, null, value);
        }
        public static ValidationResult error(String message) {
            return new ValidationResult(false, message, null);
        }
    }

    public static class Result<T> {
        public final boolean ok;
        public final T value;
        public final String error;
        private Result(boolean ok, T value, String error) {
            this.ok = ok;
            this.value = value;
            this.error = error;
        }
        public static <T> Result<T> success(T value) {
            return new Result<>(true, value, null);
        }
        public static <T> Result<T> error(String error) {
            return new Result<>(false, null, error);
        }
    }
}
