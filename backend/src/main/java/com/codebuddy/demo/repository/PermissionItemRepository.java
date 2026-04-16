package com.codebuddy.demo.repository;

import com.codebuddy.demo.model.PermissionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PermissionItemRepository extends JpaRepository<PermissionItem, Long> {

    List<PermissionItem> findAllByOrderByModuleAscNameAsc();

    Optional<PermissionItem> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
}
