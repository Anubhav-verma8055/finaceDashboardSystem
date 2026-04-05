package com.example.financedashboard.features.records.domain;

import com.example.financedashboard.common.model.FinancialRecordType;
import jakarta.persistence.*;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Audited
//@AuditTable(value = "financial_records_aud")
@Table(name = "financial_records",
        indexes = {
                @Index(name = "idx_financial_records_date", columnList = "transaction_date"),
                @Index(name = "idx_financial_records_category", columnList = "category"),
                @Index(name = "idx_financial_records_type", columnList = "type"),
                @Index(name = "idx_financial_records_currency", columnList = "currency_code"),
                @Index(name = "idx_financial_records_deleted", columnList = "deleted")
        })
public class FinancialRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currencyCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FinancialRecordType type;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false)
    private LocalDate transactionDate;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false, length = 150)
    private String createdByEmail;

    @Column(nullable = false)
    private boolean deleted = false;

    private Instant deletedAt;

    @Column(length = 150)
    private String deletedByEmail;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        currencyCode = currencyCode == null ? null : currencyCode.trim().toUpperCase();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
        currencyCode = currencyCode == null ? null : currencyCode.trim().toUpperCase();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public FinancialRecordType getType() { return type; }
    public void setType(FinancialRecordType type) { this.type = type; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public LocalDate getTransactionDate() { return transactionDate; }
    public void setTransactionDate(LocalDate transactionDate) { this.transactionDate = transactionDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getCreatedByEmail() { return createdByEmail; }
    public void setCreatedByEmail(String createdByEmail) { this.createdByEmail = createdByEmail; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
    public String getDeletedByEmail() { return deletedByEmail; }
    public void setDeletedByEmail(String deletedByEmail) { this.deletedByEmail = deletedByEmail; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
