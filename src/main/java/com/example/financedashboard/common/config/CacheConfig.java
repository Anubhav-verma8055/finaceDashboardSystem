package com.example.financedashboard.common.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String ACTIVE_USER_CACHE = "activeUserByEmail";
    public static final String RECORD_CACHE = "recordById";
    public static final String DASHBOARD_CACHE = "dashboardSummary";
    public static final String IDEMPOTENCY_CACHE = "idempotencyResponses";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.setAllowNullValues(false);
        manager.registerCustomCache(ACTIVE_USER_CACHE, caffeineCache(Duration.ofMinutes(5), 2000));
        manager.registerCustomCache(RECORD_CACHE, caffeineCache(Duration.ofMinutes(5), 2000));
        manager.registerCustomCache(DASHBOARD_CACHE, caffeineCache(Duration.ofMinutes(5), 1000));
        manager.registerCustomCache(IDEMPOTENCY_CACHE, caffeineCache(Duration.ofHours(24), 5000));
        return manager;
    }

    private Cache<Object, Object> caffeineCache(Duration ttl, long maxSize) {
        return Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .build();
    }
}
