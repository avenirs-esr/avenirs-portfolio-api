package fr.avenirsesr.portfolio.student.activity.application.adapter.dto;

import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(requiredProperties = {"id", "activityId", "title", "status"})
public record SubDeclaredActivityViewDTO(
    UUID id,
    UUID activityId,
    String title,
    String description,
    LocalDate optionalStartDate,
    LocalDate optionalEndDate,
    @Schema(ref = "#/components/schemas/EDeclaredActivityStatus") EDeclaredActivityStatus status) {}
