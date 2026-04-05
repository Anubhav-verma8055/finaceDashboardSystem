package com.example.financedashboard.features.records.service;

import com.example.financedashboard.common.config.CacheConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.financedashboard.common.exception.ResourceNotFoundException;
import com.example.financedashboard.common.exception.InvalidBusinessRuleException;
import com.example.financedashboard.common.model.FinancialRecordType;
import com.example.financedashboard.common.security.SecurityUtils;
import com.example.financedashboard.event.CacheInvalidationEvent;
import com.example.financedashboard.features.records.domain.FinancialRecord;
import com.example.financedashboard.features.records.dto.FinancialRecordRequests.*;
import com.example.financedashboard.features.records.repository.FinancialRecordRepository;
import org.javamoney.moneta.Money;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.money.Monetary;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FinancialRecordService {

    private static final Logger log = LoggerFactory.getLogger(FinancialRecordService.class);

    private final FinancialRecordRepository recordRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final IdempotencyService idempotencyService;

    public FinancialRecordService(FinancialRecordRepository recordRepository,
                                  ApplicationEventPublisher eventPublisher,
                                  IdempotencyService idempotencyService) {
        this.recordRepository = recordRepository;
        this.eventPublisher = eventPublisher;
        this.idempotencyService = idempotencyService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public FinancialRecordResponse create(CreateFinancialRecordRequest request, String idempotencyKey) {
        String fingerprint = fingerprint(request.amount(), request.currencyCode(), request.type(), request.category(), request.transactionDate(), request.notes());
        log.info("Create record requested with idempotencyKeyPresent={} category={} currency={}", idempotencyKey != null && !idempotencyKey.isBlank(), request.category(), request.currencyCode());
        return idempotencyService.execute(idempotencyKey, fingerprint, () -> createInternal(request));
    }

    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.RECORD_CACHE, key = "#id")
    public FinancialRecordResponse getById(UUID id) {
        log.debug("Loading record {}", id);
        return toResponse(findActiveRecord(id));
    }

    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @Transactional(readOnly = true)
    public Slice<FinancialRecordResponse> search(FinancialRecordFilter filter, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "transactionDate", "createdAt"));
        Specification<FinancialRecord> specification = FinancialRecordSpecifications.withFilters(
                filter.fromDate(), filter.toDate(), filter.category(), filter.type(), filter.currencyCode(), filter.minAmount(), filter.maxAmount());
        log.debug("Searching records page={} size={} filter={}", page, size, filter);
        Page<FinancialRecord> result = recordRepository.findAll(specification, pageable);
        return new SliceImpl<>(result.map(this::toResponse).getContent(), pageable, result.hasNext());
    }

    @PreAuthorize("hasRole('ADMIN')")
    public FinancialRecordResponse update(UUID id, UpdateFinancialRecordRequest request) {
        FinancialRecord record = findActiveRecord(id);
        applyRequest(record, request.amount(), request.currencyCode(), request.type(), request.category(), request.transactionDate(), request.notes());
        FinancialRecord saved = recordRepository.save(record);
        log.info("Updated record {}", id);
        publishRecordMutation(true);
        return toResponse(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void delete(UUID id) {
        FinancialRecord record = findActiveRecord(id);
        record.setDeleted(true);
        record.setDeletedAt(Instant.now());
        record.setDeletedByEmail(SecurityUtils.currentEmail());
        recordRepository.save(record);
        log.info("Soft deleted record {}", id);
        publishRecordMutation(true);
    }

    @Transactional(readOnly = true)
    public FinancialRecord findActiveRecord(UUID id) {
        return recordRepository.findOne(Specification.where(FinancialRecordSpecifications.byId(id)).and(FinancialRecordSpecifications.notDeleted()))
                .orElseThrow(() -> new ResourceNotFoundException("Financial record not found: " + id));
    }

    private FinancialRecordResponse createInternal(CreateFinancialRecordRequest request) {
        FinancialRecord record = new FinancialRecord();
        applyRequest(record, request.amount(), request.currencyCode(), request.type(), request.category(), request.transactionDate(), request.notes());
        record.setCreatedByEmail(SecurityUtils.currentEmail());
        FinancialRecord saved = recordRepository.save(record);
        log.info("Created record {}", saved.getId());
        publishRecordMutation(true);
        return toResponse(saved);
    }

    private void applyRequest(FinancialRecord record,
                              BigDecimal amount,
                              String currencyCode,
                              FinancialRecordType type,
                              String category,
                              java.time.LocalDate transactionDate,
                              String notes) {
        try {
            var currency = Monetary.getCurrency(currencyCode.trim().toUpperCase());
            var money = Money.of(amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.HALF_UP), currency);
            record.setAmount(money.getNumber().numberValueExact(BigDecimal.class));
            record.setCurrencyCode(money.getCurrency().getCurrencyCode());
        } catch (Exception ex) {
            throw new InvalidBusinessRuleException("Unsupported currency code: " + currencyCode);
        }
        record.setType(type);
        record.setCategory(category.trim());
        record.setTransactionDate(transactionDate);
        record.setNotes(notes == null ? null : notes.trim());
    }

    private FinancialRecordResponse toResponse(FinancialRecord record) {
        return new FinancialRecordResponse(
                record.getId(),
                record.getAmount(),
                record.getCurrencyCode(),
                record.getType(),
                record.getCategory(),
                record.getTransactionDate(),
                record.getNotes(),
                record.getCreatedByEmail(),
                record.isDeleted(),
                record.getCreatedAt() == null ? null : record.getCreatedAt().toString(),
                record.getUpdatedAt() == null ? null : record.getUpdatedAt().toString()
        );
    }

    private void publishRecordMutation(boolean warmDashboard) {
        eventPublisher.publishEvent(new CacheInvalidationEvent(java.util.Set.of(CacheConfig.RECORD_CACHE, CacheConfig.DASHBOARD_CACHE), warmDashboard));
    }

    private String fingerprint(BigDecimal amount, String currencyCode, FinancialRecordType type, String category, java.time.LocalDate transactionDate, String notes) {
        return String.join("|",
                amount.toPlainString(),
                currencyCode.trim().toUpperCase(),
                type.name(),
                category.trim().toLowerCase(),
                transactionDate.toString(),
                notes == null ? "" : notes.trim());
    }

    /*New methods
    * */
    // =========================================================
    // 1. USER-WISE RECORDS
    // =========================================================
    public Slice<FinancialRecordResponse> getByUser(String email, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "transactionDate"));

        Slice<FinancialRecord> records =
                recordRepository.findByCreatedByEmailAndDeletedFalse(email, pageable);

        return records.map(this::mapToResponse);
    }

    // =========================================================
    // 2. MONTHLY SUMMARY
    // =========================================================
    public List<MonthlySummaryResponse> getMonthlySummary(String currencyCode, int year) {

        return recordRepository.getMonthlySummary(currencyCode, year)
                .stream()
                .map(row -> new MonthlySummaryResponse(
                        ((Number) row[0]).intValue(),                 // month
                        (BigDecimal) row[1],                          // income
                        (BigDecimal) row[2]                           // expense
                ))
                .toList();
    }

    // =========================================================
    // 3. WEEKLY SUMMARY
    // =========================================================
    public List<WeeklySummaryResponse> getWeeklySummary(String currencyCode, int year, int month) {

        return recordRepository.getWeeklySummary(currencyCode, year, month)
                .stream()
                .map(row -> new WeeklySummaryResponse(
                        ((Number) row[0]).intValue(),                 // week
                        (BigDecimal) row[1]                           // total expense
                ))
                .toList();
    }

    // =========================================================
    // 4. USER SUMMARY (AGGREGATED)
    // =========================================================
    public List<UserSpendingSummaryResponse> getUserSummary(String currencyCode) {

        return recordRepository.getUserSummary(currencyCode)
                .stream()
                .map(row -> new UserSpendingSummaryResponse(
                        (String) row[0],                              // email
                        (BigDecimal) row[1]                           // total expense
                ))
                .toList();
    }

    // =========================================================
    // 5. CURRENT USER RECORDS
    // =========================================================
    public Slice<FinancialRecordResponse> getMyRecords(int page, int size) {
        String email = SecurityUtils.currentEmail();
        return getByUser(email, page, size);
    }

    // =========================================================
    // COMMON MAPPER
    // =========================================================
    private FinancialRecordResponse mapToResponse(FinancialRecord record) {
        return new FinancialRecordResponse(
                record.getId(),
                record.getAmount(),
                record.getCurrencyCode(),
                record.getType(),
                record.getCategory(),
                record.getTransactionDate(),
                record.getNotes(),
                record.getCreatedByEmail(),
                record.isDeleted(),
                record.getCreatedAt() == null ? null : record.getCreatedAt().toString(),
                record.getUpdatedAt() == null ? null : record.getUpdatedAt().toString()
        );
    }
}
