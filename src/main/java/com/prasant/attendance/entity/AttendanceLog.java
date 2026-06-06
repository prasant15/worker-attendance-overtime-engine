package com.prasant.attendance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "attendance_logs",
        indexes = {
                @Index(name = "idx_attendance_worker_clock_in", columnList = "worker_id, clock_in_timestamp"),
                @Index(name = "idx_attendance_site_clock_in", columnList = "site_id, clock_in_timestamp"),
                @Index(name = "idx_attendance_clock_out", columnList = "clock_out_timestamp"),
                @Index(name = "idx_attendance_flagged", columnList = "flagged")
        }
)
@Check(constraints = "clock_out_timestamp IS NULL OR clock_out_timestamp >= clock_in_timestamp")
public class AttendanceLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "worker_id", nullable = false, foreignKey = @ForeignKey(name = "fk_attendance_worker"))
    private Worker worker;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false, foreignKey = @ForeignKey(name = "fk_attendance_site"))
    private Site site;

    @NotNull
    @Column(name = "clock_in_timestamp", nullable = false)
    private Instant clockInTimestamp;

    @Column(name = "clock_out_timestamp")
    private Instant clockOutTimestamp;

    @DecimalMin(value = "0.00")
    @Column(name = "total_hours_worked", precision = 6, scale = 2)
    private BigDecimal totalHoursWorked;

    @DecimalMin(value = "0.00")
    @Column(name = "overtime_hours", precision = 6, scale = 2)
    private BigDecimal overtimeHours;

    @Column(name = "flagged", nullable = false)
    private boolean flagged = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Worker getWorker() {
        return worker;
    }

    public void setWorker(Worker worker) {
        this.worker = worker;
    }

    public Site getSite() {
        return site;
    }

    public void setSite(Site site) {
        this.site = site;
    }

    public Instant getClockInTimestamp() {
        return clockInTimestamp;
    }

    public void setClockInTimestamp(Instant clockInTimestamp) {
        this.clockInTimestamp = clockInTimestamp;
    }

    public Instant getClockOutTimestamp() {
        return clockOutTimestamp;
    }

    public void setClockOutTimestamp(Instant clockOutTimestamp) {
        this.clockOutTimestamp = clockOutTimestamp;
    }

    public BigDecimal getTotalHoursWorked() {
        return totalHoursWorked;
    }

    public void setTotalHoursWorked(BigDecimal totalHoursWorked) {
        this.totalHoursWorked = totalHoursWorked;
    }

    public BigDecimal getOvertimeHours() {
        return overtimeHours;
    }

    public void setOvertimeHours(BigDecimal overtimeHours) {
        this.overtimeHours = overtimeHours;
    }

    public boolean isFlagged() {
        return flagged;
    }

    public void setFlagged(boolean flagged) {
        this.flagged = flagged;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
