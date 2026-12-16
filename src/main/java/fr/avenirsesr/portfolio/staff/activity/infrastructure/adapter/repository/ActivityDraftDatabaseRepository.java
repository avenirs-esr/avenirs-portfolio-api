package fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.repository;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.repository.GenericJpaRepositoryAdapter;
import fr.avenirsesr.portfolio.shared.domain.model.FetchGraphs;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityDraft;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityNode;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityDraftRepository;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.mapper.ActivityDraftMapper;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.model.ActivityDraftEntity;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class ActivityDraftDatabaseRepository
    extends GenericJpaRepositoryAdapter<ActivityDraft, ActivityDraftEntity>
    implements ActivityDraftRepository {
  private final ActivityDraftJpaRepository activityDraftJpaRepository;

  protected ActivityDraftDatabaseRepository(ActivityDraftJpaRepository jpaRepository) {
    super(jpaRepository, jpaRepository, ActivityDraftEntity.class, ActivityDraftMapper.INSTANCE);
    this.activityDraftJpaRepository = jpaRepository;
  }

  @Override
  protected FetchGraph defaultFetchGraph() {
    return FetchGraphs.activity();
  }

  @Override
  public boolean existsById(UUID id) {
    return jpaRepository.existsById(id);
  }

  @Override
  public boolean existsSubActivityById(UUID id) {
    return activityDraftJpaRepository.existsByIdAndMainActivityIdIsNotNull(id);
  }

  @Override
  public List<ActivityDraft> findAllSubActivitiesOf(UUID mainActivityId) {
    return ActivityNode.orderedFrom(
        mainActivityId,
        findAll((root, query, cb) -> cb.equal(root.get("mainActivityId"), mainActivityId)));
  }

  @Override
  public Map<UUID, UUID> findMainActivityIdsOfSubActivities(Collection<UUID> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    Specification<ActivityDraftEntity> subActivitiesIn =
        (root, query, cb) -> cb.and(root.get("id").in(ids), root.get("mainActivityId").isNotNull());
    return load(subActivitiesIn, Sort.unsorted(), null, FetchGraph.init()).stream()
        .collect(
            Collectors.toMap(ActivityDraftEntity::getId, ActivityDraftEntity::getMainActivityId));
  }
}
