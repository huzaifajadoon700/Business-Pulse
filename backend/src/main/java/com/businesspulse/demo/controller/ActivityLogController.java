
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.ActivityLog;
import com.businesspulse.demo.service.ActivityLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/activity-logs")
@PreAuthorize("hasRole('ADMIN')")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @GetMapping
    public List<ActivityLog> getAllActivities() {
        return activityLogService.getAllActivities();
    }

    @GetMapping("/user/{email}")
    public List<ActivityLog> getActivitiesByUser(
            @PathVariable String email
    ) {
        return activityLogService.getActivitiesByUser(email);
    }

    @GetMapping("/entity/{entityType}")
    public List<ActivityLog> getActivitiesByEntityType(
            @PathVariable String entityType
    ) {
        return activityLogService.getActivitiesByEntityType(entityType);
    }
}
