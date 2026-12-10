
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityLogRepository
        extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findAllByOrderByCreatedAtDesc();

    List<ActivityLog> findByPerformedByIgnoreCaseOrderByCreatedAtDesc(
            String performedBy
    );

    List<ActivityLog> findByEntityTypeIgnoreCaseOrderByCreatedAtDesc(
            String entityType
    );
}
