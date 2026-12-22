package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.repository;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PageInfo;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.model.AvenirsBaseEntity;
import fr.avenirsesr.portfolio.common.data.infrastructure.adapter.repository.GenericJpaRepositoryAdapter;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.mapper.FileMapper;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.repository.FileJpaRepository;
import fr.avenirsesr.portfolio.shared.domain.model.FetchGraphs;
import fr.avenirsesr.portfolio.skill.domain.model.Skill;
import fr.avenirsesr.portfolio.skill.infrastructure.adapter.mapper.SkillMapper;
import fr.avenirsesr.portfolio.skill.infrastructure.adapter.repository.SkillJpaRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.Feedback;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.output.repository.FeedbackRepository;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.mapper.FeedbackMapper;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.AssociationsJson;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.FeedbackEntity;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.specification.FeedbackSpecification;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.StudentMapper;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.repository.StudentJpaRepository;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class FeedbackDatabaseRepository
    extends GenericJpaRepositoryAdapter<Feedback, FeedbackEntity> implements FeedbackRepository {

  private final FeedbackJpaRepository jpaRepository;
  private final FileJpaRepository fileJpaRepository;
  private final StudentJpaRepository studentJpaRepository;
  private final SkillJpaRepository skillJpaRepository;

  public FeedbackDatabaseRepository(
      FeedbackJpaRepository jpaRepository,
      FileJpaRepository fileJpaRepository,
      StudentJpaRepository studentJpaRepository,
      SkillJpaRepository skillJpaRepository) {
    super(jpaRepository, jpaRepository, FeedbackEntity.class, FeedbackMapper.INSTANCE);
    this.jpaRepository = jpaRepository;
    this.fileJpaRepository = fileJpaRepository;
    this.studentJpaRepository = studentJpaRepository;
    this.skillJpaRepository = skillJpaRepository;
  }

  @Override
  protected FetchGraph defaultFetchGraph() {
    return FetchGraphs.feedback();
  }

  // ── save ────────────────────────────────────────────────────────────

  @Override
  public Feedback save(Feedback domain) {
    FeedbackEntity saved = jpaRepository.save(FeedbackMapper.INSTANCE.fromDomain(domain));
    return toDomainWithDependencies(List.of(saved)).getFirst();
  }

  @Override
  public List<Feedback> saveAll(List<Feedback> domains) {
    List<FeedbackEntity> saved =
        jpaRepository.saveAll(domains.stream().map(FeedbackMapper.INSTANCE::fromDomain).toList());
    return toDomainWithDependencies(saved);
  }

  // ── find ────────────────────────────────────────────────────────────

  @Override
  public Optional<Feedback> findById(UUID id) {
    return findAll((root, query, cb) -> cb.equal(root.get("id"), id), Sort.unsorted()).stream()
        .findFirst();
  }

  @Override
  public Optional<Feedback> findById(UUID id, FetchGraph fetchGraph) {
    return findById(id);
  }

  @Override
  public List<Feedback> findAllById(List<UUID> ids) {
    if (ids.isEmpty()) {
      return List.of();
    }
    return findAll((root, query, cb) -> root.get("id").in(ids), Sort.unsorted());
  }

  @Override
  public List<Feedback> findAll() {
    return findAll(Specification.unrestricted(), Sort.unsorted());
  }

  @Override
  public List<Feedback> findAllByDeclaredActivityId(
      UUID declaredActivityId, EFeedbackStatus... status) {
    var spec =
        FeedbackSpecification.hasDeclaredActivityId(declaredActivityId)
            .and(FeedbackSpecification.hasStatus(status));

    var sort = Sort.by("createdAt").descending();
    return findAll(spec, sort);
  }

  @Override
  public PagedResult<Feedback> findByStaff(
      UUID staffId, UUID activityId, PageCriteria pageCriteria, EFeedbackStatus... status) {
    var staffScope =
        FeedbackSpecification.isSubmittedByStaff(staffId)
            .or(FeedbackSpecification.isAssignedToStaff(staffId));

    var specification =
        Specification.allOf(
            staffScope,
            FeedbackSpecification.hasStatus(status),
            FeedbackSpecification.hasActivityId(activityId),
            FeedbackSpecification.isLatestOfItsDeclaredActivity());
    // Status strings sort alphabetically in the required priority order:
    // "IN_PROCESS" < "NEW" < "SUBMITTED"
    var sort = Sort.by("status").ascending().and(Sort.by("createdAt").descending());
    var pageRequest = PageRequest.of(pageCriteria.page(), pageCriteria.pageSize(), sort);

    var content =
        toDomainWithDependencies(load(specification, sort, pageRequest, defaultFetchGraph()));
    return new PagedResult<>(
        content,
        new PageInfo(
            pageRequest.getPageNumber(),
            pageRequest.getPageSize(),
            jpaRepository.count(specification)));
  }

  @Override
  public List<Feedback> findLatestFeedbacksByStaffAndActivityForEachStudent(
      UUID staffId, UUID activityId) {
    var staffScope =
        FeedbackSpecification.isSubmittedByStaff(staffId)
            .or(FeedbackSpecification.isAssignedToStaff(staffId));

    var specification = staffScope.and(FeedbackSpecification.hasActivityId(activityId));

    var sort = Sort.by("createdAt").descending();

    return findAll(specification, sort).stream()
        .collect(
            Collectors.toMap(
                feedback -> feedback.getDeclaredActivity().getStudent().getId(),
                Function.identity(),
                (existing, ignored) -> existing,
                LinkedHashMap::new))
        .values()
        .stream()
        .toList();
  }

  @Override
  protected List<Feedback> findAll(Specification<FeedbackEntity> specification, Sort sort) {
    return toDomainWithDependencies(load(specification, sort, null, defaultFetchGraph()));
  }

  @Override
  public List<UUID> findDeclaredActivityIdsHavingActiveFeedbacks(List<UUID> declaredActivityIds) {
    if (declaredActivityIds.isEmpty()) {
      return List.of();
    }

    return jpaRepository.findDeclaredActivityIdsWithActiveFeedbacks(declaredActivityIds);
  }

  @Override
  public Set<UUID> findAttachmentIdsUsedByTraceSnapshots(
      List<UUID> declaredActivityIds, List<UUID> traceIds) {
    return jpaRepository.findAttachmentIdsUsedByTraceSnapshots(declaredActivityIds, traceIds);
  }

  @Override
  public int countByStatus(Staff staff, Activity activity, EFeedbackStatus status) {
    var spec =
        FeedbackSpecification.isAssignedToStaff(staff.getId())
            .and(FeedbackSpecification.hasActivityId(activity != null ? activity.getId() : null))
            .and(FeedbackSpecification.hasStatus(status))
            .and(FeedbackSpecification.isLatestOfItsDeclaredActivity());
    return (int) jpaRepository.count(spec);
  }

  @Override
  public void deleteByDeclaredActivityId(DeclaredActivity declaredActivity) {
    var spec = FeedbackSpecification.hasDeclaredActivityId(declaredActivity.getId());
    var feedbacks = jpaRepository.findAll(spec);
    jpaRepository.deleteAll(feedbacks);
  }

  // ── private helpers ─────────────────────────────────────────────────

  /**
   * Maps the feedbacks with the files, students and skills of their association snapshots, each
   * loaded with one query for all the feedbacks.
   */
  private List<Feedback> toDomainWithDependencies(List<FeedbackEntity> entities) {
    if (entities.isEmpty()) {
      return List.of();
    }
    var associations = entities.stream().map(FeedbackEntity::getAssociations).toList();

    Map<UUID, File> files = resolveFiles(associations);
    Map<UUID, Student> students = resolveStudents(associations);
    Map<UUID, Skill> skills = resolveSkills(associations);

    return entities.stream()
        .map(entity -> FeedbackMapper.INSTANCE.toDomain(entity, files, students, skills))
        .toList();
  }

  private Map<UUID, File> resolveFiles(List<AssociationsJson> associations) {
    Set<UUID> ids =
        associations.stream()
            .flatMap(FeedbackDatabaseRepository::allTraces)
            .map(AssociationsJson.TraceSnapshot::attachmentId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

    if (ids.isEmpty()) return Map.of();

    return fileJpaRepository.findAllById(ids).stream()
        .collect(Collectors.toMap(AvenirsBaseEntity::getId, FileMapper.INSTANCE::toDomain));
  }

  private Map<UUID, Student> resolveStudents(List<AssociationsJson> associations) {
    Set<UUID> ids =
        associations.stream()
            .flatMap(
                association ->
                    Stream.of(
                            allTraces(association).map(AssociationsJson.TraceSnapshot::studentId),
                            allSkillProgresses(association)
                                .map(AssociationsJson.SkillProgressSnapshot::studentId),
                            allDeclaredExperiences(association)
                                .map(AssociationsJson.DeclaredExperienceSnapshot::studentId),
                            association.declaredPrograms().stream()
                                .map(AssociationsJson.DeclaredprogramSnapshot::studentId))
                        .flatMap(Function.identity()))
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

    if (ids.isEmpty()) return Map.of();

    return studentJpaRepository.findAllByIdIn(ids).stream()
        .collect(Collectors.toMap(AvenirsBaseEntity::getId, StudentMapper.INSTANCE::toDomain));
  }

  private Map<UUID, Skill> resolveSkills(List<AssociationsJson> associations) {
    Set<UUID> ids =
        associations.stream()
            .flatMap(FeedbackDatabaseRepository::allSkillProgresses)
            .map(AssociationsJson.SkillProgressSnapshot::skillId)
            .collect(Collectors.toSet());

    if (ids.isEmpty()) return Map.of();

    return skillJpaRepository.findAllByIdInFetchingReferential(ids).stream()
        .collect(Collectors.toMap(AvenirsBaseEntity::getId, SkillMapper.INSTANCE::toDomain));
  }

  private static Stream<AssociationsJson.TraceSnapshot> allTraces(AssociationsJson associations) {
    return Stream.concat(
        associations.traces().stream(),
        associations.subAssociations().stream().flatMap(sub -> sub.traces().stream()));
  }

  private static Stream<AssociationsJson.SkillProgressSnapshot> allSkillProgresses(
      AssociationsJson associations) {
    return Stream.concat(
        associations.skillProgresses().stream(),
        associations.subAssociations().stream().flatMap(sub -> sub.skillProgresses().stream()));
  }

  private static Stream<AssociationsJson.DeclaredExperienceSnapshot> allDeclaredExperiences(
      AssociationsJson associations) {
    return Stream.concat(
        associations.declaredExperiences().stream(),
        associations.subAssociations().stream().flatMap(sub -> sub.declaredExperiences().stream()));
  }
}
