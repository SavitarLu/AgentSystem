package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.LoginRequest;
import com.codebuddy.demo.exception.InvalidCredentialsException;
import com.codebuddy.demo.exception.UnauthorizedException;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserAccount authenticate(LoginRequest request) {
        UserAccount user = userAccountRepository.findByUsername(request.username())
                .orElseThrow(() -> new InvalidCredentialsException("用户名或密码错误"));

        if (passwordEncoder.matches(request.password(), user.getPassword())) {
            return user;
        }

        if (request.password().equals(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.password()));
            return userAccountRepository.save(user);
        }

        throw new InvalidCredentialsException("用户名或密码错误");
    }

    public UserAccount getUserByUsername(String username) {
        return userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("登录已失效，请重新登录"));
    }
}
