package com.github.codealpha;

public class Room {
    private int roomNumber;
    private String roomType;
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
        this.customerName = customerName;
    }

    public String getCheckInDate() {
        return checkInDate;
    }

    public void setCheckInDate(String checkInDate) {
        this.checkInDate = checkInDate;
    }

    public String getCheckOutDate() {
        return checkOutDate;
    }

    public void setCheckOutDate(String checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    @Override
    public String toString() {
        return "Room " + roomNumber + " (" + roomType + ") - " + 
               (reserved ? "Reserved: " + customerName : "Available");
    }
}
