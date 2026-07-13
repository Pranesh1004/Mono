package com.genc.arfoms1.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.genc.arfoms1.model.CheckIn;
import com.genc.arfoms1.model.enums.CheckInStatus;

@Repository
public interface CheckInRepository extends JpaRepository<CheckIn, Long> {

    List<CheckIn> findByBooking_IdAndCheckInStatus(Long bookingId, CheckInStatus status);
    // select * from check_in where booking_id = ? and check_in_status = ?
    List<CheckIn> findByCheckInStatusOrderByCheckInTimeAsc(CheckInStatus status);

    // Gate boarding queue: records in any of the given statuses, oldest check-in first.
    List<CheckIn> findByCheckInStatusInOrderByCheckInTimeAsc(Collection<CheckInStatus> statuses);

    CheckIn findByBooking_Id(Long bookingId);
}
