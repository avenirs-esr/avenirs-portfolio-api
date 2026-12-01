package fr.avenirsesr.portfolio.student.activity.application.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(requiredProperties = {"associationId", "subDeclaredActivity"})
public record SubDeclaredActivityAssociationDTO(
    UUID associationId, SubDeclaredActivityViewDTO subDeclaredActivity) {}
