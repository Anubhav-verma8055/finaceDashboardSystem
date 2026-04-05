package com.example.financedashboard.features.records.service;

import com.example.financedashboard.common.config.CacheConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.financedashboard.common.exception.InvalidBusinessRuleException;
import com.example.financedashboard.features.records.dto.FinancialRecordRequests.FinancialRecordResponse;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Service
public class IdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyService.class);

    public record IdempotencyEntry(String fingerprint, FinancialRecordResponse response) { }

    private final CacheManager cacheManager;
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public IdempotencyService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    public FinancialRecordResponse execute(String key, String fingerprint, Supplier<FinancialRecordResponse> supplier) {
        if (key == null || key.isBlank()) {
            return supplier.get();
        }

        ReentrantLock lock = locks.computeIfAbsent(key, ignored -> new ReentrantLock());
        lock.lock();
        Cache cache = cacheManager.getCache(CacheConfig.IDEMPOTENCY_CACHE);
        try {
            if (cache == null) {
                try {
                    return supplier.get();
                } finally {
                    lock.unlock();
                }
            }

            IdempotencyEntry existing = cache.get(key, IdempotencyEntry.class);
            if (existing != null) {
                try {
                    if (!Objects.equals(existing.fingerprint(), fingerprint)) {
                        log.warn("Idempotency key reused with a different request body: key={}", key);
                        throw new InvalidBusinessRuleException("Idempotency-Key was reused with a different request body");
                    }
                    log.info("Idempotency cache hit for key={}", key);
                    return existing.response();
                } finally {
                    lock.unlock();
                }
            }

            log.debug("Idempotency cache miss for key={}", key);
            FinancialRecordResponse response = supplier.get();
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                AtomicReference<FinancialRecordResponse> responseRef = new AtomicReference<>(response);
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        cache.put(key, new IdempotencyEntry(fingerprint, responseRef.get()));
                    }

                    @Override
                    public void afterCompletion(int status) {
                        lock.unlock();
                    }
                });
            } else {
                cache.put(key, new IdempotencyEntry(fingerprint, response));
                lock.unlock();
            }
            return response;
        } catch (RuntimeException ex) {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
            throw ex;
        }
    }
}
