package fr.avenirsesr.portfolio.staff.activity.application.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(requiredProperties = {"activityId", "leaders", "states"})
public record ActivityStaffOverviewDTO(
    UUID activityId, List<StaffInfoDTO> leaders, List<ActivityStaffOverviewStateDTO> states) {}
