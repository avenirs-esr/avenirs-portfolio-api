package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.mapper;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.mapper.Mapper;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.mapper.ActivityMapper;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.DeclaredActivityEntity;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.StudentMapper;

public class DeclaredActivityMapper implements Mapper<DeclaredActivityEntity, DeclaredActivity> {
  public static final DeclaredActivityMapper INSTANCE = new DeclaredActivityMapper();

  @Override
  public DeclaredActivityEntity fromDomain(DeclaredActivity declaredActivity) {
    return DeclaredActivityEntity.of(
        declaredActivity.getId(),
        StudentMapper.INSTANCE.fromDomain(declaredActivity.getStudent()),
        ActivityMapper.INSTANCE.fromDomain(declaredActivity.getActivity()),
        declaredActivity.getStartedAt().orElse(null),
        declaredActivity.getReflection(),
        declaredActivity.getStartDate(),
        declaredActivity.getEndDate(),
        declaredActivity.getFinishedAt().orElse(null),
        declaredActivity.getSubmittedAt().orElse(null),
        declaredActivity.isValorized(),
        declaredActivity.getUnsubscribedAt().orElse(null),
        declaredActivity
            .getAssessment()
            .map(DeclaredActivityAssessmentMapper.INSTANCE::fromDomain)
            .orElse(null),
        declaredActivity.getCreatedAt(),
        declaredActivity.getUpdatedAt());
  }

  @Override
  public DeclaredActivity toDomain(DeclaredActivityEntity entity) {
    return DeclaredActivity.toDomain(
        entity.getId(),
        StudentMapper.INSTANCE.toDomain(entity.getStudent()),
        ActivityMapper.INSTANCE.toDomain(entity.getActivity()),
        entity.getStartedAt(),
        entity.getReflection(),
        entity.getStartDate(),
        entity.getEndDate(),
        entity.getFinishedAt(),
        entity.getSubmittedAt(),
        entity.isValorized(),
        entity.getUnsubscribedAt(),
        entity.getAssessment() == null
            ? null
            : DeclaredActivityAssessmentMapper.INSTANCE.toDomain(entity.getAssessment()),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  @Override
  public DeclaredActivity toDomain(DeclaredActivityEntity entity, FetchGraph graph) {
    return DeclaredActivity.toDomain(
        entity.getId(),
        graph.has("student")
            ? StudentMapper.INSTANCE.toDomain(entity.getStudent(), graph.get("student"))
            : null,
        graph.has("activity")
            ? ActivityMapper.INSTANCE.toDomain(entity.getActivity(), graph.get("activity"))
            : null,
        entity.getStartedAt(),
        entity.getReflection(),
        entity.getStartDate(),
        entity.getEndDate(),
        entity.getFinishedAt(),
        entity.getSubmittedAt(),
        entity.isValorized(),
        entity.getUnsubscribedAt(),
        entity.getAssessment() == null
            ? null
            : DeclaredActivityAssessmentMapper.INSTANCE.toDomain(entity.getAssessment()),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}
