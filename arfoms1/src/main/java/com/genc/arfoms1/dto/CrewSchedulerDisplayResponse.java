package com.genc.arfoms1.dto;

import com.genc.arfoms1.model.enums.AssignmentStatus;
import com.genc.arfoms1.model.enums.CrewRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrewSchedulerDisplayResponse {
    private Integer assignmentId;
    private String crewMemberName;
    private CrewRole role;
    private AssignmentStatus assignmentStatus;
    private BigDecimal dutyHours;
    private String flightNumber;
    private String origin;
    private String destination;
    private String departureTime;
    private String arrivalTime;
}