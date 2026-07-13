package com.genc.arfoms1.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.genc.arfoms1.dto.PassengerFlightInfo;
import com.genc.arfoms1.service.CheckinService;
import com.genc.arfoms1.model.CheckIn;

@RestController
@RequestMapping("/api/checkin")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class CheckInController {

    private static final Logger log = LoggerFactory.getLogger(CheckInController.class);

    private final CheckinService checkinService;

    public CheckInController(CheckinService checkinService) {
        this.checkinService = checkinService; //constructor injection
    }


    @GetMapping("/passenger")
    public ResponseEntity<?> lookupPassenger(@RequestParam int bookingId) {
        log.info("Looking up passenger/flight info for bookingId={}", bookingId);
        try {
            PassengerFlightInfo info = checkinService.getPassengerFlightInfo(bookingId);
            return ResponseEntity.ok(info);
        } catch (IllegalArgumentException ex) {
            log.warn("Lookup failed for bookingId={}: {}", bookingId, ex.getMessage());
            Map<String, String> err = new HashMap<>();
            err.put("error", ex.getMessage());
            return ResponseEntity.status(404).body(err);
        }
    }


    @GetMapping("/boarding-queue")
    public ResponseEntity<List<PassengerFlightInfo>> boardingQueue() {
        List<PassengerFlightInfo> queue = checkinService.getBoardingQueue();
        log.info("Boarding queue requested; {} checked-in passenger(s)", queue.size());
        return ResponseEntity.ok(queue);
    }

    @GetMapping("/passenger/{bookingId}")
    public ResponseEntity<?> checkInPassenger(@PathVariable int bookingId, @RequestParam(required = false) Integer baggageCount, @RequestParam double baggageWeight) {

        log.info("Checking in passenger for bookingId={}, baggageCount={}, baggageWeight={}", bookingId, baggageCount, baggageWeight);
        try {
            int count = baggageCount == null ? 0 : baggageCount;
            CheckIn checkIn = checkinService.checkInPassenger(bookingId, count, baggageWeight);
            return ResponseEntity.ok(checkIn);
        } catch (IllegalArgumentException ex) {
            log.warn("Check-in failed for bookingId={}: {}", bookingId, ex.getMessage());
            Map<String, String> err = new HashMap<>();
            err.put("error", ex.getMessage());
            return ResponseEntity.status(404).body(err);
        }
    }

    @GetMapping("/boarding-pass/{bookingId}")
    public ResponseEntity<Map<String, String>> issueBoardingPass(
            @PathVariable int bookingId) {

        log.info("Issuing boarding pass for bookingId={}", bookingId);
        String boardingPassNumber = checkinService.generateBoardingPass(bookingId);

        Map<String, String> response = new HashMap<>();
        response.put("bookingId",         String.valueOf(bookingId));
        response.put("boardingPassNumber", boardingPassNumber);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/baggage-tag/{bookingId}/{baggageNumber}")
    public ResponseEntity<Map<String, String>> tagBaggage(
            @PathVariable int bookingId,
            @PathVariable int    baggageNumber) {

        log.info("Tagging baggage for bookingId={}, baggageNumber={}", bookingId, baggageNumber);
        String tag = checkinService.generateBaggageTag(bookingId, baggageNumber);

        Map<String, String> response = new HashMap<>();
        response.put("bookingId",     String.valueOf(bookingId));
        response.put("baggageNumber", String.valueOf(baggageNumber));
        response.put("baggageTag",    tag);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/board/{bookingId}")
    public ResponseEntity<?> boardPassenger(@PathVariable int bookingId) {
        log.info("Boarding passenger for bookingId={}", bookingId);
        try {
            CheckIn boarded = checkinService.boardPassenger(bookingId);
            return ResponseEntity.ok(boarded);
        } catch (IllegalStateException ex) {
            log.warn("Unable to board passenger for bookingId={}: {}", bookingId, ex.getMessage());
            Map<String, String> err = new HashMap<>();
            err.put("error", ex.getMessage());
            return ResponseEntity.status(409).body(err);
        }
    }
}