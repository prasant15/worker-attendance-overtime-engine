package com.prasant.attendance.repository;

import com.prasant.attendance.entity.OvertimeEntry;
import com.prasant.attendance.enums.SettlementStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface OvertimeEntryRepository extends JpaRepository<OvertimeEntry, Long> {

    @Query("""
            select coalesce(sum(o.overtimeHours), 0)
            from OvertimeEntry o
            where o.worker.id = :workerId
              and o.date between :start and :end
            """)
    BigDecimal sumOvertimeHoursForMonth(
            @Param("workerId") Long workerId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );

    @EntityGraph(attributePaths = {"worker", "attendance"})
    @Query("""
            select o from OvertimeEntry o
            where o.worker.id = :workerId
              and o.date between :start and :end
            order by o.date asc, o.id asc
            """)
    List<OvertimeEntry> findWorkerMonthEntries(
            @Param("workerId") Long workerId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"worker"})
    @Query("""
            select o from OvertimeEntry o
            where o.worker.id = :workerId
              and o.date between :start and :end
            order by o.date asc, o.id asc
            """)
    List<OvertimeEntry> findWorkerMonthEntriesForUpdate(
            @Param("workerId") Long workerId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );

    long countByWorkerIdAndDateBetweenAndSettlementStatus(Long workerId, LocalDate start, LocalDate end, SettlementStatus status);
}
