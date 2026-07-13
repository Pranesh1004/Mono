package com.genc.arfoms1.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.genc.arfoms1.dto.PassengerFlightInfo;
import com.genc.arfoms1.model.Booking;
import com.genc.arfoms1.model.CheckIn;
import com.genc.arfoms1.model.enums.CheckInStatus;
import com.genc.arfoms1.model.Flight;
import com.genc.arfoms1.model.Passenger;
import com.genc.arfoms1.repository.BookingRepository;
import com.genc.arfoms1.repository.CheckInRepository;
import com.genc.arfoms1.repository.FlightRepository;

@Service
public class CheckinServiceImpl implements CheckinService {

    private static final Logger log = LoggerFactory.getLogger(CheckinServiceImpl.class);

    private final CheckInRepository checkInRepository;
    // Read-only access to other modules' tables (never modified by ground staff).
    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;

    public CheckinServiceImpl(CheckInRepository checkInRepository,
                              BookingRepository bookingRepository,
                              FlightRepository flightRepository) {
        this.checkInRepository = checkInRepository;
        this.bookingRepository = bookingRepository;
        this.flightRepository = flightRepository;
    }

    @Override
    public CheckIn checkInPassenger(int bookingId, int baggageCount, double baggageWeight) {
        // 1. Strict backend business logic validation for baggage limits
        if (baggageWeight < 0 || baggageWeight > 30.0) {
            throw new IllegalArgumentException("Baggage weight must be between 0 and 30.0 kg.");
        }
        if (baggageCount < 0 || baggageCount > 5) {
            throw new IllegalArgumentException("Baggage piece count must be between 0 and 5 pieces.");
        }

        // A check-in can only happen against a real booking.
        Booking booking = bookingRepository.findById((long) bookingId)
                .orElseThrow(() -> new IllegalArgumentException("No booking found for id: " + bookingId));

        // Reuse an existing check-in row if present, otherwise start a new one.
        CheckIn checkIn = checkInRepository.findByBooking_Id((long) bookingId);
        if (checkIn == null) {
            checkIn = new CheckIn();
            checkIn.setBooking(booking);
        }

        checkIn.setCheckInStatus(CheckInStatus.CHECKED_IN);
        checkIn.setBaggageCount(baggageCount);
        checkIn.setBaggageWeight(baggageWeight);
        checkIn.setCheckInTime(LocalDateTime.now());

        CheckIn saved = checkInRepository.save(checkIn);
        log.info("Passenger checked in for bookingId={} (pnr={})", bookingId, booking.getPnr());
        return saved;
    }

    @Override
    public String generateBoardingPass(int bookingId) {
        LocalDateTime now = LocalDateTime.now();
        // Format: BP-<numeric-id>-<HHmm>
        return "BP-" + bookingId
                + "-" + String.format("%02d%02d", now.getHour(), now.getMinute());
    }

    @Override
    public String generateBaggageTag(int bookingId, int baggageNumber) {
        // Format: BAG-<numeric-id>-<zero-padded-piece-number>
        return "BAG-" + bookingId
                + "-" + String.format("%02d", baggageNumber);
    }

    @Override
    public CheckIn boardPassenger(int bookingId) {
        return checkInRepository
                .findByBooking_IdAndCheckInStatus((long) bookingId, CheckInStatus.CHECKED_IN)
                .stream()
                .findFirst()
                .map(c -> {
                    c.setCheckInStatus(CheckInStatus.BOARDED);
                    log.info("Passenger boarded for bookingId={}", bookingId);
                    return checkInRepository.save(c);
                })
                .orElseThrow(() -> {
                    log.warn("No CHECKED_IN record found for bookingId={}", bookingId);
                    return new IllegalStateException(
                            "No CHECKED_IN record found for booking: " + bookingId);
                });
    }

    @Override
    public List<CheckIn> getBoardingSequence(String flightRoute) {
        // Returns all CHECKED_IN records sorted by check-in time (FIFO boarding order)
        return checkInRepository.findByCheckInStatusOrderByCheckInTimeAsc(CheckInStatus.CHECKED_IN);
    }

    @Override
    public PassengerFlightInfo getPassengerFlightInfo(int bookingId) {

        Booking booking = bookingRepository.findById((long) bookingId)
                .orElseThrow(() -> new IllegalArgumentException("No booking found for id: " + bookingId));

        // Passengers on this booking.
        List<String> passengerNames = new ArrayList<>();
        if (booking.getPassengerDetails() != null) {
            for (Passenger p : booking.getPassengerDetails()) {
                if (p != null && p.getFullName() != null) {
                    passengerNames.add(p.getFullName());
                }
            }
        }
        String primaryPassenger = passengerNames.isEmpty() ? "N/A" : passengerNames.get(0);

        // Resolve the flight for this booking (booking stores a numeric flight id).
        String flightNumber = booking.getAirline();
        String flightName = null;
        Long flightId = booking.getFlightId() == null ? null : booking.getFlightId().longValue();
        String origin = booking.getFromLocation();
        String destination = booking.getToLocation();
        if (flightId != null) {
            Flight flight = flightRepository.findById(flightId).orElse(null);
            if (flight != null) {
                flightNumber = flight.getFlightNumber();
                flightName = flight.getFlightName();
                if (flight.getOrigin() != null) origin = flight.getOrigin();
                if (flight.getDestination() != null) destination = flight.getDestination();
            }
        }
        String route = (origin != null && destination != null) ? origin + " \u2192 " + destination : null;

        // Current check-in status for ground staff.
        CheckIn existing = checkInRepository.findByBooking_Id((long) bookingId);
        String status = (existing == null || existing.getCheckInStatus() == null)
                ? "Not Checked In"
                : existing.getCheckInStatus().name();

        log.info("Passenger/flight lookup for bookingId={} -> passenger='{}', flight='{}'",
                bookingId, primaryPassenger, flightNumber);

        return PassengerFlightInfo.builder()
                .bookingId(booking.getId())
                .pnr(booking.getPnr())
                .passengerName(primaryPassenger)
                .passengerNames(passengerNames)
                .flightId(flightId)
                .flightNumber(flightNumber)
                .flightName(flightName)
                .origin(origin)
                .destination(destination)
                .route(route)
                .seat(booking.getSeat())
                .travelClass(booking.getFlightType())
                .status(status)
                .build();
    }

    @Override
    public List<PassengerFlightInfo> getBoardingQueue() {
        // Only passengers who have checked in appear in the gate queue
        // (CHECKED_IN = waiting to board, BOARDED = already boarded).
        List<CheckIn> records = checkInRepository.findByCheckInStatusInOrderByCheckInTimeAsc(
                List.of(CheckInStatus.CHECKED_IN, CheckInStatus.BOARDED));

        List<PassengerFlightInfo> queue = new ArrayList<>();
        for (CheckIn record : records) {
            try {
                Integer queuedBookingId = record.getBookingId();
                if (queuedBookingId != null) {
                    queue.add(getPassengerFlightInfo(queuedBookingId));
                }
            } catch (IllegalArgumentException ex) {
                log.warn("Skipping boarding-queue entry; booking missing for bookingId={}", record.getBookingId());
            }
        }
        return queue;
    }
}