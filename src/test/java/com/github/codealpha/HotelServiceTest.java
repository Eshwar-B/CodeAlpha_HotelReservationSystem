package com.github.codealpha;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link HotelService} business logic.
 * Each test uses an isolated temporary data directory.
 */
class HotelServiceTest {

    private HotelService service;

    @BeforeEach
    void setUp(@TempDir Path tmpDir) {
        service = new HotelService(new HotelRepository(tmpDir.toString()));
    }

    /* ---------------------------------------------------------------- rooms */

    @Test
    void getRoomsReturnsAllRooms() {
        List<Room> rooms = service.getRooms();
        assertEquals(10, rooms.size());
    }

    @Test
    void getRoomsByCategory() {
        List<Room> deluxe = service.getRoomsByCategory("Deluxe");
        assertEquals(4, deluxe.size());
        assertTrue(deluxe.stream().allMatch(r -> "Deluxe".equalsIgnoreCase(r.getRoomType())));

        List<Room> suite = service.getRoomsByCategory("Suite");
        assertEquals(2, suite.size());
    }

    @Test
    void getAvailableRoomsExcludesOccupied() {
        // Book room 101 first
        service.createReservation("Alice", 101, "2027-03-01", "2027-03-05", "Cash");
        List<Room> available = service.getAvailableRooms("2027-03-01", "2027-03-05");
        assertFalse(available.stream().anyMatch(r -> r.getRoomNumber() == 101));
        assertTrue(available.stream().anyMatch(r -> r.getRoomNumber() == 102));
    }

    /* ---------------------------------------------------------------- validation */

    @Test
    void validateCustomerNameRejectsEmpty() {
        HotelService.ValidationResult r = service.validateCustomerName("");
        assertFalse(r.ok);
        assertNotNull(r.message);
    }

    @Test
    void validateCustomerNameAcceptsValid() {
        HotelService.ValidationResult r = service.validateCustomerName("  John Doe  ");
        assertTrue(r.ok);
        assertEquals("John Doe", r.value);
    }

    @Test
    void validateRoomNumberRejectsNonExistent() {
        HotelService.ValidationResult r = service.validateRoomNumber("999");
        assertFalse(r.ok);
    }

    @Test
    void validateDatesRejectsPast() {
        HotelService.ValidationResult r = service.validateDates("2020-01-01", "2020-01-05");
        assertFalse(r.ok);
    }

    @Test
    void validateDatesRejectsSameDay() {
        HotelService.ValidationResult r = service.validateDates("2027-03-01", "2027-03-01");
        assertFalse(r.ok);
    }

    @Test
    void validateDatesRejectsInverted() {
        HotelService.ValidationResult r = service.validateDates("2027-03-05", "2027-03-01");
        assertFalse(r.ok);
    }

    @Test
    void validateDatesAcceptsFutureRange() {
        HotelService.ValidationResult r = service.validateDates("2027-03-01", "2027-03-05");
        assertTrue(r.ok);
    }

    /* ---------------------------------------------------------------- double booking */

    @Test
    void preventsOverlappingBooking() {
        service.createReservation("Alice", 101, "2027-03-01", "2027-03-05", "Cash");
        HotelService.Result<Reservation> r = service.createReservation("Bob", 101, "2027-03-03", "2027-03-07", "Cash");
        assertFalse(r.ok);
        assertNotNull(r.error);
    }

    @Test
    void allowsNonOverlappingBookingDifferentRoom() {
        service.createReservation("Alice", 101, "2027-03-01", "2027-03-05", "Cash");
        HotelService.Result<Reservation> r = service.createReservation("Bob", 102, "2027-03-01", "2027-03-05", "Card");
        assertTrue(r.ok);
    }

    @Test
    void allowsBookingAfterPreviousEnds() {
        service.createReservation("Alice", 101, "2027-03-01", "2027-03-05", "Cash");
        HotelService.Result<Reservation> r = service.createReservation("Bob", 101, "2027-03-05", "2027-03-08", "Card");
        assertTrue(r.ok);
    }

    /* ---------------------------------------------------------------- cancellation releases room */

    @Test
    void cancellationReleasesRoom() {
        service.createReservation("Alice", 101, "2027-03-01", "2027-03-05", "Cash");
        assertTrue(service.findRoom(101).isReserved());

        service.cancelReservation("Alice");
        assertFalse(service.findRoom(101).isReserved());

        // Room should be bookable again for same dates
        HotelService.Result<Reservation> r = service.createReservation("Bob", 101, "2027-03-01", "2027-03-05", "Cash");
        assertTrue(r.ok);
    }

    /* ---------------------------------------------------------------- pricing */

    @Test
    void calculatesPriceCorrectly() {
        HotelService.Pricing p = service.calculatePrice("Deluxe", 3);
        assertEquals(100.0, p.ratePerNight);
        assertEquals(300.0, p.subtotal);
        assertEquals(54.0, p.tax);
        assertEquals(354.0, p.total);
    }

    @Test
    void calculatesPriceStandard() {
        HotelService.Pricing p = service.calculatePrice("Standard", 2);
        assertEquals(150.0, p.subtotal);
        assertEquals(27.0, p.tax);
        assertEquals(177.0, p.total);
    }

    /* ---------------------------------------------------------------- stats */

    @Test
    void statsReflectOccupancy() {
        service.createReservation("Alice", 101, "2027-03-01", "2027-03-05", "Cash");
        HotelService.Stats s = service.getStats();
        assertEquals(10, s.totalRooms);
        assertEquals(1, s.occupied);
        assertEquals(9, s.available);
        assertEquals(1, s.activeReservations);
        assertEquals(10.0, s.occupancyRate);
    }
}
