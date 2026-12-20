package com.movie.shared.security;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class LoginLimiter {
    private static final int LIMIT = 20;
    private static final DefaultRedisScript<Long> COUNT =
            new DefaultRedisScript<>(
                    """
                    local count = redis.call('INCR', KEYS[1])
                    if count == 1 then redis.call('EXPIRE', KEYS[1], 60) end
                    return count
                    """,
                    Long.class);
    private final StringRedisTemplate redis;
    private final ConcurrentHashMap<String, Integer> attempts = new ConcurrentHashMap<>();

    public boolean allowed(String address) {
        int local = attempts.merge(address, 1, Integer::sum);
        if (local > LIMIT) return false;
        try {
            Long total = redis.execute(COUNT, List.of("shadowmovies:login:" + address));
            return total != null && total <= LIMIT;
        } catch (DataAccessException unavailable) {
            return local <= LIMIT;
        }
    }

    @Scheduled(fixedRate = 60000)
    void clearLocalWindow() {
        attempts.clear();
    }
}
