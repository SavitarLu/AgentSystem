package com.codebuddy.demo.repository;

import com.codebuddy.demo.model.BabyProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BabyProfileRepository extends JpaRepository<BabyProfile, Long> {
}
