package fr.avenirsesr.portfolio.student.association.application.adapter.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(requiredProperties = {"id", "title", "disabled", "limitReached", "children"})
public record AssociationSearchResultDTO(
    UUID id,
    String title,
    String category,
    boolean disabled,
    boolean limitReached,
    String description,
    @ArraySchema(schema = @Schema(ref = "#/components/schemas/AssociationSearchResultDTO"))
        List<AssociationSearchResultDTO> children) {}
