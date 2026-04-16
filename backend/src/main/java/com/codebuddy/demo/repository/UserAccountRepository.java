package com.codebuddy.demo.repository;

import com.codebuddy.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByUsername(String username);

    Optional<UserAccount> findByWechatOpenId(String wechatOpenId);

    boolean existsByUsername(String username);

    boolean existsByWechatOpenId(String wechatOpenId);
}
