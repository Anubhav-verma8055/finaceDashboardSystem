package com.example.financedashboard.common.bootstrap;

import com.example.financedashboard.common.model.FinancialRecordType;
import com.example.financedashboard.common.model.UserRole;
import com.example.financedashboard.common.model.UserStatus;
import com.example.financedashboard.features.records.domain.FinancialRecord;
import com.example.financedashboard.features.records.repository.FinancialRecordRepository;
import com.example.financedashboard.features.users.domain.SystemUser;
import com.example.financedashboard.features.users.repository.SystemUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SystemUserRepository userRepository;
    private final FinancialRecordRepository recordRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SystemUserRepository userRepository, FinancialRecordRepository recordRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.recordRepository = recordRepository;
        this.passwordEncoder = passwordEncoder;
    }

   // @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void run(String ...args ) /*throws InterruptedException*/{
        //Thread.sleep(1000);
        if (userRepository.count() > 0) {
            log.info("Seed data skipped because the user table already contains records");
            return;
        }

        log.info("Seeding initial users and financial records");
        SystemUser admin = saveUser("Aarav Mehta", "admin@example.com", "Admin@123", UserStatus.ACTIVE, Set.of(UserRole.ADMIN));
        SystemUser analyst = saveUser("Isha Singh", "analyst@example.com", "Analyst@123", UserStatus.ACTIVE, Set.of(UserRole.ANALYST));
        SystemUser viewer = saveUser("Rohit Kumar", "viewer@example.com", "Viewer@123", UserStatus.ACTIVE, Set.of(UserRole.VIEWER));
        saveUser("Inactive User", "inactive@example.com", "Viewer@123", UserStatus.INACTIVE, Set.of(UserRole.VIEWER));

        recordRepository.save(record(admin.getEmail(), new BigDecimal("120000.00"), "INR", FinancialRecordType.INCOME, "Salary", LocalDate.now().minusDays(3), "Monthly salary credit"));
        recordRepository.save(record(admin.getEmail(), new BigDecimal("8500.00"), "INR", FinancialRecordType.EXPENSE, "Rent", LocalDate.now().minusDays(2), "Office rent"));
        recordRepository.save(record(admin.getEmail(), new BigDecimal("3500.00"), "INR", FinancialRecordType.EXPENSE, "Food", LocalDate.now().minusDays(1), "Team lunch"));
        recordRepository.save(record(admin.getEmail(), new BigDecimal("25000.00"), "INR", FinancialRecordType.INCOME, "Freelance", LocalDate.now().minusWeeks(2), "Consulting income"));
        recordRepository.save(record(admin.getEmail(), new BigDecimal("9600.00"), "INR", FinancialRecordType.EXPENSE, "Utilities", LocalDate.now().minusMonths(1), "Electricity and internet"));
        recordRepository.save(record(admin.getEmail(), new BigDecimal("14500.00"), "INR", FinancialRecordType.INCOME, "Investment", LocalDate.now().minusMonths(1).plusDays(4), "Dividend payout"));
        recordRepository.save(record(admin.getEmail(), new BigDecimal("1200.50"), "USD", FinancialRecordType.EXPENSE, "Travel", LocalDate.now().minusDays(5), "Conference ticket"));
        log.info("Seed data inserted successfully");
    }

    private SystemUser saveUser(String fullName, String email, String rawPassword, UserStatus status, Set<UserRole> roles) {
        SystemUser user = new SystemUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setStatus(status);
        user.setRoles(new LinkedHashSet<>(roles));
        return userRepository.save(user);
    }

    private FinancialRecord record(String createdByEmail,
                                   BigDecimal amount,
                                   String currencyCode,
                                   FinancialRecordType type,
                                   String category,
                                   LocalDate date,
                                   String notes) {
        FinancialRecord record = new FinancialRecord();
        record.setCreatedByEmail(createdByEmail);
        record.setAmount(amount);
        record.setCurrencyCode(currencyCode);
        record.setType(type);
        record.setCategory(category);
        record.setTransactionDate(date);
        record.setNotes(notes);
        return record;
    }
}
