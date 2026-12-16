package fr.avenirsesr.portfolio.user.infrastructure.adapter.repository;

import fr.avenirsesr.portfolio.user.infrastructure.adapter.model.UserPrincipalEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserPrincipalJpaRepository
    extends JpaRepository<UserPrincipalEntity, UUID>,
        JpaSpecificationExecutor<UserPrincipalEntity> {
  @EntityGraph(attributePaths = "user")
  Optional<UserPrincipalEntity> findByUserId(UUID userId);

  @EntityGraph(attributePaths = "user")
  Optional<UserPrincipalEntity> findByEppn(String eppn);

  @EntityGraph(attributePaths = "user")
  List<UserPrincipalEntity> findAllByEppnIn(Collection<String> eppns);
}
