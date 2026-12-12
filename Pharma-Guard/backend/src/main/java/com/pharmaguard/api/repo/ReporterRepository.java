package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.Reporter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReporterRepository extends JpaRepository<Reporter, UUID> {
}
