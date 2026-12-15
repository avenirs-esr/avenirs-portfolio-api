package fr.avenirsesr.portfolio.student.activity.domain.service;

import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.RICH_TEXT_LENGTH;
import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.RICH_TEXT_STORED_LENGTH;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.requireNotBlankAndMaxLength;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.requireNotNull;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateDateOrder;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateOptionalEnrichedTextMaxLength;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateOptionalTextMaxLength;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.SortCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.User;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.EUserCategory;
import fr.avenirsesr.portfolio.common.security.domain.exception.UserNotAuthorizedException;
import fr.avenirsesr.portfolio.common.statistic.domain.model.enums.EStatisticEventType;
import fr.avenirsesr.portfolio.notification.domain.model.enums.ENotificationType;
import fr.avenirsesr.portfolio.notification.domain.model.notification.AssessmentModifiedNotification;
import fr.avenirsesr.portfolio.notification.domain.model.notification.AssessmentRequestNotification;
import fr.avenirsesr.portfolio.notification.domain.model.notification.AssessmentSentNotification;
import fr.avenirsesr.portfolio.notification.domain.port.input.NotificationService;
import fr.avenirsesr.portfolio.shared.domain.port.input.LoggedInUserService;
import fr.avenirsesr.portfolio.shared.domain.port.input.StatisticEventEmitter;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityAssessmentException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityNotFoundException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityUnpublishedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityOperationNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityRequiredException;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityAssessment;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityNode;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityAuthorizationService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityService;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssessmentDetailsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssociationsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityDetailsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.FeedbackData;
import fr.avenirsesr.portfolio.student.activity.domain.data.SubActivityAssociationsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.SubDeclaredActivityDetailsData;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityAlreadyExistException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityAlreadyFinishedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityDatesException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityHasNotStartedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityLockedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityNotFoundException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityNotUnsubscribedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityStartDateBeforeSubscriptionException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityUnsubscribedException;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivityAssessment;
import fr.avenirsesr.portfolio.student.activity.domain.model.Feedback;
import fr.avenirsesr.portfolio.student.activity.domain.model.SubActivityAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.DeclaredActivityService;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.FeedbackService;
import fr.avenirsesr.portfolio.student.activity.domain.port.output.repository.DeclaredActivityRepository;
import fr.avenirsesr.portfolio.student.activity.domain.port.output.repository.FeedbackRepository;
import fr.avenirsesr.portfolio.student.association.domain.model.Association;
import fr.avenirsesr.portfolio.student.association.domain.model.EAssociationType;
import fr.avenirsesr.portfolio.student.association.domain.port.input.AssociationService;
import fr.avenirsesr.portfolio.student.association.domain.utils.AssociationUtils;
import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.experience.domain.port.input.DeclaredExperienceService;
import fr.avenirsesr.portfolio.student.skill.domain.data.SkillProgressDetails;
import fr.avenirsesr.portfolio.student.skill.domain.model.SkillProgress;
import fr.avenirsesr.portfolio.student.skill.domain.port.input.SkillProgressService;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import fr.avenirsesr.portfolio.student.trace.domain.port.input.TraceService;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
public class DeclaredActivityServiceImpl implements DeclaredActivityService {
  private static final int MIN_ASSESSMENT_GRADE = 0;

  private final DeclaredActivityRepository declaredActivityRepository;
  private final ActivityService activityService;
  private final AssociationService associationService;
  private final LoggedInUserService loggedInUserService;
  private final FeedbackRepository feedbackRepository;
  private final FeedbackService feedbackService;
  private final NotificationService notificationService;
  private final ActivityAuthorizationService activityAuthorizationService;
  private final TraceService traceService;
  private final SkillProgressService skillProgressService;
  private final DeclaredExperienceService declaredExperienceService;
  private final StatisticEventEmitter statisticEventEmitter;

  @Override
  public PagedResult<DeclaredActivity> getDeclaredActivities(
      PageCriteria pageCriteria,
      String keyword,
      List<EActivityThematic> thematics,
      List<EDeclaredActivityStatus> statuses,
      SortCriteria sortCriterias,
      Boolean isValorized) {
    Student student = loggedInUserService.getLoggedInStudent();
    var graph = FetchGraph.init().add("activity").fetch("author");

    return declaredActivityRepository.findStudentActivitiesByProgressAndDate(
        student, keyword, thematics, statuses, sortCriterias, pageCriteria, isValorized, graph);
  }

  @Override
  public List<DeclaredActivity> getAllDeclaredActivitiesOf(Student student) {
    var graph = FetchGraph.init().add("activity").fetch("author");
    return declaredActivityRepository.findAllByStudent(student, graph);
  }

  @Override
  public PagedResult<DeclaredActivity> getDeclaredActivitiesToAssessBy(
      Staff staff,
      List<EActivityAssessmentStatus> statuses,
      List<EActivityAssessmentType> types,
      PageCriteria pageCriteria) {
    var graph =
        FetchGraph.init().add("student").fetch("user").root().add("activity").fetch("author");

    return declaredActivityRepository.findAllSubmittedForAssessmentBy(
        staff.getId(), statuses, types, pageCriteria, graph);
  }

  @Override
  public Optional<DeclaredActivity> getByActivity(Activity activity) {
    Student student = loggedInUserService.getLoggedInStudent();
    return declaredActivityRepository.findByActivity(student, activity);
  }

  @Override
  public Map<UUID, DeclaredActivity> getMainDeclaredActivitiesOf(
      List<DeclaredActivity> declaredActivities) {
    var mainKeyBySubDeclaredActivityId =
        declaredActivities.stream()
            .filter(DeclaredActivity::isSubDeclaredActivity)
            .collect(
                Collectors.toMap(
                    DeclaredActivity::getId,
                    DeclaredActivityServiceImpl::mainKeyOf,
                    (first, second) -> first));
    if (mainKeyBySubDeclaredActivityId.isEmpty()) {
      return Map.of();
    }

    var mainDeclaredActivityByKey =
        declaredActivityRepository
            .findAllByStudentIdsAndActivityIds(
                mainKeyBySubDeclaredActivityId.values().stream()
                    .map(StudentActivityKey::studentId)
                    .collect(Collectors.toSet()),
                mainKeyBySubDeclaredActivityId.values().stream()
                    .map(StudentActivityKey::activityId)
                    .collect(Collectors.toSet()),
                enrolledStudentGraph())
            .stream()
            .collect(Collectors.toMap(DeclaredActivityServiceImpl::keyOf, Function.identity()));

    return mainKeyBySubDeclaredActivityId.entrySet().stream()
        .filter(entry -> mainDeclaredActivityByKey.containsKey(entry.getValue()))
        .collect(
            Collectors.toMap(
                Map.Entry::getKey, entry -> mainDeclaredActivityByKey.get(entry.getValue())));
  }

  private static StudentActivityKey keyOf(DeclaredActivity declaredActivity) {
    return new StudentActivityKey(
        declaredActivity.getStudent().getId(), declaredActivity.getActivity().getId());
  }

  private static StudentActivityKey mainKeyOf(DeclaredActivity subDeclaredActivity) {
    return new StudentActivityKey(
        subDeclaredActivity.getStudent().getId(),
        subDeclaredActivity.getActivity().getMainActivityId().orElseThrow());
  }

  private record StudentActivityKey(UUID studentId, UUID activityId) {}

  @Override
  public Map<UUID, List<DeclaredActivity>> getSubDeclaredActivitiesOf(
      List<DeclaredActivity> mainDeclaredActivities) {
    if (mainDeclaredActivities.isEmpty()) {
      return Map.of();
    }

    var mainActivityIds =
        mainDeclaredActivities.stream()
            .map(mainDeclaredActivity -> mainDeclaredActivity.getActivity().getId())
            .toList();
    var subDeclaredActivitiesByMainActivityId =
        declaredActivityRepository
            .findAllByStudentAndMainActivityIds(
                loggedInUserService.getLoggedInStudent(),
                mainActivityIds,
                FetchGraph.init().fetch("activity"))
            .stream()
            .collect(
                Collectors.groupingBy(
                    subDeclaredActivity ->
                        subDeclaredActivity.getActivity().getMainActivityId().orElseThrow()));

    return mainDeclaredActivities.stream()
        .collect(
            Collectors.toMap(
                DeclaredActivity::getId,
                mainDeclaredActivity ->
                    orderedSubDeclaredActivities(
                        mainDeclaredActivity.getActivity().getId(),
                        subDeclaredActivitiesByMainActivityId.getOrDefault(
                            mainDeclaredActivity.getActivity().getId(), List.of()))));
  }

  private static List<DeclaredActivity> orderedSubDeclaredActivities(
      UUID mainActivityId, List<DeclaredActivity> subDeclaredActivities) {
    var subDeclaredActivityByActivityId =
        subDeclaredActivities.stream()
            .collect(
                Collectors.toMap(
                    subDeclaredActivity -> subDeclaredActivity.getActivity().getId(),
                    Function.identity()));

    return ActivityNode.orderedFrom(
            mainActivityId,
            subDeclaredActivities.stream().map(DeclaredActivity::getActivity).toList())
        .stream()
        .map(subActivity -> subDeclaredActivityByActivityId.get(subActivity.getId()))
        .toList();
  }

  @Override
  public List<SubActivityAssociations> getSubAssociationsOf(DeclaredActivity mainDeclaredActivity) {
    var mainActivityId = mainDeclaredActivity.getActivity().getId();
    List<DeclaredActivity> subDeclaredActivities =
        orderedSubDeclaredActivities(
            mainActivityId,
            declaredActivityRepository.findAllByStudentAndMainActivityIds(
                mainDeclaredActivity.getStudent(),
                List.of(mainActivityId),
                FetchGraph.init().fetch("activity")));
    if (subDeclaredActivities.isEmpty()) {
      return List.of();
    }

    var allAssociations =
        associationService.getAllOf(
            subDeclaredActivities.stream().map(DeclaredActivity::getId).toList(),
            DeclaredActivity.class,
            List.of(
                EAssociationType.DECLARED_ACTIVITY_TRACE,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_EXPERIENCE));

    List<Trace> traces =
        traceService.findAllTracesById(
            AssociationUtils.getIdsOf(
                allAssociations, EAssociationType.DECLARED_ACTIVITY_TRACE, Trace.class));
    List<SkillProgress> skillProgresses =
        skillProgressService.findAllSkillProgressesByIds(
            AssociationUtils.getIdsOf(
                allAssociations,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL,
                SkillProgress.class));
    List<DeclaredExperience> declaredExperiences =
        declaredExperienceService.findAllByIds(
            AssociationUtils.getIdsOf(
                allAssociations,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_EXPERIENCE,
                DeclaredExperience.class));

    return subDeclaredActivities.stream()
        .map(
            subDeclaredActivity -> {
              var associations = associationsOf(subDeclaredActivity, allAssociations);
              return SubActivityAssociations.create(
                  subDeclaredActivity.getActivity().getId(),
                  elementsOf(
                      traces,
                      Trace::getId,
                      AssociationUtils.getIdsOf(
                          associations, EAssociationType.DECLARED_ACTIVITY_TRACE, Trace.class)),
                  elementsOf(
                      skillProgresses,
                      SkillProgress::getId,
                      AssociationUtils.getIdsOf(
                          associations,
                          EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL,
                          SkillProgress.class)),
                  elementsOf(
                      declaredExperiences,
                      DeclaredExperience::getId,
                      AssociationUtils.getIdsOf(
                          associations,
                          EAssociationType.DECLARED_ACTIVITY_DECLARED_EXPERIENCE,
                          DeclaredExperience.class)));
            })
        .toList();
  }

  private static List<Association> associationsOf(
      DeclaredActivity declaredActivity, List<Association> associations) {
    return associations.stream()
        .filter(
            association ->
                declaredActivity
                    .getId()
                    .equals(
                        association
                            .getAssociationType()
                            .idExtractorFor(DeclaredActivity.class)
                            .apply(association)))
        .toList();
  }

  private static <T> List<T> elementsOf(List<T> elements, Function<T, UUID> idOf, List<UUID> ids) {
    return elements.stream().filter(element -> ids.contains(idOf.apply(element))).toList();
  }

  @Override
  public DeclaredActivityAssociationsData getAssociationsDetails(
      List<Trace> traces,
      List<SkillProgress> skillProgresses,
      List<DeclaredExperience> declaredExperiences,
      List<SubActivityAssociations> subAssociations,
      List<SubActivityOverviewData> subActivities) {
    var subAssociationsBySubActivityId =
        subAssociations.stream()
            .collect(
                Collectors.toMap(SubActivityAssociations::getSubActivityId, Function.identity()));
    var orderedSubAssociations =
        subActivities.stream()
            .map(
                subActivity ->
                    subAssociationsBySubActivityId.getOrDefault(
                        subActivity.id(), SubActivityAssociations.empty(subActivity.id())))
            .toList();

    var skillProgressDetails =
        enrichSkillProgresses(
            Stream.concat(
                    Stream.of(skillProgresses),
                    orderedSubAssociations.stream()
                        .map(SubActivityAssociations::getSkillProgresses))
                .flatMap(List::stream)
                .toList());
    var skillProgressDetailsById =
        skillProgressDetails.stream()
            .collect(
                Collectors.toMap(
                    details -> details.skillProgress().getId(),
                    Function.identity(),
                    (first, second) -> first));

    return new DeclaredActivityAssociationsData(
        traces,
        detailsOf(skillProgresses, skillProgressDetailsById),
        declaredExperiences,
        orderedSubAssociations.stream()
            .map(
                subAssociation ->
                    new SubActivityAssociationsData(
                        subAssociation.getSubActivityId(),
                        subAssociation.getTraces(),
                        detailsOf(subAssociation.getSkillProgresses(), skillProgressDetailsById),
                        subAssociation.getDeclaredExperiences()))
            .toList());
  }

  private static List<SkillProgressDetails> detailsOf(
      List<SkillProgress> skillProgresses, Map<UUID, SkillProgressDetails> detailsById) {
    return skillProgresses.stream()
        .map(skillProgress -> detailsById.get(skillProgress.getId()))
        .toList();
  }

  private List<SkillProgressDetails> enrichSkillProgresses(List<SkillProgress> skillProgresses) {
    return skillProgresses.isEmpty()
        ? List.of()
        : skillProgressService.getSkillProgressDetails(skillProgresses);
  }

  @Override
  public DeclaredActivity subscribe(UUID activityId, LocalDate startDate, LocalDate endDate) {
    return subscribe(UUID.randomUUID(), activityId, startDate, endDate);
  }

  @Override
  public DeclaredActivity subscribe(
      UUID declaredActivityId, UUID activityId, LocalDate startDate, LocalDate endDate) {
    Student student = loggedInUserService.getLoggedInStudent();
    Activity activity = activityService.getActivityById(activityId);

    if (activity.isSubActivity()) {
      throw new SubActivityOperationNotAllowedException();
    }

    if (activity.getStatus() == EActivityStatus.UNPUBLISHED) {
      throw new ActivityUnpublishedException();
    }

    validateActivityDates(startDate, endDate, Instant.now());

    var existingDeclaredActivity = declaredActivityRepository.findByActivity(student, activity);
    if (existingDeclaredActivity.filter(da -> !da.isUnsubscribed()).isPresent()) {
      throw new DeclaredActivityAlreadyExistException();
    }

    var declaredActivity =
        existingDeclaredActivity.orElse(
            DeclaredActivity.create(
                declaredActivityId, student, activity, null, null, startDate, endDate, null));

    declaredActivity.setUnsubscribedAt(null);
    declaredActivity.setStartDate(startDate);
    declaredActivity.setEndDate(endDate);

    var savedDeclaredActivity = declaredActivityRepository.save(declaredActivity);
    createMissingSubDeclaredActivitiesOf(declaredActivity);
    return savedDeclaredActivity;
  }

  private void createMissingSubDeclaredActivitiesOf(DeclaredActivity mainDeclaredActivity) {
    var mainActivityId = mainDeclaredActivity.getActivity().getId();
    var subActivities = activityService.getSubActivitiesOf(mainActivityId);
    if (subActivities.isEmpty()) {
      return;
    }

    createMissingSubDeclaredActivities(
        List.of(mainDeclaredActivity),
        subActivities,
        declaredActivityRepository.findAllByStudentAndMainActivityIds(
            mainDeclaredActivity.getStudent(), List.of(mainActivityId), enrolledStudentGraph()));
  }

  @Override
  public void unsubscribeMultiple(List<UUID> activityIds) {
    Student student = loggedInUserService.getLoggedInStudent();

    List<DeclaredActivity> declaredActivities =
        declaredActivityRepository.findAllByActivityIdAndStudent(
            activityIds,
            student,
            FetchGraph.init().add("activity").fetch("author").root().add("student").fetch("user"));

    if (!declaredActivities.stream()
        .map(declaredActivity -> declaredActivity.getActivity().getId())
        .collect(Collectors.toSet())
        .containsAll(activityIds)) {
      throw new DeclaredActivityNotFoundException();
    }

    var activitiesToUnsubscribe =
        declaredActivities.stream()
            .filter(declaredActivity -> !declaredActivity.isUnsubscribed())
            .toList();

    if (activitiesToUnsubscribe.isEmpty()) {
      return;
    }

    feedbackService.deletePendingFeedbacks(
        activitiesToUnsubscribe.stream().map(DeclaredActivity::getId).toList());

    var unsubscribedAt = Instant.now();
    activitiesToUnsubscribe.forEach(
        declaredActivity -> declaredActivity.unsubscribe(unsubscribedAt));

    declaredActivityRepository.saveAll(activitiesToUnsubscribe);
  }

  @Override
  public void finish(UUID declaredActivityId) {
    DeclaredActivity declaredActivity = fetchOwnMainDeclaredActivity(declaredActivityId);

    if (declaredActivity.isUnsubscribed()) {
      throw new DeclaredActivityUnsubscribedException();
    }

    if (declaredActivity.getStartedAt().isEmpty()) {
      throw new DeclaredActivityHasNotStartedException();
    }

    if (declaredActivity.getFinishedAt().isPresent()) {
      throw new DeclaredActivityAlreadyFinishedException();
    }

    declaredActivity.setFinishedAt(Instant.now());

    declaredActivityRepository.save(declaredActivity);
  }

  @Override
  public void submitForAssessment(UUID declaredActivityId) {
    DeclaredActivity declaredActivity = fetchOwnMainDeclaredActivity(declaredActivityId);

    if (declaredActivity.isUnsubscribed()) {
      throw new DeclaredActivityUnsubscribedException();
    }

    if (!getDeclaredActivityStatus(declaredActivity).isOngoing()) {
      throw new DeclaredActivityLockedException();
    }

    if (declaredActivity
        .getActivity()
        .getAssessment()
        .filter(assessment -> !assessment.isEmpty())
        .isEmpty()) {
      throw new ActivityAssessmentException("The activity does not expect an assessment");
    }

    var requestedAt = Instant.now();
    declaredActivity.setSubmittedAt(requestedAt);
    declaredActivity.setAssessment(DeclaredActivityAssessment.requested(requestedAt));
    declaredActivityRepository.save(declaredActivity);

    notificationService.notifyAll(
        activityAuthorizationService
            .getStaffsWithRight(declaredActivity.getActivity().getId(), EActivityRight.EVALUATION)
            .stream()
            .map(staff -> new AssessmentRequestNotification(staff.getUser(), declaredActivity))
            .toList());
  }

  @Override
  public void updateReflection(UUID declaredActivityId, String reflection) {
    DeclaredActivity declaredActivity = fetchOwnMainDeclaredActivity(declaredActivityId);
    if (declaredActivity.isUnsubscribed()) {
      throw new DeclaredActivityUnsubscribedException();
    }
    if (declaredActivity.getFinishedAt().isPresent()) {
      throw new DeclaredActivityAlreadyFinishedException();
    }
    if (!declaredActivity.getActivity().isEnableReflection()) {
      throw new UserNotAuthorizedException();
    }
    if (!getDeclaredActivityStatus(declaredActivity).isOngoing()) {
      throw new DeclaredActivityLockedException();
    }

    validateOptionalEnrichedTextMaxLength("reflection", reflection, RICH_TEXT_STORED_LENGTH);

    declaredActivity.setReflection(reflection);

    if (declaredActivity.getStartedAt().isEmpty()) {
      declaredActivity.setStartedAt(Instant.now());
    }
    declaredActivityRepository.save(declaredActivity);
  }

  @Override
  public void sendAssessment(
      UUID declaredActivityId, String comment, Integer grade, Boolean validation) {
    Staff staff = loggedInUserService.getLoggedInStaff();
    DeclaredActivity declaredActivity = fetchDeclaredActivityAsEvaluator(staff, declaredActivityId);

    DeclaredActivityAssessment currentAssessment = assessmentOf(declaredActivity);
    boolean alreadySent = currentAssessment.isSent();

    Instant now = Instant.now();
    DeclaredActivityAssessment assessment =
        alreadySent
            ? currentAssessment.modify(comment, grade, validation, now, staff)
            : currentAssessment.send(comment, grade, validation, now, staff);

    ActivityAssessment setup = requireAssessmentSetup(declaredActivity.getActivity());
    validateAssessment(setup, assessment);
    requireCompleteAssessment(setup, assessment);

    declaredActivity.setAssessment(assessment);

    if (declaredActivity.getFinishedAt().isEmpty()) {
      declaredActivity.setFinishedAt(now);
    }

    declaredActivityRepository.save(declaredActivity);

    User studentUser = declaredActivity.getStudent().getUser();

    Instant lastVersionAt =
        currentAssessment.modifiedAt() != null
            ? currentAssessment.modifiedAt()
            : currentAssessment.assessedAt();

    Instant consultedAt = currentAssessment.studentConsultedAt();

    boolean isConsulted = consultedAt != null && consultedAt.isAfter(lastVersionAt);

    if (!alreadySent) {
      notificationService.notify(new AssessmentSentNotification(studentUser, declaredActivity));
      statisticEventEmitter.emit(
          EStatisticEventType.ASSESSMENT_SUBMITTED,
          staff.getUser(),
          EUserCategory.STAFF,
          "DECLARED_ACTIVITY",
          declaredActivity.getId());
    } else if (isConsulted) {
      notificationService.notify(new AssessmentModifiedNotification(studentUser, declaredActivity));
    }
    log.debug(
        "Assessment modified before student [{}] consulted previous version - no notification"
            + " sent for declared activity [{}]",
        declaredActivityId,
        declaredActivity.getStudent().getId());
  }

  private DeclaredActivity fetchDeclaredActivityAsEvaluator(Staff staff, UUID declaredActivityId) {
    DeclaredActivity declaredActivity =
        declaredActivityRepository
            .findById(declaredActivityId)
            .orElseThrow(DeclaredActivityNotFoundException::new);

    activityService.requireMainActivity(declaredActivity.getActivity());
    activityAuthorizationService.checkRight(
        staff, declaredActivity.getActivity().getId(), EActivityRight.EVALUATION);

    return declaredActivity;
  }

  private void consultSentAssessmentByStudent(DeclaredActivity declaredActivity) {
    declaredActivity
        .getAssessment()
        .filter(DeclaredActivityAssessment::isSent)
        .ifPresent(
            assessment -> {
              declaredActivity.setAssessment(assessment.consultByStudent(Instant.now()));
              declaredActivityRepository.save(declaredActivity);
            });
  }

  private DeclaredActivityAssessment openAssessmentByStaff(DeclaredActivity declaredActivity) {
    DeclaredActivityAssessment assessment = assessmentOf(declaredActivity);
    if (assessment.isOpenedByStaff()) {
      return assessment;
    }

    DeclaredActivityAssessment openedAssessment = assessment.openByStaff(Instant.now());
    declaredActivity.setAssessment(openedAssessment);
    declaredActivityRepository.save(declaredActivity);
    return openedAssessment;
  }

  private DeclaredActivityAssessment assessmentOf(DeclaredActivity declaredActivity) {
    return declaredActivity
        .getAssessment()
        .orElseGet(
            () ->
                DeclaredActivityAssessment.requested(
                    declaredActivity.getSubmittedAt().orElse(null)));
  }

  private ActivityAssessment requireAssessmentSetup(Activity activity) {
    return activity
        .getAssessment()
        .filter(activityAssessment -> !activityAssessment.isEmpty())
        .orElseThrow(
            () -> new ActivityAssessmentException("This activity does not expect an assessment"));
  }

  private void requireCompleteAssessment(
      ActivityAssessment setup, DeclaredActivityAssessment assessment) {
    if (setup.isCommentRequired()) {
      requireNotBlankAndMaxLength("comment", assessment.comment(), RICH_TEXT_LENGTH);
    }
    if (setup.isGradeEnabled()) {
      requireNotNull("grade", assessment.grade());
    }
    if (setup.isValidationEnabled()) {
      requireNotNull("validation", assessment.validation());
    }
  }

  private void validateAssessment(ActivityAssessment setup, DeclaredActivityAssessment assessment) {
    validateOptionalTextMaxLength("comment", assessment.comment(), RICH_TEXT_LENGTH);

    if (assessment.comment() != null && !setup.isCommentEnabled()) {
      throw new ActivityAssessmentException("This activity does not expect an assessment comment");
    }
    if (assessment.validation() != null && !setup.isValidationEnabled()) {
      throw new ActivityAssessmentException(
          "This activity does not expect an assessment validation");
    }
    if (assessment.grade() != null) {
      if (!setup.isGradeEnabled()) {
        throw new ActivityAssessmentException("This activity does not expect an assessment grade");
      }
      if (assessment.grade() < MIN_ASSESSMENT_GRADE || assessment.grade() > setup.grade()) {
        throw new ActivityAssessmentException(
            "The assessment grade must be between %d and %d"
                .formatted(MIN_ASSESSMENT_GRADE, setup.grade()));
      }
    }
  }

  @Override
  public DeclaredActivityDetailsData getDeclaredActivityDetails(UUID declaredActivityId) {
    DeclaredActivity declaredActivity = fetchOwnMainDeclaredActivity(declaredActivityId);

    consultSentAssessmentByStudent(declaredActivity);

    var subActivities =
        activityService.getSubActivityOverviews(declaredActivity.getActivity().getId());
    List<FeedbackData> feedbacks =
        feedbackRepository.findAllByDeclaredActivityId(declaredActivityId).stream()
            .map(
                feedback ->
                    feedbackService.getStudentFeedbackDetails(
                        declaredActivity.getStudent().getUser(), feedback, subActivities))
            .toList();
    return new DeclaredActivityDetailsData(declaredActivity, subActivities, feedbacks);
  }

  @Override
  public SubDeclaredActivityDetailsData getSubActivityDetails(
      UUID declaredActivityId, UUID subActivityId) {
    var declaredActivity = fetchOwnMainDeclaredActivity(declaredActivityId);
    var subActivity = activityService.getActivityById(subActivityId);
    var mainActivityId = declaredActivity.getActivity().getId();
    if (subActivity.getMainActivityId().filter(mainActivityId::equals).isEmpty()) {
      throw new ActivityNotFoundException();
    }

    var subDeclaredActivity =
        declaredActivityRepository
            .findByActivity(declaredActivity.getStudent(), subActivity)
            .orElseThrow(DeclaredActivityNotFoundException::new);

    return new SubDeclaredActivityDetailsData(subDeclaredActivity.getId(), subActivity);
  }

  @Override
  public DeclaredActivityAssessmentDetailsData getAssessmentDetails(UUID declaredActivityId) {
    Staff staff = loggedInUserService.getLoggedInStaff();
    var graph =
        FetchGraph.init()
            .add("student")
            .fetch("user")
            .root()
            .add("activity")
            .fetch("author")
            .fetch("files");

    DeclaredActivity declaredActivity =
        declaredActivityRepository
            .findById(declaredActivityId, graph)
            .orElseThrow(DeclaredActivityNotFoundException::new);

    activityService.requireMainActivity(declaredActivity.getActivity());
    activityAuthorizationService.checkRight(
        staff, declaredActivity.getActivity().getId(), EActivityRight.EVALUATION);

    if (declaredActivity.getSubmittedAt().isEmpty()) {
      throw new DeclaredActivityNotFoundException();
    }

    DeclaredActivityAssessment assessment = openAssessmentByStaff(declaredActivity);

    var subActivities =
        activityService.getSubActivityOverviews(declaredActivity.getActivity().getId());
    return new DeclaredActivityAssessmentDetailsData(
        declaredActivity,
        subActivities,
        getAssociations(declaredActivity, subActivities),
        assessment.status());
  }

  private DeclaredActivityAssociationsData getAssociations(
      DeclaredActivity declaredActivity, List<SubActivityOverviewData> subActivities) {
    var associations =
        associationService.getAllOf(
            declaredActivity.getId(),
            DeclaredActivity.class,
            List.of(
                EAssociationType.DECLARED_ACTIVITY_TRACE,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_EXPERIENCE));

    List<Trace> traces =
        traceService.findAllTracesById(
            AssociationUtils.getIdsOf(
                associations, EAssociationType.DECLARED_ACTIVITY_TRACE, Trace.class));
    List<SkillProgress> skillProgresses =
        skillProgressService.findAllSkillProgressesByIds(
            AssociationUtils.getIdsOf(
                associations,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL,
                SkillProgress.class));
    List<DeclaredExperience> declaredExperiences =
        declaredExperienceService.findAllByIds(
            AssociationUtils.getIdsOf(
                associations,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_EXPERIENCE,
                DeclaredExperience.class));

    return getAssociationsDetails(
        traces,
        skillProgresses,
        declaredExperiences,
        getSubAssociationsOf(declaredActivity),
        subActivities);
  }

  private void validateActivityDates(LocalDate startDate, LocalDate endDate, Instant subscribedAt) {

    if ((startDate == null) != (endDate == null)) {
      throw new DeclaredActivityDatesException();
    }

    if (startDate != null) {

      validateDateOrder(startDate, endDate);

      LocalDate subscriptionDate = subscribedAt.atZone(ZoneId.systemDefault()).toLocalDate();

      if (startDate.isBefore(subscriptionDate)) {
        throw new DeclaredActivityStartDateBeforeSubscriptionException();
      }
    }
  }

  @Override
  public void updateDeclaredActivity(
      UUID declaredActivityId, LocalDate startDate, LocalDate endDate, Boolean valorized) {

    log.debug("Fetching DeclaredActivity with id: {}", declaredActivityId);
    var declaredActivity = fetchOwnMainDeclaredActivity(declaredActivityId);

    if (declaredActivity.isUnsubscribed()) {
      throw new DeclaredActivityUnsubscribedException();
    }

    if (!getDeclaredActivityStatus(declaredActivity).isOngoing()) {
      throw new DeclaredActivityLockedException();
    }

    if (startDate != null || endDate != null) {
      validateActivityDates(startDate, endDate, declaredActivity.getCreatedAt());
      declaredActivity.setStartDate(startDate);
      declaredActivity.setEndDate(endDate);
    }

    if (valorized != null) {
      declaredActivity.setValorized(valorized);
    }

    declaredActivityRepository.save(declaredActivity);
  }

  @Override
  public PagedResult<DeclaredActivity> searchDeclaredActivity(
      String keyword, PageCriteria pageCriteria) {
    var student = loggedInUserService.getLoggedInStudent();
    var graph = FetchGraph.init().fetch("activity");
    return declaredActivityRepository.findAllByStudent(student, keyword, pageCriteria, graph);
  }

  @Override
  public List<DeclaredActivity> findAllDeclaredActivitiesByIds(List<UUID> ids) {
    return declaredActivityRepository.findAllById(ids);
  }

  @Override
  public DeclaredActivity fetchActivityAndCheckLoggedInStudentAuthorization(
      UUID declaredActivityId) {
    Student student = loggedInUserService.getLoggedInStudent();
    var graph =
        FetchGraph.init()
            .add("student")
            .fetch("user")
            .root()
            .add("activity")
            .fetch("author")
            .fetch("files");

    DeclaredActivity declaredActivity =
        declaredActivityRepository
            .findById(declaredActivityId, graph)
            .orElseThrow(DeclaredActivityNotFoundException::new);

    if (!declaredActivity.getStudent().equals(student)) {
      throw new UserNotAuthorizedException();
    }
    return declaredActivity;
  }

  @Override
  public DeclaredActivity fetchOwnMainDeclaredActivity(UUID declaredActivityId) {
    var declaredActivity = fetchActivityAndCheckLoggedInStudentAuthorization(declaredActivityId);
    activityService.requireMainActivity(declaredActivity.getActivity());
    return declaredActivity;
  }

  @Override
  public boolean areDeclaredActivitiesUnlocked(List<UUID> declaredActivityIds) {
    if (declaredActivityIds.isEmpty()) {
      return true;
    }

    return getDeclaredActivityStatus(findAllDeclaredActivitiesByIds(declaredActivityIds))
        .values()
        .stream()
        .noneMatch(this::isSubmittedOrFinished);
  }

  @Override
  public void checkDeclaredActivitiesUnlocked(List<UUID> declaredActivityIds) {
    if (!areDeclaredActivitiesUnlocked(declaredActivityIds)) {
      throw new DeclaredActivityLockedException();
    }
  }

  @Override
  public EDeclaredActivityStatus getDeclaredActivityStatus(DeclaredActivity declaredActivity) {
    return getDeclaredActivityStatus(List.of(declaredActivity)).get(declaredActivity);
  }

  @Override
  public Map<DeclaredActivity, EDeclaredActivityStatus> getDeclaredActivityStatus(
      List<DeclaredActivity> declaredActivities) {
    var mainDeclaredActivityById = getMainDeclaredActivitiesOf(declaredActivities);
    var idsWithFeedback =
        new HashSet<>(
            findFeedbackPresenceByDeclaredActivityId(
                declaredActivities.stream()
                    .map(declaredActivity -> mainOf(declaredActivity, mainDeclaredActivityById))
                    .map(DeclaredActivity::getId)
                    .distinct()
                    .toList()));

    return declaredActivities.stream()
        .collect(
            Collectors.toMap(
                Function.identity(),
                declaredActivity -> {
                  var mainDeclaredActivity = mainOf(declaredActivity, mainDeclaredActivityById);
                  var hasActiveFeedback = idsWithFeedback.contains(mainDeclaredActivity.getId());
                  return getDeclaredActivityStatus(mainDeclaredActivity, hasActiveFeedback);
                },
                (first, second) -> first));
  }

  private static DeclaredActivity mainOf(
      DeclaredActivity declaredActivity, Map<UUID, DeclaredActivity> mainDeclaredActivityById) {
    return mainDeclaredActivityById.getOrDefault(declaredActivity.getId(), declaredActivity);
  }

  private EDeclaredActivityStatus getDeclaredActivityStatus(
      DeclaredActivity declaredActivity, boolean hasActiveFeedback) {
    if (declaredActivity.isUnsubscribed()) {
      return EDeclaredActivityStatus.UNSUBSCRIBED;
    }

    if (declaredActivity.getFinishedAt().isPresent()) {
      return EDeclaredActivityStatus.COMPLETED;
    }

    if (declaredActivity.getSubmittedAt().isPresent()) {
      return EDeclaredActivityStatus.SUBMITTED_FOR_ASSESSMENT;
    }

    if (hasActiveFeedback) {
      return EDeclaredActivityStatus.SUBMITTED_FOR_FEEDBACK;
    }

    if (declaredActivity.getStartedAt().isPresent()
        && declaredActivity.getStartedAt().get().isBefore(Instant.now())) {
      return EDeclaredActivityStatus.IN_PROGRESS;
    }

    return EDeclaredActivityStatus.SUBSCRIBED;
  }

  private List<UUID> findFeedbackPresenceByDeclaredActivityId(List<UUID> declaredActivityIds) {
    if (declaredActivityIds.isEmpty()) {
      return List.of();
    }

    return feedbackRepository.findDeclaredActivityIdsHavingActiveFeedbacks(declaredActivityIds);
  }

  @Override
  public int countEnrolledStudents(Activity activity) {
    activityService.requireMainActivity(activity);
    return declaredActivityRepository.countEnrolledByActivity(activity);
  }

  @Override
  public int countUnsubscriptionsSince(Activity activity, Instant since) {
    activityService.requireMainActivity(activity);
    return declaredActivityRepository.countUnsubscribedByActivitySince(activity, since);
  }

  @Override
  public List<DeclaredActivity> getEnrolledStudents(Activity activity) {
    activityService.requireMainActivity(activity);
    return declaredActivityRepository.findAllEnrolledByActivity(activity, enrolledStudentGraph());
  }

  @Override
  public List<DeclaredActivity> getEnrolledStudentsNotViewedSince(
      Activity activity, Instant since) {
    activityService.requireMainActivity(activity);
    return declaredActivityRepository.findAllEnrolledNotViewedSince(
        activity, since, enrolledStudentGraph());
  }

  private static FetchGraph enrolledStudentGraph() {
    return FetchGraph.init().add("student").fetch("user").root().add("activity").fetch("author");
  }

  @Override
  public List<UUID> getEnrolledStudentIds(Activity activity) {
    activityService.requireMainActivity(activity);
    return declaredActivityRepository.findEnrolledStudentIdsByActivity(activity);
  }

  @Override
  public boolean isEnrolled(Activity activity, Student student) {
    return declaredActivityRepository
        .findByStudentIdAndActivityId(
            student.getId(), activity.getMainActivityId().orElse(activity.getId()))
        .filter(declaredActivity -> !declaredActivity.isUnsubscribed())
        .isPresent();
  }

  @Override
  public void delete(UUID declaredActivityId) {
    DeclaredActivity declaredActivity = fetchOwnMainDeclaredActivity(declaredActivityId);

    if (!declaredActivity.isUnsubscribed()) {
      throw new DeclaredActivityNotUnsubscribedException();
    }

    deleteSubDeclaredActivities(
        declaredActivityRepository.findAllByStudentAndMainActivityIds(
            declaredActivity.getStudent(),
            List.of(declaredActivity.getActivity().getId()),
            enrolledStudentGraph()));

    var feedbackIds =
        feedbackRepository.findAllByDeclaredActivityId(declaredActivityId).stream()
            .map(Feedback::getId)
            .toList();

    associationService.deleteAllOf(List.of(declaredActivityId), DeclaredActivity.class);
    notificationService.deleteNotificationsOf(ENotificationType.ASK_FOR_FEEDBACK, feedbackIds);
    notificationService.deleteNotificationsOf(
        ENotificationType.ASSESSMENT_SENT, List.of(declaredActivityId));
    notificationService.deleteNotificationsOf(
        ENotificationType.ASSESSMENT_MODIFIED, List.of(declaredActivityId));
    feedbackService.deleteByDeclaredActivityId(declaredActivity);
    declaredActivityRepository.removeFromDatabase(declaredActivity);

    log.debug(
        "Deleted the declared activity {} of student {} with its associations, notifications"
            + " and feedbacks",
        declaredActivityId,
        declaredActivity.getStudent().getId());
  }

  @Override
  public void deleteAllOfActivity(Activity activity) {
    var graph =
        FetchGraph.init().add("student").fetch("user").root().add("activity").fetch("author");
    var declaredActivities = declaredActivityRepository.findAllByActivity(activity, graph);

    if (declaredActivities.isEmpty()) {
      return;
    }

    var declaredActivityIds = declaredActivities.stream().map(DeclaredActivity::getId).toList();
    var feedbackIds = feedbackService.deleteAllOfDeclaredActivities(declaredActivityIds);

    associationService.deleteAllOf(declaredActivityIds, DeclaredActivity.class);
    notificationService.deleteNotificationsOf(ENotificationType.ASK_FOR_FEEDBACK, feedbackIds);
    notificationService.deleteNotificationsOf(
        ENotificationType.ACTIVITY_MODIFIED, declaredActivityIds);
    notificationService.deleteNotificationsOf(
        ENotificationType.ASSESSMENT_SENT, declaredActivityIds);
    notificationService.deleteNotificationsOf(
        ENotificationType.ASSESSMENT_MODIFIED, declaredActivityIds);
    declaredActivityRepository.removeAllFromDatabase(declaredActivities);

    log.debug(
        "Deleted the {} declared activities of activity {} with their associations, notifications"
            + " and feedbacks",
        declaredActivities.size(),
        activity.getId());
  }

  @Override
  public void createAllOfSubActivities(List<Activity> subActivities) {
    if (subActivities.stream().anyMatch(subActivity -> !subActivity.isSubActivity())) {
      throw new SubActivityRequiredException();
    }

    if (subActivities.isEmpty()) {
      return;
    }

    var mainActivityIds =
        subActivities.stream()
            .map(subActivity -> subActivity.getMainActivityId().orElseThrow())
            .distinct()
            .toList();
    var subActivityIds = subActivities.stream().map(Activity::getId).toList();

    createMissingSubDeclaredActivities(
        declaredActivityRepository.findAllByActivityIds(mainActivityIds, enrolledStudentGraph()),
        subActivities,
        declaredActivityRepository.findAllByActivityIds(subActivityIds, enrolledStudentGraph()));
  }

  private void createMissingSubDeclaredActivities(
      List<DeclaredActivity> mainDeclaredActivities,
      List<Activity> subActivities,
      List<DeclaredActivity> existingSubDeclaredActivities) {
    var existingKeys =
        existingSubDeclaredActivities.stream()
            .map(DeclaredActivityServiceImpl::keyOf)
            .collect(Collectors.toSet());
    var missingSubDeclaredActivities =
        mainDeclaredActivities.stream()
            .flatMap(
                mainDeclaredActivity ->
                    subActivities.stream()
                        .filter(subActivity -> isSubActivityOf(subActivity, mainDeclaredActivity))
                        .filter(
                            subActivity ->
                                !existingKeys.contains(
                                    new StudentActivityKey(
                                        mainDeclaredActivity.getStudent().getId(),
                                        subActivity.getId())))
                        .map(
                            subActivity ->
                                DeclaredActivity.createSubDeclaredActivity(
                                    mainDeclaredActivity.getStudent(), subActivity)))
            .toList();

    if (!missingSubDeclaredActivities.isEmpty()) {
      declaredActivityRepository.saveAll(missingSubDeclaredActivities);
    }
  }

  private static boolean isSubActivityOf(
      Activity subActivity, DeclaredActivity mainDeclaredActivity) {
    return subActivity
        .getMainActivityId()
        .filter(mainDeclaredActivity.getActivity().getId()::equals)
        .isPresent();
  }

  @Override
  public void deleteAllOfSubActivities(List<Activity> subActivities) {
    if (subActivities.stream().anyMatch(subActivity -> !subActivity.isSubActivity())) {
      throw new SubActivityRequiredException();
    }

    deleteSubDeclaredActivities(
        declaredActivityRepository.findAllByActivityIds(
            subActivities.stream().map(Activity::getId).toList(), enrolledStudentGraph()));
  }

  private void deleteSubDeclaredActivities(List<DeclaredActivity> subDeclaredActivities) {
    if (subDeclaredActivities.isEmpty()) {
      return;
    }

    associationService.deleteAllOf(
        subDeclaredActivities.stream().map(DeclaredActivity::getId).toList(),
        DeclaredActivity.class);
    declaredActivityRepository.removeAllFromDatabase(subDeclaredActivities);
  }

  private boolean isSubmittedOrFinished(EDeclaredActivityStatus status) {
    return status == EDeclaredActivityStatus.SUBMITTED_FOR_FEEDBACK
        || status == EDeclaredActivityStatus.SUBMITTED_FOR_ASSESSMENT
        || status == EDeclaredActivityStatus.COMPLETED;
  }
}
