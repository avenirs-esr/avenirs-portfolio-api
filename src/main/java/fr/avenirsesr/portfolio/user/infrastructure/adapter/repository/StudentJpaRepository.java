package fr.avenirsesr.portfolio.user.infrastructure.adapter.repository;

import fr.avenirsesr.portfolio.user.infrastructure.adapter.model.StudentEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface StudentJpaRepository
    extends JpaRepository<StudentEntity, UUID>, JpaSpecificationExecutor<StudentEntity> {

  /** The students with everything {@code StudentMapper#toDomain} reads, in one query. */
  @EntityGraph(attributePaths = {"user", "coverPicture", "profilePicture"})
  List<StudentEntity> findAllByIdIn(Collection<UUID> ids);
}
