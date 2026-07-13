package com.genc.arfoms1.controller;

import com.genc.arfoms1.model.Booking;
import com.genc.arfoms1.model.Flight;
import com.genc.arfoms1.model.Passenger;
import com.genc.arfoms1.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/flights")
@CrossOrigin(origins = "*")
public class BookingController {

    private static final Logger log = LoggerFactory.getLogger(BookingController.class);

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public List<Flight> listFlights() {
        log.info("GET /flights - listing all available flights");
        return bookingService.searchAvailableFlights(new Booking());
    }

    @PostMapping("/search")
    public List<Flight> searchFlights(@RequestBody Booking searchCriteria) {
        log.info("POST /flights/search - from={}, to={}, date={}, type={}",
                searchCriteria.getFromLocation(), searchCriteria.getToLocation(),
                searchCriteria.getDepartureDate(), searchCriteria.getFlightType());
        return bookingService.searchAvailableFlights(searchCriteria);
    }

    @PostMapping("/passenger")
    public Booking prepareDraft(@RequestBody Booking booking) {
        log.info("POST /flights/passenger - preparing booking draft");
        return bookingService.prepareBookingDraft(booking);
    }

    @GetMapping("/passenger/{passengerId}")
    public Passenger getPassenger(@PathVariable Long passengerId) {
        log.info("GET /flights/passenger/{} - fetching passenger details", passengerId);
        return bookingService.getPassengerById(passengerId);
    }

    @PostMapping("/passenger/validate")
    public Map<String, Object> validatePassengers(@RequestBody Booking booking) {
        log.info("POST /flights/passenger/validate - checking passenger uniqueness on flight {}",
                booking.getFlightId());
        bookingService.validateNoDuplicatePassengerOnFlight(booking);
        return Map.of("ok", true);
    }

    @PostMapping("/passenger/confirm")
    public Booking createBooking(@RequestBody Booking booking) {
        log.info("POST /flights/passenger/confirm - creating new booking");
        return bookingService.createBooking(booking);
    }

    @GetMapping("/confirmation/{bookingId}")
    public Booking getConfirmation(@PathVariable Long bookingId) {
        log.info("GET /flights/confirmation/{} - fetching booking confirmation", bookingId);
        return bookingService.getBookingById(bookingId);
    }

    @GetMapping("/manage")
    public Booking manage() {
        log.info("GET /flights/manage - fetching most recent booking");
        return bookingService.getBookingDetails();
    }

    @GetMapping("/bookings")
    public List<Booking> allBookings() {
        log.info("GET /flights/bookings - fetching all bookings");
        return bookingService.getAllBookings();
    }

    @PostMapping("/{bookingId}/modify")
    public Booking modify(@PathVariable Long bookingId, @RequestBody Booking updatedBooking) {
        log.info("POST /flights/{}/modify - modifying booking", bookingId);
        return bookingService.modifyBooking(bookingId, updatedBooking);
    }

    @PostMapping("/{bookingId}/cancel")
    public Booking cancel(@PathVariable Long bookingId) {
        log.info("POST /flights/{}/cancel - cancelling booking", bookingId);
        return bookingService.cancelBooking(bookingId);
    }
}