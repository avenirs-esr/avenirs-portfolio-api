package fr.avenirsesr.portfolio.staff.activity.application.adapter.dto;

import fr.avenirsesr.portfolio.common.institution.application.adapter.dto.InstitutionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(requiredProperties = {"resolved", "unresolved"})
public record InstitutionsResolutionDTO(List<InstitutionDTO> resolved, List<UUID> unresolved) {
  public static InstitutionsResolutionDTO empty() {
    return new InstitutionsResolutionDTO(List.of(), List.of());
  }
}
