package com.genc.arfoms1.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.genc.arfoms1.model.enums.AssignmentStatus;
import com.genc.arfoms1.model.CrewAssignment;
import com.genc.arfoms1.repository.CrewRepository;
import com.genc.arfoms1.model.Flight;
import com.genc.arfoms1.dto.CrewSchedulerDisplayResponse;

@Service
public class CrewService {

    private final CrewRepository crewRepository;
    private final FlightService flightService;
    private static final DateTimeFormatter FLIGHT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public CrewService(CrewRepository crewRepository, FlightService flightService) {
        this.crewRepository = crewRepository;
        this.flightService = flightService;
    }

    @Transactional
    public CrewAssignment assignCrew(CrewAssignment assignment) {
        Flight flight = flightService.getFlight(assignment.getFlightId());
        if (flight == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Integration Guard: Flight ID " + assignment.getFlightId() + " does not exist in the system.");
        }

        BigDecimal incomingHours = assignment.getDutyHours() != null ? assignment.getDutyHours() : BigDecimal.ZERO;
        if (incomingHours.compareTo(new BigDecimal("12.0")) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Duty hours violate safety rest limits (max 12 hours per assignment).");
        }

        BigDecimal currentHours = crewRepository.findByCrewMemberName(assignment.getCrewMemberName()).stream()
                .filter(a -> a.getAssignmentStatus() == AssignmentStatus.SCHEDULED)
                .map(CrewAssignment::getDutyHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (currentHours.add(incomingHours).compareTo(new BigDecimal("40.0")) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Crew member exceeds maximum allowed cumulative duty hours limit (max 40 hours).");
        }

        boolean roleTaken = crewRepository.findByFlightId(assignment.getFlightId()).stream()
                .anyMatch(a -> a.getRole() == assignment.getRole() && a.getAssignmentStatus() == AssignmentStatus.SCHEDULED);
        if (roleTaken) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Role " + assignment.getRole() + " is already assigned to Flight ID " + assignment.getFlightId());
        }

        if (flight.getDepartureTime() != null && flight.getArrivalTime() != null) {
            LocalDateTime newStart = LocalDateTime.parse(flight.getDepartureTime(), FLIGHT_TIME_FORMATTER);
            LocalDateTime newEnd = LocalDateTime.parse(flight.getArrivalTime(), FLIGHT_TIME_FORMATTER);

            List<CrewAssignment> existingScheduled = crewRepository.findByCrewMemberNameAndAssignmentStatus(
                    assignment.getCrewMemberName(), AssignmentStatus.SCHEDULED);

            for (CrewAssignment existing : existingScheduled) {
                Flight extFlight = flightService.getFlight(existing.getFlightId());
                if (extFlight != null && extFlight.getDepartureTime() != null && extFlight.getArrivalTime() != null) {
                    LocalDateTime extStart = LocalDateTime.parse(extFlight.getDepartureTime(), FLIGHT_TIME_FORMATTER);
                    LocalDateTime extEnd = LocalDateTime.parse(extFlight.getArrivalTime(), FLIGHT_TIME_FORMATTER);

                    if (newStart.isBefore(extEnd) && newEnd.isAfter(extStart)) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "Crew member is already double-booked on another flight during this time window.");
                    }
                }
            }
        }

        assignment.setFlight(flight);
        assignment.setAssignmentStatus(AssignmentStatus.SCHEDULED);
        return crewRepository.save(assignment);
    }

    @Transactional
    public CrewAssignment swapCrew(Integer assignmentId, String newCrewMemberName) {
        CrewAssignment original = crewRepository.findById(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assignment ID not found."));

        original.setAssignmentStatus(AssignmentStatus.SWAPPED);
        crewRepository.save(original);

        CrewAssignment newAssignment = new CrewAssignment();
        newAssignment.setCrewMemberName(newCrewMemberName);
        newAssignment.setFlight(original.getFlight());
        newAssignment.setRole(original.getRole());
        newAssignment.setDutyHours(original.getDutyHours());
        newAssignment.setAssignmentStatus(AssignmentStatus.SCHEDULED);

        return crewRepository.save(newAssignment);
    }

    @Transactional
    public CrewAssignment recordDutyHours(Integer assignmentId, BigDecimal hours) {
        CrewAssignment assignment = crewRepository.findById(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assignment ID not found."));

        try {
            Flight flight = flightService.getFlight(assignment.getFlightId());
            if (flight != null && flight.getDepartureTime() != null && flight.getArrivalTime() != null) {
                long minutes = Duration.between(
                        LocalDateTime.parse(flight.getDepartureTime(), FLIGHT_TIME_FORMATTER),
                        LocalDateTime.parse(flight.getArrivalTime(), FLIGHT_TIME_FORMATTER)
                ).toMinutes();
                hours = BigDecimal.valueOf(minutes / 60.0).setScale(1, java.math.RoundingMode.HALF_UP);
            }
        } catch (Exception e) {
            if (hours == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Dynamic time tracking failed, and no manual hours fallback was provided.");
            }
        }

        assignment.setDutyHours(hours);
        assignment.setAssignmentStatus(AssignmentStatus.COMPLETED);
        return crewRepository.save(assignment);
    }

    @Transactional(readOnly = true)
    public List<CrewAssignment> getCrewRoster(String crewMemberName) {
        return crewRepository.findByCrewMemberName(crewMemberName);
    }

    @Transactional
    public void deleteCrew(Integer id) {
        if (!crewRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Crew assignment not found with id: " + id);
        }
        crewRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<CrewAssignment> getActiveRosterForDashboard(String name) {
        return crewRepository.findByCrewMemberNameAndAssignmentStatus(name, AssignmentStatus.SCHEDULED);
    }

    @Transactional(readOnly = true)
    public List<CrewSchedulerDisplayResponse> getAdminViewRoster(String crewMemberName) {
        List<CrewAssignment> assignments = crewRepository.findByCrewMemberName(crewMemberName);
        List<CrewSchedulerDisplayResponse> responseList = new ArrayList<>();

        for (CrewAssignment assignment : assignments) {
            Flight flight = flightService.getFlight(assignment.getFlightId());
            CrewSchedulerDisplayResponse.CrewSchedulerDisplayResponseBuilder builder = CrewSchedulerDisplayResponse.builder()
                    .assignmentId(assignment.getAssignmentId())
                    .crewMemberName(assignment.getCrewMemberName())
                    .role(assignment.getRole())
                    .assignmentStatus(assignment.getAssignmentStatus())
                    .dutyHours(assignment.getDutyHours());

            if (flight != null) {
                builder.flightNumber(flight.getFlightNumber())
                        .origin(flight.getOrigin())
                        .destination(flight.getDestination())
                        .departureTime(flight.getDepartureTime())
                        .arrivalTime(flight.getArrivalTime());
            }

            responseList.add(builder.build());
        }
        return responseList;
    }

    @Transactional(readOnly = true)
    public Map<String, List<CrewSchedulerDisplayResponse>> getSeparatedWorkRoster(String crewMemberName) {
        List<CrewSchedulerDisplayResponse> fullEnrichedRoster = getAdminViewRoster(crewMemberName);

        Map<String, List<CrewSchedulerDisplayResponse>> groupedRoster = new HashMap<>();
        groupedRoster.put("upcoming", new ArrayList<>());
        groupedRoster.put("done", new ArrayList<>());

        for (CrewSchedulerDisplayResponse response : fullEnrichedRoster) {
            if (response.getAssignmentStatus() == AssignmentStatus.SCHEDULED) {
                groupedRoster.get("upcoming").add(response);
            } else if (response.getAssignmentStatus() == AssignmentStatus.COMPLETED) {
                groupedRoster.get("done").add(response);
            }
        }
        return groupedRoster;
    }
}