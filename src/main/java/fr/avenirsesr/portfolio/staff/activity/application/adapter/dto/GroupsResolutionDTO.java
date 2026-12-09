package fr.avenirsesr.portfolio.staff.activity.application.adapter.dto;

import fr.avenirsesr.portfolio.common.group.application.adapter.dto.GroupDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(requiredProperties = {"resolved", "unresolved"})
public record GroupsResolutionDTO(List<GroupDTO> resolved, List<UUID> unresolved) {
  public static GroupsResolutionDTO empty() {
    return new GroupsResolutionDTO(List.of(), List.of());
  }
}
