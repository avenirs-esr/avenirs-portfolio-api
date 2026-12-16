package fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.mapper;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.mapper.Mapper;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.mapper.FileMapper;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityDraft;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.model.ActivityDraftEntity;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.StaffMapper;
import java.util.List;

public class ActivityDraftMapper implements Mapper<ActivityDraftEntity, ActivityDraft> {
  public static ActivityDraftMapper INSTANCE = new ActivityDraftMapper();

  @Override
  public ActivityDraftEntity fromDomain(ActivityDraft activityDraft) {
    var entity =
        ActivityDraftEntity.of(
            activityDraft.getId(),
            activityDraft.getTitle(),
            StaffMapper.INSTANCE.fromDomain(activityDraft.getAuthor()),
            activityDraft.getThematic().orElse(null),
            activityDraft.getSummary().orElse(null),
            activityDraft.getDescription().orElse(null),
            activityDraft.getRecommendedCompletionContexts().orElse(null),
            activityDraft.getStartDate().orElse(null),
            activityDraft.getEndDate().orElse(null),
            activityDraft.getTraceAllowedAssociations(),
            activityDraft.getFeedbackAllowedIterations(),
            activityDraft.isEnableReflection(),
            activityDraft.getBanner().map(FileMapper.INSTANCE::fromDomain).orElse(null),
            activityDraft.getLinks(),
            activityDraft.getFiles().stream().map(FileMapper.INSTANCE::fromDomain).toList(),
            activityDraft.getTargetInstitutionIds(),
            activityDraft.getTargetGroupIds(),
            activityDraft.isNational(),
            activityDraft
                .getAssessment()
                .map(ActivityAssessmentMapper.INSTANCE::fromDomain)
                .orElse(null),
            activityDraft.getCreatedAt(),
            activityDraft.getUpdatedAt());
    entity.setMainActivityId(activityDraft.getMainActivityId().orElse(null));
    entity.setPreviousActivityId(activityDraft.getPreviousActivityId().orElse(null));
    return entity;
  }

  @Override
  public ActivityDraft toDomain(ActivityDraftEntity entity) {
    var domain =
        ActivityDraft.toDomain(
            entity.getId(),
            entity.getCreatedAt(),
            entity.getUpdatedAt(),
            entity.getTitle(),
            StaffMapper.INSTANCE.toDomain(entity.getAuthor()),
            entity.getThematic(),
            entity.getSummary(),
            entity.getDescription(),
            entity.getRecommendedCompletionContexts(),
            entity.getStartDate(),
            entity.getEndDate(),
            entity.getTraceAllowedAssociations(),
            entity.getFeedbackAllowedIterations(),
            entity.isEnableReflection(),
            entity.getBanner() == null ? null : FileMapper.INSTANCE.toDomain(entity.getBanner()),
            entity.getLinks(),
            entity.getFiles().stream().map(FileMapper.INSTANCE::toDomain).toList(),
            entity.getTargetInstitutionIds(),
            entity.getTargetGroupIds(),
            entity.isNational(),
            entity.getAssessment() == null
                ? null
                : ActivityAssessmentMapper.INSTANCE.toDomain(entity.getAssessment()));
    attachSubActivityLink(entity, domain);
    return domain;
  }

  @Override
  public ActivityDraft toDomain(ActivityDraftEntity entity, FetchGraph graph) {
    var domain =
        ActivityDraft.toDomain(
            entity.getId(),
            entity.getCreatedAt(),
            entity.getUpdatedAt(),
            entity.getTitle(),
            graph.has("author")
                ? StaffMapper.INSTANCE.toDomain(entity.getAuthor(), graph.get("author"))
                : null,
            entity.getThematic(),
            entity.getSummary(),
            entity.getDescription(),
            entity.getRecommendedCompletionContexts(),
            entity.getStartDate(),
            entity.getEndDate(),
            entity.getTraceAllowedAssociations(),
            entity.getFeedbackAllowedIterations(),
            entity.isEnableReflection(),
            graph.has("banner") && entity.getBanner() != null
                ? FileMapper.INSTANCE.toDomain(entity.getBanner())
                : null,
            graph.has("links") ? entity.getLinks() : List.of(),
            graph.has("files")
                ? entity.getFiles().stream().map(FileMapper.INSTANCE::toDomain).toList()
                : List.of(),
            graph.has("targetInstitutionIds") ? entity.getTargetInstitutionIds() : List.of(),
            graph.has("targetGroupIds") ? entity.getTargetGroupIds() : List.of(),
            entity.isNational(),
            entity.getAssessment() == null
                ? null
                : ActivityAssessmentMapper.INSTANCE.toDomain(entity.getAssessment()));
    attachSubActivityLink(entity, domain);
    return domain;
  }

  private static void attachSubActivityLink(ActivityDraftEntity entity, ActivityDraft domain) {
    if (entity.getMainActivityId() != null) {
      domain.attachAsSubActivity(entity.getMainActivityId(), entity.getPreviousActivityId());
    }
  }
}
