package com.movie.features.catalog.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PublicCache {
    private final JdbcTemplate db;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;
    private volatile long retryAfter;

    public PublicCache(JdbcTemplate db, StringRedisTemplate redis, ObjectMapper mapper,
                       @Value("${CACHE_TTL_SECONDS:90}") long seconds) {
        this.db = db;
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = Duration.ofSeconds(seconds);
    }

    public <T> T read(String name, TypeReference<T> type, Supplier<T> loader) {
        if (ttl.isNegative() || ttl.isZero() || System.currentTimeMillis() < retryAfter)
            return loader.get();
        String revision = db.queryForObject("SELECT revision::text FROM public_cache_revision", String.class);
        String key = "shadowmovies:v2:" + revision + ":" + name;
        try {
            String value = redis.opsForValue().get(key);
            if (value != null) return mapper.readValue(value, type);
        } catch (Exception unavailable) {
            retryAfter = System.currentTimeMillis() + 3000;
            return loader.get();
        }
        T result = loader.get();
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(result), ttl);
        } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException unavailable) {
            retryAfter = System.currentTimeMillis() + 3000;
        }
        return result;
    }
}
