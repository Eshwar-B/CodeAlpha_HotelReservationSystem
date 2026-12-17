package com.github.codealpha;

/**
 * Original entry-point class preserved for backwards compatibility.
 * Delegates to {@link HotelConsoleApp}, which uses the refactored
 * {@link HotelService} business-logic layer.
 */
public class HotelReservation {
    public static void main(String[] args) {
        HotelConsoleApp app = new HotelConsoleApp();
        app.run();
    }
}
