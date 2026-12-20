package com.movie.features.masterdata.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.config.PublicCacheProperties;
import com.movie.features.masterdata.repository.CacheRevisionRepository;
import com.movie.features.masterdata.service.PublicCache;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.function.Supplier;

@Service
public class PublicCacheImpl implements PublicCache {
    private static final long RETRY_DELAY_MILLIS = 3000;

    private final CacheRevisionRepository revisions;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;
    private volatile long retryAfter;

    public PublicCacheImpl(
            CacheRevisionRepository revisions,
            StringRedisTemplate redis,
            ObjectMapper mapper,
            PublicCacheProperties properties) {
        this.revisions = revisions;
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = Duration.ofSeconds(properties.ttlSeconds());
    }

    public <T> T read(String name, TypeReference<T> type, Supplier<T> loader) {
        if (ttl.isNegative() || ttl.isZero() || System.currentTimeMillis() < retryAfter)
            return loader.get();
        var revision = revisions.revision();
        String key = "shadowmovies:v2:" + revision + ":" + name;
        try {
            String value = redis.opsForValue().get(key);
            if (value != null) return mapper.readValue(value, type);
        } catch (Exception unavailable) {
            retryAfter = System.currentTimeMillis() + RETRY_DELAY_MILLIS;
            return loader.get();
        }
        T result = loader.get();
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(result), ttl);
        } catch (RuntimeException
                | com.fasterxml.jackson.core.JsonProcessingException unavailable) {
            retryAfter = System.currentTimeMillis() + RETRY_DELAY_MILLIS;
        }
        return result;
    }
}
