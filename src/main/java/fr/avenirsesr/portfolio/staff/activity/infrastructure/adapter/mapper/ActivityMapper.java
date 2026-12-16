package fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.mapper;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.mapper.Mapper;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.mapper.FileMapper;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.model.ActivityEntity;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.StaffMapper;
import java.util.List;

public class ActivityMapper implements Mapper<ActivityEntity, Activity> {
  public static ActivityMapper INSTANCE = new ActivityMapper();

  @Override
  public ActivityEntity fromDomain(Activity domain) {
    var entity =
        ActivityEntity.of(
            domain.getId(),
            StaffMapper.INSTANCE.fromDomain(domain.getAuthor()),
            domain.getTitle(),
            domain.getThematic(),
            domain.getSummary(),
            domain.getStatus(),
            domain.getDescription(),
            domain.getRecommendedCompletionContexts().orElse(null),
            domain.getStartDate().orElse(null),
            domain.getEndDate().orElse(null),
            domain.getTraceAllowedAssociations(),
            domain.getFeedbackAllowedIterations(),
            domain.isEnableReflection(),
            domain.getBanner().map(FileMapper.INSTANCE::fromDomain).orElse(null),
            domain.getLinks(),
            domain.getFiles().stream().map(FileMapper.INSTANCE::fromDomain).toList(),
            domain.getTargetInstitutionIds(),
            domain.getTargetGroupIds(),
            domain.isNational(),
            domain.getAssessment().map(ActivityAssessmentMapper.INSTANCE::fromDomain).orElse(null),
            domain.getCreatedAt(),
            domain.getUpdatedAt());
    entity.setMainActivityId(domain.getMainActivityId().orElse(null));
    entity.setPreviousActivityId(domain.getPreviousActivityId().orElse(null));
    return entity;
  }

  @Override
  public Activity toDomain(ActivityEntity entity) {
    var domain =
        Activity.toDomain(
            entity.getId(),
            StaffMapper.INSTANCE.toDomain(entity.getAuthor()),
            entity.getTitle(),
            entity.getThematic(),
            entity.getSummary(),
            entity.getStatus(),
            entity.getDescription(),
            entity.getRecommendedCompletionContexts(),
            entity.getStartDate(),
            entity.getEndDate(),
            entity.isEnableReflection(),
            entity.getTraceAllowedAssociations(),
            entity.getFeedbackAllowedIterations(),
            entity.getBanner() == null ? null : FileMapper.INSTANCE.toDomain(entity.getBanner()),
            entity.getLinks(),
            entity.getFiles().stream().map(FileMapper.INSTANCE::toDomain).toList(),
            entity.getTargetInstitutionIds(),
            entity.getTargetGroupIds(),
            entity.isNational(),
            entity.getAssessment() == null
                ? null
                : ActivityAssessmentMapper.INSTANCE.toDomain(entity.getAssessment()),
            entity.getCreatedAt(),
            entity.getUpdatedAt());
    attachSubActivityLink(entity, domain);
    return domain;
  }

  @Override
  public Activity toDomain(ActivityEntity entity, FetchGraph graph) {
    var domain =
        Activity.toDomain(
            entity.getId(),
            graph.has("author")
                ? StaffMapper.INSTANCE.toDomain(entity.getAuthor(), graph.get("author"))
                : null,
            entity.getTitle(),
            entity.getThematic(),
            entity.getSummary(),
            entity.getStatus(),
            entity.getDescription(),
            entity.getRecommendedCompletionContexts(),
            entity.getStartDate(),
            entity.getEndDate(),
            entity.isEnableReflection(),
            entity.getTraceAllowedAssociations(),
            entity.getFeedbackAllowedIterations(),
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
                : ActivityAssessmentMapper.INSTANCE.toDomain(entity.getAssessment()),
            entity.getCreatedAt(),
            entity.getUpdatedAt());
    attachSubActivityLink(entity, domain);
    return domain;
  }

  private static void attachSubActivityLink(ActivityEntity entity, Activity domain) {
    if (entity.getMainActivityId() != null) {
      domain.attachAsSubActivity(entity.getMainActivityId(), entity.getPreviousActivityId());
    }
  }
}
