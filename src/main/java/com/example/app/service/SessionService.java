package com.example.app.service;

import com.example.app.domain.User;
import com.example.app.domain.UserSession;
import com.example.app.repository.UserSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final UserSessionRepository userSessionRepository;

    @Value("${app.session.timeout-seconds:10}")
    private long sessionTimeoutSeconds;

    @Transactional
    public UserSession createSession(User user, String deviceName, String appVersion) {
        // Deactivate previous active sessions for this user
        userSessionRepository.deactivateAllUserSessions(user);

        String sessionId = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();

        UserSession session = UserSession.builder()
                .user(user)
                .sessionId(sessionId)
                .loginTime(now)
                .expiryTime(now.plusSeconds(sessionTimeoutSeconds))
                .active(true)
                .deviceName(deviceName)
                .appVersion(appVersion)
                .build();

        return userSessionRepository.save(session);
    }

    @Transactional
    public Optional<UserSession> validateSession(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            return Optional.empty();
        }

        Optional<UserSession> session = userSessionRepository.findBySessionIdAndActiveTrue(sessionId);
        if (session.isEmpty()) return Optional.empty();

        UserSession current = session.get();
        if (!current.isValid()) {
            current.setActive(false);
            userSessionRepository.save(current);
            return Optional.empty();
        }

        // Sliding inactivity timeout: every valid request grants another 10 seconds.
        current.setExpiryTime(LocalDateTime.now().plusSeconds(sessionTimeoutSeconds));
        userSessionRepository.save(current);
        return Optional.of(current);
    }

    @Transactional
    public void invalidateSession(String sessionId) {
        userSessionRepository.findBySessionId(sessionId).ifPresent(session -> {
            session.setActive(false);
            userSessionRepository.save(session);
        });
    }
}
