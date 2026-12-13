package com.github.codealpha;

import java.util.Objects;

public class Reservation {
    private String bookingId;
    private String customerName;
    private int roomNumber;
    private String roomType;
    private String checkInDate;
    private String checkOutDate;
    private String paymentStatus;
    private double totalAmount;
    private String paymentMethod;

    public Reservation(String bookingId, String customerName, int roomNumber, String roomType,
                       String checkInDate, String checkOutDate) {
        this.bookingId = bookingId;
        this.customerName = customerName;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.paymentStatus = "PENDING";
        this.totalAmount = 0.0;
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

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String toCSVLine() {
        return String.join(",",
                bookingId,
                customerName,
                String.valueOf(roomNumber),
                roomType,
                checkInDate,
                checkOutDate,
                paymentStatus,
                String.valueOf(totalAmount),
                paymentMethod);
    }

    public static Reservation fromCSVLine(String line) {
        if (line == null || line.trim().isEmpty()) return null;
        String[] parts = line.split(",", -1);
        if (parts.length < 9) return null;
        try {
            Reservation r = new Reservation(
                    parts[0], parts[1],
                    Integer.parseInt(parts[2]), parts[3],
                    parts[4], parts[5]);
            r.setPaymentStatus(parts[6]);
            r.setTotalAmount(Double.parseDouble(parts[7]));
            r.setPaymentMethod(parts[8]);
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
               ", paymentStatus='" + paymentStatus + '\'' +
               ", totalAmount=" + totalAmount +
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
                checkInDate, checkOutDate, paymentStatus, totalAmount, paymentMethod);
    }
}
