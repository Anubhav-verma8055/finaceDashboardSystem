package com.example.financedashboard.listener;

import com.example.financedashboard.event.CacheInvalidationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.financedashboard.features.analytics.service.DashboardWarmupService;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

@Component
public class CacheInvalidationListener {

    private static final Logger log = LoggerFactory.getLogger(CacheInvalidationListener.class);

    private final CacheManager cacheManager;
    private final DashboardWarmupService warmupService;
    private final String defaultCurrency;

    public CacheInvalidationListener(CacheManager cacheManager,
                                     DashboardWarmupService warmupService,
                                     @Value("${app.default-currency:INR}") String defaultCurrency) {
        this.cacheManager = cacheManager;
        this.warmupService = warmupService;
        this.defaultCurrency = defaultCurrency;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCacheInvalidation(CacheInvalidationEvent event) {
        log.info("Processing cache invalidation for caches={} warmDashboardSummary={}", event.cacheNames(), event.warmDashboardSummary());
        event.cacheNames().forEach(this::clearCache);
        if (event.warmDashboardSummary()) {
            log.info("Triggering async dashboard warm-up for default currency {}", defaultCurrency);
            warmupService.warmDefaultSummary(defaultCurrency);
        }
    }

    private void clearCache(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
            log.debug("Cleared cache {}", cacheName);
        } else {
            log.warn("Cache {} not found while invalidating", cacheName);
        }
    }
}
