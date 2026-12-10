
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.ActivityLog;
import com.businesspulse.demo.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(
            ActivityLogRepository activityLogRepository
    ) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional
    public void logActivity(
            String performedBy,
            String action,
            String entityType,
            Long entityId,
            String description
    ) {
        ActivityLog activityLog = new ActivityLog();

        activityLog.setPerformedBy(performedBy);
        activityLog.setAction(action);
        activityLog.setEntityType(entityType);
        activityLog.setEntityId(entityId);
        activityLog.setDescription(description);

        activityLogRepository.save(activityLog);
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> getAllActivities() {
        return activityLogRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> getActivitiesByUser(String email) {
        return activityLogRepository
                .findByPerformedByIgnoreCaseOrderByCreatedAtDesc(email);
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> getActivitiesByEntityType(String entityType) {
        return activityLogRepository
                .findByEntityTypeIgnoreCaseOrderByCreatedAtDesc(entityType);
    }
}
