
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.ActivityLog;
import com.businesspulse.demo.repository.ActivityLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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

    // Log an activity performed by the signed-in user
    @Transactional
    public void logActivity(
            String action,
            String entityType,
            Long entityId,
            String description
    ) {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String performedBy = authentication != null
                && authentication.isAuthenticated()
                ? authentication.getName()
                : "SYSTEM";

        logActivity(performedBy, action, entityType, entityId, description);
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
