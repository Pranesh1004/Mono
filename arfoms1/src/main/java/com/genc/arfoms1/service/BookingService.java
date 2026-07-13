package com.genc.arfoms1.service;

import com.genc.arfoms1.model.Booking;
import com.genc.arfoms1.model.Flight;
import com.genc.arfoms1.model.Passenger;

import java.util.List;

public interface BookingService {

    List<Flight> searchAvailableFlights(Booking searchCriteria);

    Booking prepareBookingDraft(Booking booking);

    Booking createBooking(Booking booking);

    void validateNoDuplicatePassengerOnFlight(Booking booking);

    Booking modifyBooking(Long bookingId, Booking updatedBooking);

    Booking cancelBooking(Long bookingId);

    Booking getBookingDetails();

    Booking getBookingById(Long bookingId);

    List<Booking> getAllBookings();

    Passenger getPassengerById(Long passengerId);
}