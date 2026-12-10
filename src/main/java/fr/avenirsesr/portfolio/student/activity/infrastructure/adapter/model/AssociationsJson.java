package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model;

import fr.avenirsesr.portfolio.common.language.domain.model.enums.ELanguage;
import fr.avenirsesr.portfolio.student.experience.domain.model.enums.EExperienceType;
import fr.avenirsesr.portfolio.student.program.domain.model.enums.EProgramStatus;
import fr.avenirsesr.portfolio.student.skill.domain.model.enums.ESkillLevel;
import fr.avenirsesr.portfolio.student.trace.domain.model.enums.ETraceAuthorType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AssociationsJson(
    List<TraceSnapshot> traces,
    List<SkillProgressSnapshot> skillProgresses,
    List<DeclaredExperienceSnapshot> declaredExperiences,
    List<DeclaredprogramSnapshot> declaredPrograms,
    List<SubActivityAssociationsSnapshot> subAssociations) {
  public AssociationsJson {
    traces = traces == null ? List.of() : traces;
    skillProgresses = skillProgresses == null ? List.of() : skillProgresses;
    declaredExperiences = declaredExperiences == null ? List.of() : declaredExperiences;
    declaredPrograms = declaredPrograms == null ? List.of() : declaredPrograms;
    subAssociations = subAssociations == null ? List.of() : subAssociations;
  }

  public static AssociationsJson empty() {
    return new AssociationsJson(List.of(), List.of(), List.of(), List.of(), List.of());
  }

  public record SubActivityAssociationsSnapshot(
      UUID subActivityId,
      List<TraceSnapshot> traces,
      List<SkillProgressSnapshot> skillProgresses,
      List<DeclaredExperienceSnapshot> declaredExperiences) {}

  public record TraceSnapshot(
      UUID id,
      UUID studentId,
      UUID attachmentId,
      String title,
      ELanguage language,
      ETraceAuthorType authorType,
      String aiUseJustification,
      String personalNote,
      String link,
      Instant createdAt,
      Instant updatedAt) {}

  public record SkillProgressSnapshot(
      UUID id,
      UUID studentId,
      UUID skillId,
      ESkillLevel level,
      String reflection,
      Instant createdAt,
      Instant updatedAt) {}

  public record DeclaredExperienceSnapshot(
      UUID id,
      UUID studentId,
      String title,
      EExperienceType experienceType,
      String organization,
      String activitySector,
      String location,
      String description,
      String sourceOfInformation,
      String summary,
      String externalLink,
      String result,
      LocalDate startDate,
      LocalDate endDate,
      Instant createdAt,
      Instant updatedAt) {}

  public record DeclaredprogramSnapshot(
      UUID id,
      UUID studentId,
      EProgramStatus status,
      String title,
      String description,
      String organization,
      String result,
      String sourceOfInformation,
      LocalDate startDate,
      LocalDate endDate,
      Instant createdAt,
      Instant updatedAt) {}
}
