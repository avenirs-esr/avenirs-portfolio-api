package fr.avenirsesr.portfolio.student.skill.application.adapter.dto;

import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.RICH_TEXT_STORED_LENGTH;

import fr.avenirsesr.portfolio.student.skill.domain.model.enums.ESkillLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(requiredProperties = {"level", "reflection"})
public record SkillProgressRequest(
    @Schema(ref = "#/components/schemas/ESkillLevel") ESkillLevel level,
    @Size(max = RICH_TEXT_STORED_LENGTH) String reflection,
    boolean valorized) {}
