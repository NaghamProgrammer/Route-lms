package com.route.lms.auth.service;

import com.route.lms.config.AppProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginAttemptService {

    // email -> timestamps of recent failures (immutable lists, replaced atomically)
    private final ConcurrentHashMap<String, List<Instant>> failures = new ConcurrentHashMap<>();
    private final int maxFailedAttempts;
    private final Duration window;

    public LoginAttemptService(AppProperties props) {
        this.maxFailedAttempts = props.login().maxFailedAttempts();
        this.window = Duration.ofMinutes(props.login().lockoutMinutes());
    }

    public boolean isBlocked(String email) {
        return recent(failures.get(key(email))).size() >= maxFailedAttempts;
    }

    public void recordFailure(String email) {
        // compute() is atomic per key, so concurrent failures are never lost
        failures.compute(key(email), (k, old) -> {
            List<Instant> list = new ArrayList<>(recent(old));
            list.add(Instant.now());
            return List.copyOf(list);
        });
    }

    public void reset(String email) {
        failures.remove(key(email));
    }

    private List<Instant> recent(List<Instant> list) {
        if (list == null) {
            return List.of();
        }
        Instant cutoff = Instant.now().minus(window);
        return list.stream().filter(t -> t.isAfter(cutoff)).toList();
    }

    private String key(String email) {
        return email.trim().toLowerCase();
    }
}