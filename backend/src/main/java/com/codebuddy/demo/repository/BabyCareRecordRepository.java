package com.codebuddy.demo.repository;

import com.codebuddy.demo.model.BabyCareRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BabyCareRecordRepository extends JpaRepository<BabyCareRecord, Long>, JpaSpecificationExecutor<BabyCareRecord> {
}
