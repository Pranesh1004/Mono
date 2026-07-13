package com.genc.arfoms1.service;

import java.util.List;

import com.genc.arfoms1.dto.PassengerFlightInfo;
import com.genc.arfoms1.model.CheckIn;

public interface CheckinService {
    CheckIn checkInPassenger(int bookingId, int baggageCount, double baggageWeight);
    String generateBoardingPass(int bookingId);
    String generateBaggageTag(int bookingId, int baggageNumber);
    CheckIn boardPassenger(int bookingId);
    List<CheckIn> getBoardingSequence(String flightRoute);

    /** Ground-staff lookup: which passenger(s) belong to a booking and which flight they are on. */
    PassengerFlightInfo getPassengerFlightInfo(int bookingId);

    /** Gate boarding queue: all passengers who have checked in (CHECKED_IN or already BOARDED). */
    List<PassengerFlightInfo> getBoardingQueue();
}