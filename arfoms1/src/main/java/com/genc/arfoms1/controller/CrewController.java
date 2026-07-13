package com.genc.arfoms1.controller;

import com.genc.arfoms1.model.CrewAssignment;
import com.genc.arfoms1.service.CrewService;
import com.genc.arfoms1.dto.CrewSchedulerDisplayResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*", allowedHeaders = "*")
@RestController
@RequestMapping("/api/crew")
public class CrewController {

    private final CrewService crewService;

    public CrewController(CrewService crewService) {
        this.crewService = crewService;
    }

    @PostMapping("/assign")
    public ResponseEntity<CrewAssignment> assignCrew(@RequestBody CrewAssignment assignment) {
        CrewAssignment saved = crewService.assignCrew(assignment);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @PutMapping("/swap/{id}")
    public ResponseEntity<CrewAssignment> swapCrew(
            @PathVariable Integer id,
            @RequestBody Map<String, String> payload) {
        String newCrewMemberName = payload.get("newCrewMemberName");
        CrewAssignment updated = crewService.swapCrew(id, newCrewMemberName);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/record-duty/{id}")
    public ResponseEntity<CrewAssignment> recordDutyHours(
            @PathVariable Integer id,
            @RequestBody Map<String, BigDecimal> payload) {
        BigDecimal hours = payload.get("dutyHours");
        CrewAssignment updated = crewService.recordDutyHours(id, hours);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/roster/{name}")
    public ResponseEntity<Map<String, List<CrewSchedulerDisplayResponse>>> getCrewRoster(@PathVariable String name) {
        Map<String, List<CrewSchedulerDisplayResponse>> separatedRoster = crewService.getSeparatedWorkRoster(name);
        return ResponseEntity.ok(separatedRoster);
    }

    @GetMapping("/dashboard/{name}")
    public ResponseEntity<List<CrewAssignment>> getCrewDashboard(@PathVariable String name) {
        List<CrewAssignment> dashboardFlights = crewService.getActiveRosterForDashboard(name);
        return ResponseEntity.ok(dashboardFlights);
    }

    @GetMapping("/admin-view/{name}")
    public ResponseEntity<List<CrewSchedulerDisplayResponse>> getAdminView(@PathVariable String name) {
        List<CrewSchedulerDisplayResponse> enrichedRoster = crewService.getAdminViewRoster(name);
        return ResponseEntity.ok(enrichedRoster);
    }
}