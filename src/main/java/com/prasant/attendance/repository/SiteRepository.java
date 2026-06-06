package com.prasant.attendance.repository;

import com.prasant.attendance.entity.Site;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteRepository extends JpaRepository<Site, Long> {
}
