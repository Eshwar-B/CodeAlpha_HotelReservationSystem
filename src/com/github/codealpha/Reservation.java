package com.github.codealpha;

public class Reservation {
    private String customerName;
    private int roomNumber;
    private String roomType;
    private String checkInDate;
    private String checkOutDate;

    public Reservation(String customerName, int roomNumber, String roomType, 
                       String checkInDate, String checkOutDate) {
        this.customerName = customerName;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
    }

    public String getCustomerName() {
        return customerName;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public String getRoomType() {
        return roomType;
    }

    public String getCheckInDate() {
        return checkInDate;
    }

    public String getCheckOutDate() {
        return checkOutDate;
    }

    @Override
    public String toString() {
        return "Reservation{" +
               "customerName='" + customerName + '\'' +
               ", roomNumber=" + roomNumber +
               ", roomType='" + roomType + '\'' +
               ", checkInDate='" + checkInDate + '\'' +
               ", checkOutDate='" + checkOutDate + '\'' +
               '}';
    }
}
