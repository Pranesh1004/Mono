package com.genc.arfoms1.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.genc.arfoms1.model.enums.CheckInStatus;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Transient;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@Entity
@Table(name = "check_in")
public class CheckIn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long checkInId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Booking booking;

    @Column(nullable = false)
    private LocalDateTime checkInTime;

    @Column(nullable = false)
    private int baggageCount;

    @Column(nullable = false)
    private double baggageWeight;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CheckInStatus checkInStatus;

    public CheckIn() {
    }

    @Transient
    public Integer getBookingId() {
        return booking != null && booking.getId() != null ? booking.getId().intValue() : null;
    }

    public void setBookingId(Integer bookingId) {
        if (bookingId == null) {
            this.booking = null;
            return;
        }
        if (this.booking == null) {
            this.booking = new Booking();
        }
        this.booking.setId(bookingId.longValue());
    }
}