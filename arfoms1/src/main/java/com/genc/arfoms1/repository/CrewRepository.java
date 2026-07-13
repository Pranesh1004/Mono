package com.genc.arfoms1.repository;

import java.util.List;
import com.genc.arfoms1.model.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.genc.arfoms1.model.CrewAssignment;

@Repository
public interface CrewRepository extends JpaRepository<CrewAssignment, Integer> {

    List<CrewAssignment> findByCrewMemberName(String crewMemberName);

    @Query("SELECT c FROM CrewAssignment c WHERE c.flight.flightId = :flightId")
    List<CrewAssignment> findByFlightId(@Param("flightId") Long flightId);

    List<CrewAssignment> findByCrewMemberNameAndAssignmentStatus(String crewMemberName, AssignmentStatus assignmentStatus);
}