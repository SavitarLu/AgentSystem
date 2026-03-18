package com.codebuddy.demo.repository;

import com.codebuddy.demo.model.SystemSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, Long> {

    List<SystemSetting> findAllByOrderByCategoryAscIdAsc();

    Optional<SystemSetting> findBySettingKey(String settingKey);
}
