package com.example.financedashboard.features.records.repository;

import com.example.financedashboard.features.records.domain.FinancialRecord;
import com.example.financedashboard.features.records.repository.projection.CategoryTotalProjection;
import com.example.financedashboard.features.records.repository.projection.MonthlyTrendProjection;
import com.example.financedashboard.features.records.repository.projection.RecentActivityProjection;
import com.example.financedashboard.features.records.repository.projection.SummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface FinancialRecordRepository extends JpaRepository<FinancialRecord, UUID>, JpaSpecificationExecutor<FinancialRecord> {

    @Query(value = """
            select
              coalesce(sum(case when type = 'INCOME' then amount else 0 end), 0) as totalIncome,
              coalesce(sum(case when type = 'EXPENSE' then amount else 0 end), 0) as totalExpense
            from financial_records
            where deleted = false
              and (:currencyCode is null or currency_code = :currencyCode)
              and (:fromDate is null or transaction_date >= :fromDate)
              and (:toDate is null or transaction_date <= :toDate)
              and (:category is null or lower(category) = lower(:category))
              and (:type is null or type = :type)
              and (:minAmount is null or amount >= :minAmount)
              and (:maxAmount is null or amount <= :maxAmount)
            """, nativeQuery = true)
    SummaryProjection aggregateSummary(@Param("currencyCode") String currencyCode,
                                      @Param("fromDate") LocalDate fromDate,
                                      @Param("toDate") LocalDate toDate,
                                      @Param("category") String category,
                                      @Param("type") String type,
                                      @Param("minAmount") java.math.BigDecimal minAmount,
                                      @Param("maxAmount") java.math.BigDecimal maxAmount);

    @Query(value = """
            select category as category, coalesce(sum(amount), 0) as totalAmount
            from financial_records
            where deleted = false
              and (:currencyCode is null or currency_code = :currencyCode)
              and (:fromDate is null or transaction_date >= :fromDate)
              and (:toDate is null or transaction_date <= :toDate)
              and (:category is null or lower(category) = lower(:category))
              and (:type is null or type = :type)
              and (:minAmount is null or amount >= :minAmount)
              and (:maxAmount is null or amount <= :maxAmount)
            group by category
            order by totalAmount desc, category asc
            """, nativeQuery = true)
    List<CategoryTotalProjection> categoryTotals(@Param("currencyCode") String currencyCode,
                                                 @Param("fromDate") LocalDate fromDate,
                                                 @Param("toDate") LocalDate toDate,
                                                 @Param("category") String category,
                                                 @Param("type") String type,
                                                 @Param("minAmount") java.math.BigDecimal minAmount,
                                                 @Param("maxAmount") java.math.BigDecimal maxAmount);

/*    @Query(value = """
            select year(transaction_date) as year, month(transaction_date) as month,
                   coalesce(sum(case when type = 'INCOME' then amount else 0 end), 0) as income,
                   coalesce(sum(case when type = 'EXPENSE' then amount else 0 end), 0) as expense
            from financial_records
            where deleted = false
              and (:currencyCode is null or currency_code = :currencyCode)
              and (:fromDate is null or transaction_date >= :fromDate)
              and (:toDate is null or transaction_date <= :toDate)
              and (:category is null or lower(category) = lower(:category))
              and (:type is null or type = :type)
              and (:minAmount is null or amount >= :minAmount)
              and (:maxAmount is null or amount <= :maxAmount)
            group by year(transaction_date), month(transaction_date)
            order by year asc, month asc
            """, nativeQuery = true)
    List<MonthlyTrendProjection> monthlyTrends(@Param("currencyCode") String currencyCode,
                                               @Param("fromDate") LocalDate fromDate,
                                               @Param("toDate") LocalDate toDate,
                                               @Param("category") String category,
                                               @Param("type") String type,
                                               @Param("minAmount") java.math.BigDecimal minAmount,
                                               @Param("maxAmount") java.math.BigDecimal maxAmount);*/

    @Query(value = """
        select extract(year from transaction_date) as reportYear,
               extract(month from transaction_date) as reportMonth,
               coalesce(sum(case when type = 'INCOME' then amount else 0 end), 0) as income,
               coalesce(sum(case when type = 'EXPENSE' then amount else 0 end), 0) as expense
        from financial_records
        where deleted = false
          and (:currencyCode is null or currency_code = :currencyCode)
          and (:fromDate is null or transaction_date >= :fromDate)
          and (:toDate is null or transaction_date <= :toDate)
          and (:category is null or lower(category) = lower(:category))
          and (:type is null or type = :type)
          and (:minAmount is null or amount >= :minAmount)
          and (:maxAmount is null or amount <= :maxAmount)
        group by extract(year from transaction_date), extract(month from transaction_date)
        order by reportYear asc, reportMonth asc
        """, nativeQuery = true)
    List<MonthlyTrendProjection> monthlyTrends(@Param("currencyCode") String currencyCode,
                                               @Param("fromDate") LocalDate fromDate,
                                               @Param("toDate") LocalDate toDate,
                                               @Param("category") String category,
                                               @Param("type") String type,
                                               @Param("minAmount") java.math.BigDecimal minAmount,
                                               @Param("maxAmount") java.math.BigDecimal maxAmount);

    @Query(value = """
            select id as id, type as type, amount as amount, category as category, transaction_date as transactionDate,
                   notes as notes, created_at as createdAt
            from financial_records
            where deleted = false
              and (:currencyCode is null or currency_code = :currencyCode)
              and (:fromDate is null or transaction_date >= :fromDate)
              and (:toDate is null or transaction_date <= :toDate)
              and (:category is null or lower(category) = lower(:category))
              and (:type is null or type = :type)
              and (:minAmount is null or amount >= :minAmount)
              and (:maxAmount is null or amount <= :maxAmount)
            order by transaction_date desc, created_at desc
            limit 5
            """, nativeQuery = true)
    List<RecentActivityProjection> recentActivity(@Param("currencyCode") String currencyCode,
                                                  @Param("fromDate") LocalDate fromDate,
                                                  @Param("toDate") LocalDate toDate,
                                                  @Param("category") String category,
                                                  @Param("type") String type,
                                                  @Param("minAmount") java.math.BigDecimal minAmount,
                                                  @Param("maxAmount") java.math.BigDecimal maxAmount);

    //Weekly summary Query
    @Query(value = """
    SELECT 
        WEEK(transaction_date) as week,
        SUM(amount) as totalExpense
    FROM financial_records
    WHERE currency_code = :currencyCode
      AND YEAR(transaction_date) = :year
      AND MONTH(transaction_date) = :month
      AND type = 'EXPENSE'
      AND deleted = false
    GROUP BY WEEK(transaction_date)
    ORDER BY week
""", nativeQuery = true)
    List<Object[]> getWeeklySummary(String currencyCode, int year, int month);

    //Monthly summary query
    @Query(value = """
    SELECT 
        MONTH(transaction_date),
        SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END),
        SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END)
    FROM financial_records
    WHERE currency_code = :currencyCode
      AND YEAR(transaction_date) = :year
      AND deleted = false
    GROUP BY MONTH(transaction_date)
    ORDER BY MONTH(transaction_date)
""", nativeQuery = true)
    List<Object[]> getMonthlySummary(String currencyCode, int year);

    //User summary response
    @Query(value = """
    SELECT created_by_email, SUM(amount)
    FROM financial_records
    WHERE currency_code = :currencyCode
      AND type = 'EXPENSE'
      AND deleted = false
    GROUP BY created_by_email
""", nativeQuery = true)
    List<Object[]> getUserSummary(String currencyCode);

    // Core method used in your service
    Slice<FinancialRecord> findByCreatedByEmailAndDeletedFalse(String email, Pageable pageable);

}
