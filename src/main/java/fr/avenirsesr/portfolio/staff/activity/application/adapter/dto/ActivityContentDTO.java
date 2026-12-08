package fr.avenirsesr.portfolio.staff.activity.application.adapter.dto;

import fr.avenirsesr.portfolio.shared.application.adapter.dto.FileDTO;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
    requiredProperties = {
      "id",
      "title",
      "activityStatus",
      "summary",
      "enableReflection",
      "traceAllowedAssociations",
      "feedbackAllowedIterations",
      "rights",
      "targetInstitutions",
      "targetGroups",
      "national",
      "subActivities",
      "createdAt",
      "updatedAt"
    })
public record ActivityContentDTO(
    UUID id,
    String title,
    @Schema(ref = "#/components/schemas/EActivityThematic") EActivityThematic thematic,
    @Schema(ref = "#/components/schemas/EActivityStatus") EActivityStatus activityStatus,
    String summary,
    String description,
    String recommendedCompletionContexts,
    LocalDate startDate,
    LocalDate endDate,
    boolean enableReflection,
    int traceAllowedAssociations,
    int feedbackAllowedIterations,
    Boolean hasEnrolledStudent,
    Boolean haveDraft,
    @ArraySchema(schema = @Schema(ref = "#/components/schemas/EActivityRight"))
        List<EActivityRight> rights,
    List<FileDTO> files,
    List<String> links,
    InstitutionsResolutionDTO targetInstitutions,
    GroupsResolutionDTO targetGroups,
    boolean national,
    ActivityAssessmentDTO assessment,
    UUID mainActivityId,
    List<SubActivityOverviewDTO> subActivities,
    Instant createdAt,
    Instant updatedAt) {}
