package fr.avenirsesr.portfolio.student.activity.application.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(requiredProperties = {"declaredActivity", "subAssociations"})
public record DeclaredActivityAssociationDTO(
    UUID associationId,
    DeclaredActivityViewDTO declaredActivity,
    List<SubDeclaredActivityAssociationDTO> subAssociations) {}
