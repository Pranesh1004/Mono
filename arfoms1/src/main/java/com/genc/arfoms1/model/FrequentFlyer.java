package com.genc.arfoms1.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Data
@Entity
@Table(name = "frequent_flyer", uniqueConstraints = @UniqueConstraint(columnNames = "member_name"))
public class FrequentFlyer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id")
    @JsonProperty("memberId")
    private Integer memberId;

    @Column(name = "member_name", nullable = false, length = 100)
    @JsonProperty("memberName")
    private String memberName;

    @Column(name = "miles_balance")
    @JsonProperty("milesBalance")
    private Integer milesBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "membership_tier")
    @JsonProperty("membershipTier")
    private MembershipTier membershipTier;

    // Kept as LocalDate to satisfy your compilation type logic
    // Automatically converts to an ISO String format ("YYYY-MM-DD") for JavaScript compatibility
    @Column(name = "enrollment_date")
    @JsonProperty("enrollmentDate")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate enrollmentDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_status")
    @JsonProperty("memberStatus")
    private MemberStatus memberStatus;

    public enum MembershipTier { SILVER, GOLD, PLATINUM }
    public enum MemberStatus { ACTIVE, INACTIVE }
}