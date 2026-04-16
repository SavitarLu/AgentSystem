package com.codebuddy.demo.repository;

import com.codebuddy.demo.model.UserGroup;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserGroupRepository extends JpaRepository<UserGroup, Long> {

    @EntityGraph(attributePaths = {"users", "permissions"})
    List<UserGroup> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "permissions")
    List<UserGroup> findDistinctByUsers_IdOrderByIdAsc(Long userId);

    boolean existsByCode(String code);

    boolean existsByName(String name);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean existsByNameAndIdNot(String name, Long id);

    @EntityGraph(attributePaths = {"users", "permissions"})
    Optional<UserGroup> findByCode(String code);
}
