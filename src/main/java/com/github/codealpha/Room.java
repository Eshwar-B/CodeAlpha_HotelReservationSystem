package com.github.codealpha;

/**
 * Represents a hotel room with its category, occupancy status and current
 * reservation details. Immutable room number/type; mutable reservation state.
 */
public class Room {
    private int roomNumber;
    private String roomType; // Standard, Deluxe, Suite
    private boolean reserved;
    private String customerName;
    private String checkInDate;
    private String checkOutDate;

    public Room(int roomNumber, String roomType) {
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.reserved = false;
        this.customerName = "";
        this.checkInDate = "";
        this.checkOutDate = "";
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public String getRoomType() {
        return roomType;
    }

    public boolean isReserved() {
        return reserved;
    }

    public void setReserved(boolean reserved) {
        this.reserved = reserved;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName == null ? "" : customerName;
    }

    public String getCheckInDate() {
        return checkInDate;
    }

    public void setCheckInDate(String checkInDate) {
        this.checkInDate = checkInDate == null ? "" : checkInDate;
    }

    public String getCheckOutDate() {
        return checkOutDate;
    }

    public void setCheckOutDate(String checkOutDate) {
        this.checkOutDate = checkOutDate == null ? "" : checkOutDate;
    }

    /**
     * Release the room back to available state (used on cancellation).
     */
    public void release() {
        this.reserved = false;
        this.customerName = "";
        this.checkInDate = "";
        this.checkOutDate = "";
    }

    @Override
    public String toString() {
        return "Room " + roomNumber + " (" + roomType + ") - " +
               (reserved ? "Reserved: " + customerName : "Available");
    }
}
