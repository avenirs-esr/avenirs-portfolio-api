package fr.avenirsesr.portfolio.student.program.infrastructure.adapter.repository;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.SortCriteria;
import fr.avenirsesr.portfolio.shared.domain.model.FetchGraphs;
import fr.avenirsesr.portfolio.student.program.domain.model.DeclaredProgram;
import fr.avenirsesr.portfolio.student.program.domain.port.output.DeclaredProgramRepository;
import fr.avenirsesr.portfolio.student.program.infrastructure.adapter.mapper.DeclaredProgramMapper;
import fr.avenirsesr.portfolio.student.program.infrastructure.adapter.model.DeclaredProgramEntity;
import fr.avenirsesr.portfolio.student.program.infrastructure.adapter.specification.DeclaredProgramSpecification;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.repository.GenericUserJpaRepositoryAdapter;
import java.util.Arrays;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class DeclaredProgramDatabaseRepository
    extends GenericUserJpaRepositoryAdapter<DeclaredProgram, DeclaredProgramEntity>
    implements DeclaredProgramRepository {
  public DeclaredProgramDatabaseRepository(DeclaredProgramJpaRepository jpaRepository) {
    super(
        jpaRepository, jpaRepository, DeclaredProgramEntity.class, DeclaredProgramMapper.INSTANCE);
  }

  @Override
  protected FetchGraph defaultFetchGraph() {
    return FetchGraphs.ownedByStudent();
  }

  @Override
  public PagedResult<DeclaredProgram> findAllByStudent(
      Student student,
      PageCriteria pageCriteria,
      Boolean isValorized,
      SortCriteria... sortCriterias) {
    return findAll(
        hasStudent(student).and(DeclaredProgramSpecification.isValorized(isValorized)),
        PageRequest.of(
            pageCriteria.page(),
            pageCriteria.pageSize(),
            Arrays.stream(sortCriterias)
                .map(DeclaredProgramSpecification::toSort)
                .reduce(Sort.unsorted(), Sort::and)));
  }

  @Override
  public PagedResult<DeclaredProgram> searchByStudent(
      Student student, PageCriteria pageCriteria, String keyword, SortCriteria... sortCriterias) {
    return findAll(
        hasStudent(student).and(DeclaredProgramSpecification.search(keyword)),
        PageRequest.of(
            pageCriteria.page(),
            pageCriteria.pageSize(),
            Arrays.stream(sortCriterias)
                .map(DeclaredProgramSpecification::toSort)
                .reduce(Sort.unsorted(), Sort::and)));
  }
}
