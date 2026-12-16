package fr.avenirsesr.portfolio.user.infrastructure.adapter.repository;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.repository.GenericJpaRepositoryAdapter;
import fr.avenirsesr.portfolio.user.domain.model.Cgu;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.CguRepository;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.CguMapper;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.model.CguEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class CguDatabaseRepository extends GenericJpaRepositoryAdapter<Cgu, CguEntity>
    implements CguRepository {

  private final CguJpaRepository cguJpaRepository;

  public CguDatabaseRepository(CguJpaRepository cguJpaRepository) {
    super(cguJpaRepository, cguJpaRepository, CguEntity.class, CguMapper.INSTANCE);
    this.cguJpaRepository = cguJpaRepository;
  }

  @Override
  protected FetchGraph defaultFetchGraph() {
    return FetchGraph.of("user");
  }

  @Override
  public Optional<Cgu> findLastAcceptedByUser(UUID userId) {
    return findFirst(hasUserId(userId), Sort.by(Sort.Direction.DESC, "acceptedAt"));
  }

  @Override
  public Optional<Cgu> findByUserAndVersion(UUID userId, UUID versionId) {
    return findOne(
        hasUserId(userId).and((root, query, cb) -> cb.equal(root.get("versionId"), versionId)));
  }

  private static Specification<CguEntity> hasUserId(UUID userId) {
    return (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
  }
}
