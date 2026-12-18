package fr.avenirsesr.portfolio.staff.activity.application.adapter.dto;

import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(requiredProperties = {"id", "title", "activityStatus", "updatedAt"})
public record ActivityStaffOverviewStateDTO(
    UUID id,
    @Schema(ref = "#/components/schemas/EActivityStatus") EActivityStatus activityStatus,
    @Schema(ref = "#/components/schemas/EActivityThematic") EActivityThematic thematic,
    String title,
    Instant updatedAt) {}
