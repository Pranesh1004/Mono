package com.genc.arfoms1.service;

import com.genc.arfoms1.model.Booking;
import com.genc.arfoms1.model.FrequentFlyer;
import com.genc.arfoms1.model.FrequentFlyer.*;
import com.genc.arfoms1.model.Passenger;
import com.genc.arfoms1.repository.BookingRepository;
import com.genc.arfoms1.repository.FrequentFlyerRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class LoyaltyService {

    private static final int PLATINUM_THRESHOLD = 25000;
    private static final int GOLD_THRESHOLD = 10000;

    private final FrequentFlyerRepository repository;
    private final BookingRepository bookingRepository;

    public LoyaltyService(FrequentFlyerRepository repository, BookingRepository bookingRepository) {
        this.repository = repository;
        this.bookingRepository = bookingRepository;
    }

    // ------------------------------------------------------------------
    // Enrollment
    // ------------------------------------------------------------------

    public FrequentFlyer enrollFrequentFlyer(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Member name is required");
        }

        String trimmedName = name.trim();

        Optional<FrequentFlyer> existing = repository.findByMemberNameIgnoreCase(trimmedName);
        if (existing.isPresent()) {
            throw new IllegalArgumentException(
                    "A frequent flyer named '" + trimmedName + "' is already enrolled (memberId: "
                            + existing.get().getMemberId() + ")");
        }

        return createNewFrequentFlyerRow(trimmedName);
    }

    private FrequentFlyer createNewFrequentFlyerRow(String name) {
        FrequentFlyer member = new FrequentFlyer();
        member.setMemberName(name);
        member.setMilesBalance(0);
        member.setMembershipTier(MembershipTier.SILVER);
        member.setEnrollmentDate(LocalDate.now());
        member.setMemberStatus(MemberStatus.ACTIVE);
        return repository.save(member);
    }

    // ------------------------------------------------------------------
    // creditMiles - booking driven
    // ------------------------------------------------------------------

    @Transactional
    public FrequentFlyer creditMiles(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        return creditMiles(booking);
    }

    @Transactional
    public FrequentFlyer creditMiles(Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("Booking is required");
        }

        if (!"COMPLETED".equalsIgnoreCase(booking.getStatus()) && !"CONFIRMED".equalsIgnoreCase(booking.getStatus())) {
            throw new IllegalStateException("Miles can only be credited for CONFIRMED or COMPLETED bookings");
        }

        FrequentFlyer member = findMemberForBooking(booking);

        if (member.getMemberStatus() == MemberStatus.INACTIVE) {
            throw new IllegalStateException("Cannot credit miles to an inactive account");
        }

        // Updated logic: Use actual distance_miles from flights table instead of the fare cost
        int milesToAward = 0;
        if (booking.getFlight() != null && booking.getFlight().getDistanceMiles() != null) {
            milesToAward = (int) Math.floor(booking.getFlight().getDistanceMiles());
        } else {
            // Safe fallback to calculation rule if relationship is empty
            milesToAward = (int) Math.floor(booking.getFare());
        }

        member.setMilesBalance(safeBalance(member) + milesToAward);
        upgradeTier(member);

        return repository.save(member);
    }

    // ------------------------------------------------------------------
    // creditMiles - manual override
    // ------------------------------------------------------------------
    @Transactional
    public FrequentFlyer creditMiles(Integer memberId, int milesToCredit) {
        FrequentFlyer member = repository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found"));

        if (member.getMemberStatus() == MemberStatus.INACTIVE) {
            throw new IllegalStateException("Cannot credit miles to an inactive account");
        }

        member.setMilesBalance(safeBalance(member) + milesToCredit);
        upgradeTier(member);

        return repository.save(member);
    }

    // ------------------------------------------------------------------
    // redeemMiles
    // ------------------------------------------------------------------
    @Transactional
    public FrequentFlyer redeemMiles(Integer memberId, int milesToRedeem) {
        FrequentFlyer member = repository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found"));

        if (safeBalance(member) < milesToRedeem) {
            throw new IllegalArgumentException("Insufficient miles balance");
        }

        member.setMilesBalance(safeBalance(member) - milesToRedeem);
        return repository.save(member);
    }

    private void upgradeTier(FrequentFlyer member) {
        int currentMiles = safeBalance(member);
        if (currentMiles >= PLATINUM_THRESHOLD) {
            member.setMembershipTier(MembershipTier.PLATINUM);
        } else if (currentMiles >= GOLD_THRESHOLD) {
            member.setMembershipTier(MembershipTier.GOLD);
        } else {
            member.setMembershipTier(MembershipTier.SILVER);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    private FrequentFlyer findMemberForBooking(Booking booking) {
        List<Passenger> passengers = booking.getPassengerDetails();
        if (passengers != null && !passengers.isEmpty()) {
            for (Passenger passenger : passengers) {
                String name = passenger.getFullName();
                if (name != null && !name.isBlank()) {
                    Optional<FrequentFlyer> match = repository.findByMemberNameIgnoreCase(name.trim());
                    if (match.isPresent()) {
                        return match.get();
                    }
                }
            }

            // Guarded: Make sure we check the DB again before executing a new insertion row
            Passenger primaryPassenger = passengers.get(0);
            String primaryName = primaryPassenger.getFullName();
            if (primaryName != null && !primaryName.isBlank()) {
                String cleanPrimaryName = primaryName.trim();
                return repository.findByMemberNameIgnoreCase(cleanPrimaryName)
                        .orElseGet(() -> createNewFrequentFlyerRow(cleanPrimaryName));
            }
        }

        // Safe automatic check-and-create fallback for text string contexts
        String fallbackName = ("Passenger PNR " + booking.getPnr()).trim();
        return repository.findByMemberNameIgnoreCase(fallbackName)
                .orElseGet(() -> createNewFrequentFlyerRow(fallbackName));
    }

    private int safeBalance(FrequentFlyer member) {
        return member.getMilesBalance() != null ? member.getMilesBalance() : 0;
    }

    public FrequentFlyer getMemberById(Integer memberId) {
        return repository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member ID #" + memberId + " not found."));
    }

    public List<FrequentFlyer> getAllMembers() {
        return repository.findAll();
    }
}