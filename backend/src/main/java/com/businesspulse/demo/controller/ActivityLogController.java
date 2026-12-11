
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.ActivityLog;
import com.businesspulse.demo.service.ActivityLogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/activity-logs")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Activity Logs", description = "Admin-only APIs for viewing and filtering system activity.")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @GetMapping
    @Operation(
            summary = "Get all activities",
            description = "Retrieves all recorded system activities. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Activities retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public List<ActivityLog> getAllActivities() {
        return activityLogService.getAllActivities();
    }

    @GetMapping("/user/{email}")
    @Operation(
            summary = "Get activities by user",
            description = "Retrieves activity records performed by a specific user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User activities retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public List<ActivityLog> getActivitiesByUser(
            @Parameter(description = "Email address of the user", example = "admin@businesspulse.com")
            @PathVariable String email) {

        return activityLogService.getActivitiesByUser(email);
    }

    @GetMapping("/entity/{entityType}")
    @Operation(
            summary = "Get activities by entity type",
            description = "Retrieves activity records associated with a particular entity type, such as EMPLOYEE, CUSTOMER, ORDER, or USER."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Entity activities retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public List<ActivityLog> getActivitiesByEntityType(
            @Parameter(description = "Entity type to filter by", example = "CUSTOMER")
            @PathVariable String entityType) {

        return activityLogService.getActivitiesByEntityType(entityType);
    }
}
