package com.prasant.attendance.repository;

import com.prasant.attendance.entity.AttendanceLog;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AttendanceLogRepository extends JpaRepository<AttendanceLog, Long> {

    @EntityGraph(attributePaths = {"worker", "site"})
    Optional<AttendanceLog> findFirstByWorkerIdAndClockOutTimestampIsNull(Long workerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"worker", "site"})
    @Query("select a from AttendanceLog a where a.worker.id = :workerId and a.clockOutTimestamp is null")
    Optional<AttendanceLog> findOpenAttendanceForUpdate(@Param("workerId") Long workerId);

    @EntityGraph(attributePaths = {"worker", "site"})
    @Query("""
            select a from AttendanceLog a
            where a.worker.id = :workerId
              and a.clockInTimestamp >= :from
              and a.clockInTimestamp < :to
            order by a.clockInTimestamp desc
            """)
    Page<AttendanceLog> findWorkerHistory(
            @Param("workerId") Long workerId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"worker", "site"})
    @Query("""
            select a from AttendanceLog a
            where a.clockOutTimestamp is null
              and a.clockInTimestamp < :threshold
              and a.flagged = false
            """)
    List<AttendanceLog> findExpiredOpenAttendances(@Param("threshold") Instant threshold);
}
