package com.github.codealpha;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Represents a confirmed hotel booking. Holds customer, room, dates, pricing
 * and payment status. Provides CSV serialization for file-based persistence.
 */
public class Reservation {
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private String bookingId;
    private String customerName;
    private int roomNumber;
    private String roomType;
    private String checkInDate;
    private String checkOutDate;
    private long nights;
    private double subtotal;
    private double tax;
    private double totalAmount;
    private String paymentStatus; // PENDING, PAID, CANCELLED
    private String paymentMethod; // Cash, Card, UPI

    public Reservation(String bookingId, String customerName, int roomNumber, String roomType,
                       String checkInDate, String checkOutDate) {
        this.bookingId = bookingId;
        this.customerName = customerName;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.nights = calculateNights(checkInDate, checkOutDate);
        this.subtotal = 0.0;
        this.tax = 0.0;
        this.totalAmount = 0.0;
        this.paymentStatus = "PENDING";
        this.paymentMethod = "";
    }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public int getRoomNumber() { return roomNumber; }
    public void setRoomNumber(int roomNumber) { this.roomNumber = roomNumber; }

    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }

    public String getCheckInDate() { return checkInDate; }
    public void setCheckInDate(String checkInDate) { this.checkInDate = checkInDate; }

    public String getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(String checkOutDate) { this.checkOutDate = checkOutDate; }

    public long getNights() { return nights; }
    public void setNights(long nights) { this.nights = nights; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }

    public double getTax() { return tax; }
    public void setTax(double tax) { this.tax = tax; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    /**
     * Number of nights between check-in and check-out.
     */
    public static long calculateNights(String checkIn, String checkOut) {
        try {
            LocalDate ci = LocalDate.parse(checkIn, DATE_FORMATTER);
            LocalDate co = LocalDate.parse(checkOut, DATE_FORMATTER);
            return ChronoUnit.DAYS.between(ci, co);
        } catch (Exception e) {
            return 0;
        }
    }

    public String toCSVLine() {
        return String.join(",",
                bookingId,
                customerName,
                String.valueOf(roomNumber),
                roomType,
                checkInDate,
                checkOutDate,
                String.valueOf(nights),
                String.valueOf(subtotal),
                String.valueOf(tax),
                String.valueOf(totalAmount),
                paymentStatus,
                paymentMethod);
    }

    public static Reservation fromCSVLine(String line) {
        if (line == null || line.trim().isEmpty()) return null;
        String[] parts = line.split(",", -1);
        if (parts.length < 12) return null;
        try {
            Reservation r = new Reservation(
                    parts[0], parts[1],
                    Integer.parseInt(parts[2]), parts[3],
                    parts[4], parts[5]);
            r.setNights(Long.parseLong(parts[6]));
            r.setSubtotal(Double.parseDouble(parts[7]));
            r.setTax(Double.parseDouble(parts[8]));
            r.setTotalAmount(Double.parseDouble(parts[9]));
            r.setPaymentStatus(parts[10]);
            r.setPaymentMethod(parts[11]);
            return r;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public String toString() {
        return "Reservation{" +
               "bookingId='" + bookingId + '\'' +
               ", customerName='" + customerName + '\'' +
               ", roomNumber=" + roomNumber +
               ", roomType='" + roomType + '\'' +
               ", checkInDate='" + checkInDate + '\'' +
               ", checkOutDate='" + checkOutDate + '\'' +
               ", nights=" + nights +
               ", totalAmount=" + totalAmount +
               ", paymentStatus='" + paymentStatus + '\'' +
               ", paymentMethod='" + paymentMethod + '\'' +
               '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Reservation that = (Reservation) o;
        return roomNumber == that.roomNumber &&
               Double.compare(that.totalAmount, totalAmount) == 0 &&
               Objects.equals(bookingId, that.bookingId) &&
               Objects.equals(customerName, that.customerName) &&
               Objects.equals(roomType, that.roomType) &&
               Objects.equals(checkInDate, that.checkInDate) &&
               Objects.equals(checkOutDate, that.checkOutDate) &&
               Objects.equals(paymentStatus, that.paymentStatus) &&
               Objects.equals(paymentMethod, that.paymentMethod);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bookingId, customerName, roomNumber, roomType,
                checkInDate, checkOutDate, nights, subtotal, tax, totalAmount,
                paymentStatus, paymentMethod);
    }
}
