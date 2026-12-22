package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.mapper;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.mapper.Mapper;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.mapper.FileMapper;
import fr.avenirsesr.portfolio.skill.domain.model.Skill;
import fr.avenirsesr.portfolio.student.activity.domain.model.Feedback;
import fr.avenirsesr.portfolio.student.activity.domain.model.FeedbackAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.SubActivityAssociations;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.AssociationsJson;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.FeedbackEntity;
import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.program.domain.model.DeclaredProgram;
import fr.avenirsesr.portfolio.student.skill.domain.model.SkillProgress;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.StaffMapper;
import java.util.Map;
import java.util.UUID;

public class FeedbackMapper implements Mapper<FeedbackEntity, Feedback> {

  public static final FeedbackMapper INSTANCE = new FeedbackMapper();

  private AssociationsJson.TraceSnapshot traceToSnapshot(Trace trace) {
    return new AssociationsJson.TraceSnapshot(
        trace.getId(),
        trace.getStudent().getId(),
        trace.getAttachment().map(File::getId).orElse(null),
        trace.getTitle(),
        trace.getLanguage(),
        trace.getAuthorType(),
        trace.getAiUseJustification().orElse(null),
        trace.getPersonalNote().orElse(null),
        trace.getLink().orElse(null),
        trace.getCreatedAt(),
        trace.getUpdatedAt());
  }

  private Trace snapshotToTrace(
      AssociationsJson.TraceSnapshot snapshot, Map<UUID, Student> students, Map<UUID, File> files) {
    return Trace.toDomain(
        snapshot.id(),
        students.get(snapshot.studentId()),
        snapshot.title(),
        snapshot.authorType(),
        snapshot.aiUseJustification(),
        snapshot.personalNote(),
        snapshot.link(),
        snapshot.attachmentId() != null ? files.get(snapshot.attachmentId()) : null,
        snapshot.createdAt(),
        snapshot.updatedAt(),
        snapshot.language(),
        false);
  }

  private AssociationsJson.DeclaredExperienceSnapshot declaredExperienceToSnapshot(
      DeclaredExperience declaredExperience) {
    return new AssociationsJson.DeclaredExperienceSnapshot(
        declaredExperience.getId(),
        declaredExperience.getStudent().getId(),
        declaredExperience.getTitle(),
        declaredExperience.getExperienceType(),
        declaredExperience.getOrganization(),
        declaredExperience.getActivitySector(),
        declaredExperience.getLocation(),
        declaredExperience.getDescription(),
        declaredExperience.getSourceOfInformation(),
        declaredExperience.getSummary(),
        declaredExperience.getExternalLink(),
        declaredExperience.getResult(),
        declaredExperience.getStartDate(),
        declaredExperience.getEndDate(),
        declaredExperience.getCreatedAt(),
        declaredExperience.getUpdatedAt());
  }

  private DeclaredExperience snapshotToDeclaredExperience(
      AssociationsJson.DeclaredExperienceSnapshot snapshot, Map<UUID, Student> students) {
    return DeclaredExperience.toDomain(
        snapshot.id(),
        snapshot.createdAt(),
        snapshot.updatedAt(),
        students.get(snapshot.studentId()),
        snapshot.title(),
        snapshot.experienceType(),
        snapshot.organization(),
        snapshot.activitySector(),
        snapshot.location(),
        snapshot.description(),
        snapshot.sourceOfInformation(),
        snapshot.summary(),
        snapshot.externalLink(),
        snapshot.result(),
        snapshot.startDate(),
        snapshot.endDate(),
        false);
  }

  private AssociationsJson.SkillProgressSnapshot skillProgressToSnapshot(
      SkillProgress skillProgress) {
    return new AssociationsJson.SkillProgressSnapshot(
        skillProgress.getId(),
        skillProgress.getStudent().getId(),
        skillProgress.getSkill().getId(),
        skillProgress.getLevel(),
        skillProgress.getReflection(),
        skillProgress.getCreatedAt(),
        skillProgress.getUpdatedAt());
  }

  private SkillProgress snapshotToSkillProgress(
      AssociationsJson.SkillProgressSnapshot snapshot,
      Map<UUID, Student> students,
      Map<UUID, Skill> skills) {
    return SkillProgress.toDomain(
        snapshot.id(),
        students.get(snapshot.studentId()),
        skills.get(snapshot.skillId()),
        snapshot.level(),
        snapshot.reflection(),
        false,
        snapshot.createdAt(),
        snapshot.updatedAt());
  }

  private AssociationsJson.DeclaredprogramSnapshot declaredprogramSnapshot(
      DeclaredProgram declaredProgram) {
    return new AssociationsJson.DeclaredprogramSnapshot(
        declaredProgram.getId(),
        declaredProgram.getStudent().getId(),
        declaredProgram.getStatus(),
        declaredProgram.getTitle(),
        declaredProgram.getDescription(),
        declaredProgram.getOrganization(),
        declaredProgram.getResult(),
        declaredProgram.getSourceOfInformation(),
        declaredProgram.getStartDate(),
        declaredProgram.getEndDate(),
        declaredProgram.getCreatedAt(),
        declaredProgram.getUpdatedAt());
  }

  private DeclaredProgram snapshotToDeclaredProgram(
      AssociationsJson.DeclaredprogramSnapshot snapshot, Map<UUID, Student> students) {

    return DeclaredProgram.toDomain(
        snapshot.id(),
        students.get(snapshot.studentId()),
        snapshot.status(),
        snapshot.title(),
        snapshot.description(),
        snapshot.organization(),
        snapshot.result(),
        snapshot.sourceOfInformation(),
        snapshot.startDate(),
        snapshot.endDate(),
        false,
        snapshot.createdAt(),
        snapshot.updatedAt());
  }

  private AssociationsJson.SubActivityAssociationsSnapshot subAssociationsToSnapshot(
      SubActivityAssociations subAssociations) {
    return new AssociationsJson.SubActivityAssociationsSnapshot(
        subAssociations.getSubActivityId(),
        subAssociations.getTraces().stream().map(this::traceToSnapshot).toList(),
        subAssociations.getSkillProgresses().stream().map(this::skillProgressToSnapshot).toList(),
        subAssociations.getDeclaredExperiences().stream()
            .map(this::declaredExperienceToSnapshot)
            .toList());
  }

  private SubActivityAssociations snapshotToSubAssociations(
      AssociationsJson.SubActivityAssociationsSnapshot snapshot,
      Map<UUID, Student> students,
      Map<UUID, Skill> skills,
      Map<UUID, File> files) {
    return SubActivityAssociations.toDomain(
        snapshot.subActivityId(),
        snapshot.traces().stream()
            .map(traceSnapshot -> snapshotToTrace(traceSnapshot, students, files))
            .toList(),
        snapshot.skillProgresses().stream()
            .map(
                skillProgressSnapshot ->
                    snapshotToSkillProgress(skillProgressSnapshot, students, skills))
            .toList(),
        snapshot.declaredExperiences().stream()
            .map(
                declaredExperienceSnapshot ->
                    snapshotToDeclaredExperience(declaredExperienceSnapshot, students))
            .toList());
  }

  private AssociationsJson associationsToSnapshots(FeedbackAssociations associations) {
    return new AssociationsJson(
        associations.traces().stream().map(this::traceToSnapshot).toList(),
        associations.skillProgresses().stream().map(this::skillProgressToSnapshot).toList(),
        associations.declaredExperiences().stream()
            .map(this::declaredExperienceToSnapshot)
            .toList(),
        associations.declaredPrograms().stream().map(this::declaredprogramSnapshot).toList(),
        associations.subAssociations().stream().map(this::subAssociationsToSnapshot).toList());
  }

  private FeedbackAssociations snapshotsToAssociations(
      Map<UUID, Student> students,
      Map<UUID, Skill> skills,
      Map<UUID, File> files,
      AssociationsJson associationsJson) {
    return new FeedbackAssociations(
        associationsJson.traces().stream()
            .map(snapshot -> snapshotToTrace(snapshot, students, files))
            .toList(),
        associationsJson.skillProgresses().stream()
            .map(snapshot -> snapshotToSkillProgress(snapshot, students, skills))
            .toList(),
        associationsJson.declaredExperiences().stream()
            .map(snapshot -> snapshotToDeclaredExperience(snapshot, students))
            .toList(),
        associationsJson.declaredPrograms().stream()
            .map(snapshot -> snapshotToDeclaredProgram(snapshot, students))
            .toList(),
        associationsJson.subAssociations().stream()
            .map(snapshot -> snapshotToSubAssociations(snapshot, students, skills, files))
            .toList());
  }

  @Override
  public FeedbackEntity fromDomain(Feedback feedback) {
    FeedbackEntity entity =
        new FeedbackEntity(
            DeclaredActivityMapper.INSTANCE.fromDomain(feedback.getDeclaredActivity()),
            feedback.getReflexion().orElse(null),
            feedback.getFeedback().orElse(null),
            feedback.getStatus(),
            feedback.getIteration(),
            associationsToSnapshots(feedback.getAssociations()),
            feedback.getAttachments().stream().map(FileMapper.INSTANCE::fromDomain).toList(),
            feedback.getContributor() != null
                ? StaffMapper.INSTANCE.fromDomain(feedback.getContributor())
                : null);

    entity.setId(feedback.getId());
    return entity;
  }

  @Override
  public Feedback toDomain(FeedbackEntity entity) {
    throw new UnsupportedOperationException(
        "FeedbackMapper.toDomain requires the objects File, Student and Skill loaded. Use"
            + " toDomain(entity, files, students, skills).");
  }

  @Override
  public Feedback toDomain(FeedbackEntity entity, FetchGraph graph) {
    throw new UnsupportedOperationException("Use toDomain(entity, files, students, skills).");
  }

  public Feedback toDomain(
      FeedbackEntity entity,
      Map<UUID, File> files,
      Map<UUID, Student> students,
      Map<UUID, Skill> skills) {
    return Feedback.toDomain(
        entity.getId(),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        DeclaredActivityMapper.INSTANCE.toDomain(entity.getDeclaredActivity()),
        entity.getReflection(),
        entity.getFeedback(),
        entity.getStatus(),
        entity.getIteration(),
        snapshotsToAssociations(students, skills, files, entity.getAssociations()),
        entity.getAttachments().stream().map(FileMapper.INSTANCE::toDomain).toList());
  }
}
