package fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.repository;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.repository.GenericJpaRepositoryAdapter;
import fr.avenirsesr.portfolio.shared.domain.model.FetchGraphs;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityAuthorization;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityDraftAuthorizationRepository;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.mapper.ActivityDraftAuthorizationMapper;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.model.ActivityDraftAuthorizationEntity;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.specification.ActivityAuthorizationSpecification;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class ActivityDraftAuthorizationDatabaseRepository
    extends GenericJpaRepositoryAdapter<ActivityAuthorization, ActivityDraftAuthorizationEntity>
    implements ActivityDraftAuthorizationRepository {
  private final ActivityDraftAuthorizationJpaRepository jpaRepository;

  protected ActivityDraftAuthorizationDatabaseRepository(
      ActivityDraftAuthorizationJpaRepository jpaRepository) {
    super(
        jpaRepository,
        jpaRepository,
        ActivityDraftAuthorizationEntity.class,
        ActivityDraftAuthorizationMapper.INSTANCE);
    this.jpaRepository = jpaRepository;
  }

  @Override
  protected FetchGraph defaultFetchGraph() {
    return FetchGraphs.activityAuthorization();
  }

  @Override
  public List<ActivityAuthorization> findAllByActivityId(UUID activityDraftId) {
    return findAll(
        ActivityAuthorizationSpecification.<ActivityDraftAuthorizationEntity>withEntityIdIn(
            "activityDraftId", List.of(activityDraftId)));
  }

  @Override
  public Optional<ActivityAuthorization> findByActivityIdAndStaffId(
      UUID activityDraftId, UUID staffId) {
    return findOne(
        ActivityAuthorizationSpecification.<ActivityDraftAuthorizationEntity>withEntityIdIn(
                "activityDraftId", List.of(activityDraftId))
            .and(ActivityAuthorizationSpecification.withStaffId(staffId)));
  }

  @Override
  public List<ActivityAuthorization> findAllByActivityIds(Collection<UUID> activityDraftIds) {
    if (activityDraftIds.isEmpty()) {
      return List.of();
    }
    return findAll(
        ActivityAuthorizationSpecification.<ActivityDraftAuthorizationEntity>withEntityIdIn(
            "activityDraftId", activityDraftIds));
  }

  @Override
  public List<ActivityAuthorization> findAllByActivityIdsAndStaffId(
      Collection<UUID> activityDraftIds, UUID staffId) {
    if (activityDraftIds.isEmpty()) {
      return List.of();
    }
    return findAll(
        ActivityAuthorizationSpecification.<ActivityDraftAuthorizationEntity>withEntityIdIn(
                "activityDraftId", activityDraftIds)
            .and(ActivityAuthorizationSpecification.withStaffId(staffId)));
  }

  @Override
  public boolean existsByStaffId(UUID staffId) {
    return jpaRepository.exists(
        ActivityAuthorizationSpecification.<ActivityDraftAuthorizationEntity>withStaffId(staffId));
  }

  @Override
  public boolean existsByStaffIdAndRight(UUID staffId, EActivityRight right) {
    return jpaRepository.exists(
        ActivityAuthorizationSpecification.<ActivityDraftAuthorizationEntity>withStaffId(staffId)
            .and(ActivityAuthorizationSpecification.withRight(right)));
  }

  @Override
  public void deleteAllByActivityId(UUID activityDraftId) {
    jpaRepository.deleteAllByActivityDraftId(activityDraftId);
  }
}
