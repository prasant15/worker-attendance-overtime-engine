package com.prasant.attendance.repository;

import com.prasant.attendance.entity.Worker;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkerRepository extends JpaRepository<Worker, Long> {
    boolean existsByPhone(String phone);
}
