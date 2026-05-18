package com.weather.manor.service;

import com.weather.manor.common.BusinessException;
import com.weather.manor.domain.UserAccount;
import com.weather.manor.domain.UserRole;
import com.weather.manor.dto.AuthDtos.LoginRequest;
import com.weather.manor.dto.AuthDtos.LoginResponse;
import com.weather.manor.dto.AuthDtos.RegisterRequest;
import com.weather.manor.repository.UserAccountRepository;
import com.weather.manor.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        if (userAccountRepository.existsByUsername(request.username())) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }
        UserAccount account = new UserAccount();
        account.setUsername(request.username());
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        account.setEmail(request.email());
        account.setDisplayName(request.username());
        account.setRole(UserRole.USER);
        userAccountRepository.save(account);
        return toLoginResponse(account);
    }

    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        UserAccount account = userAccountRepository.findByUsername(request.username())
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        return toLoginResponse(account);
    }

    private LoginResponse toLoginResponse(UserAccount account) {
        return new LoginResponse(
                jwtService.generateToken(account.getUsername()),
                account.getUsername(),
                account.getDisplayName(),
                account.getAvatarUrl(),
                account.getRole().name()
        );
    }
}
