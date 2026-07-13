package com.genc.arfoms1.repository;

import com.genc.arfoms1.model.FrequentFlyer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FrequentFlyerRepository extends JpaRepository<FrequentFlyer, Integer> {

    // Used by the loyalty engine to match a booking's passenger name to an enrolled member.
    Optional<FrequentFlyer> findByMemberNameIgnoreCase(String memberName);
}