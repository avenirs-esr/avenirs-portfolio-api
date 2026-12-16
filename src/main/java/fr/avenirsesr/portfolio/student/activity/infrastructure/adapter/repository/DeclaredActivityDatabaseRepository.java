package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.repository;

import static fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.specification.DeclaredActivitySpecification.hasActivityIdInAndStudent;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.SortCriteria;
import fr.avenirsesr.portfolio.shared.domain.model.FetchGraphs;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.output.repository.DeclaredActivityRepository;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.mapper.DeclaredActivityMapper;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.DeclaredActivityEntity;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.specification.DeclaredActivitySpecification;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.repository.GenericUserJpaRepositoryAdapter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class DeclaredActivityDatabaseRepository
    extends GenericUserJpaRepositoryAdapter<DeclaredActivity, DeclaredActivityEntity>
    implements DeclaredActivityRepository {
  private final DeclaredActivityJpaRepository jpaRepository;
  @PersistenceContext private EntityManager em;

  public DeclaredActivityDatabaseRepository(DeclaredActivityJpaRepository jpaRepository) {
    super(
        jpaRepository,
        jpaRepository,
        DeclaredActivityEntity.class,
        DeclaredActivityMapper.INSTANCE);
    this.jpaRepository = jpaRepository;
  }

  @Override
  protected FetchGraph defaultFetchGraph() {
    return FetchGraphs.declaredActivity();
  }

  @Override
  public void removeFromDatabase(DeclaredActivity declaredActivity) {
    jpaRepository.deleteById(declaredActivity.getId());
  }

  @Override
  public List<DeclaredActivity> findAllByStudent(Student student, FetchGraph fetchGraph) {
    return findAll(
        hasStudent(student).and(DeclaredActivitySpecification.isMainActivity()), fetchGraph);
  }

  @Override
  public PagedResult<DeclaredActivity> findAllByStudent(
      Student student, String keyword, PageCriteria pageCriteria, FetchGraph fetchGraph) {
    var specification =
        hasStudent(student)
            .and(DeclaredActivitySpecification.isMainActivity())
            .and(DeclaredActivitySpecification.searchIncludingSubActivities(keyword));
    return findAll(
        specification, PageRequest.of(pageCriteria.page(), pageCriteria.pageSize()), fetchGraph);
  }

  @Override
  public List<DeclaredActivity> findAllByActivityIdAndStudent(
      List<UUID> activityIds, Student student, FetchGraph fetchGraph) {
    if (activityIds == null || activityIds.isEmpty()) {
      return List.of();
    }

    return findAll(
        hasActivityIdInAndStudent(activityIds, student)
            .and(DeclaredActivitySpecification.isMainActivity()),
        fetchGraph);
  }

  @Override
  public PagedResult<DeclaredActivity> findStudentActivitiesByProgressAndDate(
      Student student,
      String keyword,
      List<EActivityThematic> thematics,
      List<EDeclaredActivityStatus> statuses,
      SortCriteria sortCriteria,
      PageCriteria pageCriteria,
      Boolean isValorized,
      FetchGraph fetchGraph) {

    PageRequest pageRequest =
        PageRequest.of(
            pageCriteria.page(),
            pageCriteria.pageSize(),
            Sort.by(Sort.Direction.ASC, "isFinishedOrder")
                .and(DeclaredActivitySpecification.toSort(sortCriteria)));
    return findAll(
        hasStudent(student)
            .and(DeclaredActivitySpecification.isMainActivity())
            .and(
                DeclaredActivitySpecification.isValorized(isValorized)
                    .and(DeclaredActivitySpecification.search(keyword))
                    .and(DeclaredActivitySpecification.has("thematic", thematics))
                    .and(DeclaredActivitySpecification.hasStatusIn(statuses))),
        pageRequest,
        fetchGraph);
  }

  @Override
  public PagedResult<DeclaredActivity> findAllSubmittedForAssessmentBy(
      UUID staffId,
      Collection<EActivityAssessmentStatus> statuses,
      Collection<EActivityAssessmentType> types,
      PageCriteria pageCriteria,
      FetchGraph fetchGraph) {
    var specification =
        DeclaredActivitySpecification.isMainActivity()
            .and(DeclaredActivitySpecification.isSubmittedForAssessment())
            .and(DeclaredActivitySpecification.isNotUnsubscribed())
            .and(
                DeclaredActivitySpecification.activityHasStaffRight(
                    staffId, EActivityRight.EVALUATION))
            .and(DeclaredActivitySpecification.hasAssessmentStatusIn(statuses))
            .and(DeclaredActivitySpecification.hasAssessmentTypeIn(types));
    var sort =
        Sort.by(Sort.Direction.ASC, "assessmentStatusOrder")
            .and(Sort.by(Sort.Direction.DESC, "submittedAt"));
    return findAll(
        specification,
        PageRequest.of(pageCriteria.page(), pageCriteria.pageSize(), sort),
        fetchGraph);
  }

  @Override
  public Optional<DeclaredActivity> findByActivity(Student student, Activity activity) {
    return findByStudentIdAndActivityId(student.getId(), activity.getId());
  }

  @Override
  public Optional<DeclaredActivity> findByStudentIdAndActivityId(UUID studentId, UUID activityId) {
    return findOne(
        DeclaredActivitySpecification.hasStudentIdIn(List.of(studentId))
            .and(DeclaredActivitySpecification.hasActivityId(activityId)));
  }

  @Override
  public int countEnrolledByActivity(Activity activity) {
    return jpaRepository.countByActivityIdAndUnsubscribedAtIsNull(activity.getId());
  }

  @Override
  public int countUnsubscribedByActivitySince(Activity activity, Instant since) {
    return jpaRepository.countByActivityIdAndUnsubscribedAtGreaterThanEqual(
        activity.getId(), since);
  }

  @Override
  public List<DeclaredActivity> findAllEnrolledByActivity(
      Activity activity, FetchGraph fetchGraph) {
    return findAll(isEnrolledIn(activity), fetchGraph);
  }

  @Override
  public List<DeclaredActivity> findAllEnrolledNotViewedSince(
      Activity activity, Instant since, FetchGraph fetchGraph) {
    return findAll(
        isEnrolledIn(activity).and(DeclaredActivitySpecification.hasNotBeenViewedSince(since)),
        fetchGraph);
  }

  @Override
  public List<UUID> findEnrolledStudentIdsByActivity(Activity activity) {
    var cb = em.getCriteriaBuilder();
    var query = cb.createQuery(UUID.class);
    var root = query.from(DeclaredActivityEntity.class);

    query
        .select(root.get("student").get("id"))
        .where(isEnrolledIn(activity).toPredicate(root, query, cb));

    return em.createQuery(query).getResultList();
  }

  @Override
  public List<DeclaredActivity> findAllByActivity(Activity activity, FetchGraph fetchGraph) {
    return findAll(DeclaredActivitySpecification.hasActivityId(activity.getId()), fetchGraph);
  }

  @Override
  public List<DeclaredActivity> findAllByActivityIds(
      List<UUID> activityIds, FetchGraph fetchGraph) {
    if (activityIds.isEmpty()) {
      return List.of();
    }

    return findAll(DeclaredActivitySpecification.hasActivityIdIn(activityIds), fetchGraph);
  }

  @Override
  public List<DeclaredActivity> findAllByStudentAndMainActivityIds(
      Student student, List<UUID> mainActivityIds, FetchGraph fetchGraph) {
    if (mainActivityIds.isEmpty()) {
      return List.of();
    }

    return findAll(
        hasStudent(student).and(DeclaredActivitySpecification.hasMainActivityIdIn(mainActivityIds)),
        fetchGraph);
  }

  @Override
  public List<DeclaredActivity> findAllByStudentIdsAndActivityIds(
      Collection<UUID> studentIds, Collection<UUID> activityIds, FetchGraph fetchGraph) {
    if (studentIds.isEmpty() || activityIds.isEmpty()) {
      return List.of();
    }

    return findAll(
        DeclaredActivitySpecification.hasStudentIdIn(studentIds)
            .and(DeclaredActivitySpecification.hasActivityIdIn(activityIds)),
        fetchGraph);
  }

  private static Specification<DeclaredActivityEntity> isEnrolledIn(Activity activity) {
    return DeclaredActivitySpecification.hasActivityId(activity.getId())
        .and(DeclaredActivitySpecification.isNotUnsubscribed());
  }
}
