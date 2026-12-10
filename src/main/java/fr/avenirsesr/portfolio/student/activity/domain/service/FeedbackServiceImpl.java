package fr.avenirsesr.portfolio.student.activity.domain.service;

import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.RICH_DESCRIPTION_LENGTH;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.requireNotNull;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateOptionalEnrichedTextMaxLength;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateOptionalTextMaxLength;

import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.User;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.EUserCategory;
import fr.avenirsesr.portfolio.common.file.domain.exception.FileNotFoundException;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.common.file.domain.model.FileContent;
import fr.avenirsesr.portfolio.common.file.domain.model.FileDownload;
import fr.avenirsesr.portfolio.common.file.domain.port.input.FileResourceService;
import fr.avenirsesr.portfolio.common.security.domain.exception.UserNotAuthorizedException;
import fr.avenirsesr.portfolio.common.statistic.domain.model.enums.EStatisticEventType;
import fr.avenirsesr.portfolio.notification.domain.model.notification.AskForFeedbackNotification;
import fr.avenirsesr.portfolio.notification.domain.port.input.NotificationService;
import fr.avenirsesr.portfolio.shared.domain.port.input.LoggedInUserService;
import fr.avenirsesr.portfolio.shared.domain.port.input.StatisticEventEmitter;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityAuthorizationService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityService;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssociationsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.FeedbackDashboardData;
import fr.avenirsesr.portfolio.student.activity.domain.data.FeedbackData;
import fr.avenirsesr.portfolio.student.activity.domain.data.SubActivityAssociationsData;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityLockedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityNotFoundException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityUnsubscribedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.FeedbackInProcessException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.FeedbackMaximumIterationReachedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.FeedbackNotFoundException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.FeedbackSeenException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.FeedbackSubmittedException;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.Feedback;
import fr.avenirsesr.portfolio.student.activity.domain.model.FeedbackAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.SubActivityAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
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
import fr.avenirsesr.portfolio.student.program.domain.model.DeclaredProgram;
import fr.avenirsesr.portfolio.student.program.domain.port.input.DeclaredProgramService;
import fr.avenirsesr.portfolio.student.skill.domain.data.SkillProgressDetails;
import fr.avenirsesr.portfolio.student.skill.domain.model.SkillProgress;
import fr.avenirsesr.portfolio.student.skill.domain.port.input.SkillProgressService;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import fr.avenirsesr.portfolio.student.trace.domain.port.input.TraceService;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {
  private final FeedbackRepository feedbackRepository;
  private final DeclaredActivityRepository declaredActivityRepository;
  private final DeclaredActivityService declaredActivityService;
  private final AssociationService associationService;
  private final TraceService traceService;
  private final SkillProgressService skillProgressService;
  private final DeclaredExperienceService declaredExperienceService;
  private final DeclaredProgramService declaredProgramService;
  private final LoggedInUserService loggedInUserService;
  private final NotificationService notificationService;
  private final ActivityService activityService;
  private final FileResourceService fileResourceService;
  private final ActivityAuthorizationService activityAuthorizationService;
  private final StatisticEventEmitter statisticEventEmitter;

  private FeedbackAssociations getAssociations(DeclaredActivity mainDeclaredActivity) {
    var allAssociations =
        associationService.getAllOf(
            mainDeclaredActivity.getId(),
            DeclaredActivity.class,
            List.of(
                EAssociationType.DECLARED_ACTIVITY_TRACE,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL,
                EAssociationType.DECLARED_ACTIVITY_DECLARED_EXPERIENCE,
                EAssociationType.DECLARED_PROGRAM_DECLARED_ACTIVITY));

    var traceIds =
        AssociationUtils.getIdsOf(
            allAssociations, EAssociationType.DECLARED_ACTIVITY_TRACE, Trace.class);
    var skillProgressIds =
        AssociationUtils.getIdsOf(
            allAssociations,
            EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL,
            SkillProgress.class);
    var declaredExperiencesIds =
        AssociationUtils.getIdsOf(
            allAssociations,
            EAssociationType.DECLARED_ACTIVITY_DECLARED_EXPERIENCE,
            DeclaredExperience.class);
    var declaredProgrammesIds =
        AssociationUtils.getIdsOf(
            allAssociations,
            EAssociationType.DECLARED_PROGRAM_DECLARED_ACTIVITY,
            DeclaredProgram.class);

    List<Trace> traces = traceService.findAllTracesById(traceIds);
    List<SkillProgress> skillProgresses =
        skillProgressService.findAllSkillProgressesByIds(skillProgressIds);
    List<DeclaredExperience> declaredExperiences =
        declaredExperienceService.findAllByIds(declaredExperiencesIds);
    List<DeclaredProgram> declaredPrograms =
        declaredProgramService.findAllByIds(declaredProgrammesIds);
    return new FeedbackAssociations(
        traces,
        skillProgresses,
        declaredExperiences,
        declaredPrograms,
        getSubAssociations(mainDeclaredActivity));
  }

  private List<SubActivityAssociations> getSubAssociations(DeclaredActivity mainDeclaredActivity) {
    List<DeclaredActivity> subDeclaredActivities =
        declaredActivityService
            .getSubDeclaredActivitiesOf(List.of(mainDeclaredActivity))
            .getOrDefault(mainDeclaredActivity.getId(), List.of());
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
              return new SubActivityAssociations(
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
    var idSet = Set.copyOf(ids);
    return elements.stream().filter(element -> idSet.contains(idOf.apply(element))).toList();
  }

  private DeclaredActivityAssociationsData toAssociationsData(
      FeedbackAssociations associations, List<SubActivityOverviewData> subActivities) {
    var keptBySubActivityId =
        associations.subAssociations().stream()
            .collect(Collectors.toMap(SubActivityAssociations::subActivityId, Function.identity()));
    var subAssociations =
        subActivities.stream()
            .map(
                subActivity ->
                    keptBySubActivityId.getOrDefault(
                        subActivity.id(),
                        new SubActivityAssociations(
                            subActivity.id(), List.of(), List.of(), List.of())))
            .toList();

    var skillProgressDetails =
        enrichSkillProgresses(
            Stream.concat(
                    Stream.of(associations.skillProgresses()),
                    subAssociations.stream().map(SubActivityAssociations::skillProgresses))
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
        associations.traces(),
        detailsOf(associations.skillProgresses(), skillProgressDetailsById),
        associations.declaredExperiences(),
        subAssociations.stream()
            .map(
                subAssociation ->
                    new SubActivityAssociationsData(
                        subAssociation.subActivityId(),
                        subAssociation.traces(),
                        detailsOf(subAssociation.skillProgresses(), skillProgressDetailsById),
                        subAssociation.declaredExperiences()))
            .toList());
  }

  private static List<SkillProgressDetails> detailsOf(
      List<SkillProgress> skillProgresses, Map<UUID, SkillProgressDetails> detailsById) {
    return skillProgresses.stream()
        .map(skillProgress -> detailsById.get(skillProgress.getId()))
        .toList();
  }

  @Override
  public Feedback createFeedback(UUID declaredActivityId) {
    DeclaredActivity declaredActivity =
        declaredActivityService.fetchOwnMainDeclaredActivity(declaredActivityId);

    if (declaredActivity.isUnsubscribed()) {
      throw new DeclaredActivityUnsubscribedException();
    }

    if (declaredActivityService.getDeclaredActivityStatus(declaredActivity)
        == EDeclaredActivityStatus.SUBMITTED_FOR_ASSESSMENT) {
      throw new DeclaredActivityLockedException();
    }

    validateOptionalEnrichedTextMaxLength(
        "reflexion", declaredActivity.getReflection(), RICH_DESCRIPTION_LENGTH);

    List<Feedback> existingFeedbacks =
        feedbackRepository.findAllByDeclaredActivityId(declaredActivityId);

    if (!existingFeedbacks.isEmpty()) {
      Feedback lastFeedback = existingFeedbacks.getFirst();
      switch (lastFeedback.getStatus()) {
        case IN_PROCESS -> throw new FeedbackInProcessException();
        case NEW -> {
          FeedbackAssociations associations = getAssociations(declaredActivity);

          lastFeedback.setReflexion(declaredActivity.getReflection());
          lastFeedback.setAssociations(associations);

          return feedbackRepository.save(lastFeedback);
        }
        case SUBMITTED, SEEN -> {
          int maxIterations = declaredActivity.getActivity().getFeedbackAllowedIterations();
          if (maxIterations != -1 && existingFeedbacks.size() >= maxIterations) {
            throw new FeedbackMaximumIterationReachedException();
          }
        }
      }
    }

    FeedbackAssociations associations = getAssociations(declaredActivity);
    int iteration = existingFeedbacks.size() + 1;

    Feedback feedback =
        Feedback.create(
            declaredActivity, declaredActivity.getReflection(), associations, iteration);

    var savedFeedback = feedbackRepository.save(feedback);
    notificationService.notifyAll(
        activityAuthorizationService
            .getStaffsWithRight(
                savedFeedback.getDeclaredActivity().getActivity().getId(), EActivityRight.FEEDBACK)
            .stream()
            .map(staff -> new AskForFeedbackNotification(staff.getUser(), savedFeedback))
            .toList());
    statisticEventEmitter.emit(
        EStatisticEventType.FEEDBACK_REQUESTED,
        declaredActivity.getStudent().getUser(),
        EUserCategory.STUDENT,
        "FEEDBACK",
        savedFeedback.getId());

    return savedFeedback;
  }

  @Override
  public FeedbackData getFeedbackDetails(UUID feedbackId, EUserCategory userCategory) {
    var user = loggedInUserService.getLoggedInUser();
    Feedback feedback =
        feedbackRepository.findById(feedbackId).orElseThrow(FeedbackNotFoundException::new);

    return switch (userCategory) {
      case STUDENT -> getStudentFeedbackDetails(user, feedback, subActivitiesOf(feedback));
      case STAFF -> getStaffFeedbackDetails(user, feedback);
    };
  }

  private FeedbackData getStaffFeedbackDetails(User loggedInUser, Feedback feedback) {
    requireFeedbackRight(feedback);

    if (feedback.getStatus() == EFeedbackStatus.NEW) {
      feedback.setStatus(EFeedbackStatus.IN_PROCESS);
      feedbackRepository.save(feedback);
    }

    var subActivities = subActivitiesOf(feedback);
    return new FeedbackData(
        feedback.getId(),
        feedback.getCreatedAt(),
        feedback.getUpdatedAt(),
        feedback.getDeclaredActivity(),
        feedback.getReflexion().orElse(null),
        feedback.getFeedback().orElse(null),
        feedback.getStatus(),
        feedback.getIteration(),
        toAssociationsData(feedback.getAssociations(), subActivities),
        feedback.getAttachments(),
        subActivities);
  }

  @Override
  public FeedbackData getStudentFeedbackDetails(
      User loggedInUser, Feedback feedback, List<SubActivityOverviewData> subActivities) {
    if (!loggedInUser.equals(feedback.getDeclaredActivity().getStudent().getUser())) {
      throw new UserNotAuthorizedException();
    }

    if (feedback.getStatus() == EFeedbackStatus.SUBMITTED) {
      feedback.setStatus(EFeedbackStatus.SEEN);
      feedbackRepository.save(feedback);
    }

    boolean canBeViewed = feedback.getStatus() == EFeedbackStatus.SEEN;
    String feedbackText = canBeViewed ? feedback.getFeedback().orElse(null) : null;
    List<File> attachments = canBeViewed ? feedback.getAttachments() : List.of();
    return new FeedbackData(
        feedback.getId(),
        feedback.getCreatedAt(),
        feedback.getUpdatedAt(),
        feedback.getDeclaredActivity(),
        feedback.getReflexion().orElse(null),
        feedbackText,
        feedback.getStatus(),
        feedback.getIteration(),
        toAssociationsData(feedback.getAssociations(), subActivities),
        attachments,
        subActivities);
  }

  private List<SkillProgressDetails> enrichSkillProgresses(List<SkillProgress> skillProgresses) {
    return skillProgresses.isEmpty()
        ? List.of()
        : skillProgressService.getSkillProgressDetails(skillProgresses);
  }

  private List<SubActivityOverviewData> subActivitiesOf(Feedback feedback) {
    return activityService.getSubActivityOverviews(
        feedback.getDeclaredActivity().getActivity().getId());
  }

  @Override
  public void updateFeedback(UUID feedbackId, String feedback) {
    Feedback feedbackToUpdate = fetchFeedbackAndCheckFeedbackRight(feedbackId);

    if (feedbackToUpdate.getStatus() == EFeedbackStatus.SEEN) {
      throw new FeedbackSeenException();
    }

    validateOptionalTextMaxLength("feedback", feedback, RICH_DESCRIPTION_LENGTH);

    feedbackToUpdate.setFeedback(feedback);
    feedbackRepository.save(feedbackToUpdate);
  }

  @Override
  public PagedResult<Feedback> getStaffFeedbacks(
      List<EFeedbackStatus> statuses, UUID activityId, PageCriteria pageCriteria) {
    var staff = loggedInUserService.getLoggedInStaff();
    var statusArray =
        statuses == null ? new EFeedbackStatus[0] : statuses.toArray(new EFeedbackStatus[0]);
    return feedbackRepository.findByStaff(staff.getId(), activityId, pageCriteria, statusArray);
  }

  @Override
  public List<Feedback> getFeedbacksByActivity(UUID activityId) {
    var staff = loggedInUserService.getLoggedInStaff();

    return feedbackRepository.findLatestFeedbacksByStaffAndActivityForEachStudent(
        staff.getId(), activityId);
  }

  @Override
  public List<Feedback> getFeedbackHistory(UUID declaredActivityId) {
    Staff loggedInStaff = loggedInUserService.getLoggedInStaff();
    DeclaredActivity declaredActivity =
        declaredActivityRepository
            .findById(declaredActivityId)
            .orElseThrow(DeclaredActivityNotFoundException::new);

    activityService.requireMainActivity(declaredActivity.getActivity());
    activityAuthorizationService.checkRight(
        loggedInStaff, declaredActivity.getActivity().getId(), EActivityRight.FEEDBACK);
    return feedbackRepository.findAllByDeclaredActivityId(
        declaredActivityId, EFeedbackStatus.SUBMITTED, EFeedbackStatus.SEEN);
  }

  @Override
  public void submitFeedback(UUID feedbackId) {
    Feedback feedback = fetchFeedbackAndCheckFeedbackRight(feedbackId);

    if (feedback.getStatus() == EFeedbackStatus.SUBMITTED
        || feedback.getStatus() == EFeedbackStatus.SEEN) {
      throw new FeedbackSubmittedException();
    }

    requireNotNull("feedback", feedback.getFeedback().orElse(null));

    feedback.setStatus(EFeedbackStatus.SUBMITTED);
    feedbackRepository.save(feedback);
    statisticEventEmitter.emit(
        EStatisticEventType.FEEDBACK_SUBMITTED,
        loggedInUserService.getLoggedInStaff().getUser(),
        EUserCategory.STAFF,
        "FEEDBACK",
        feedback.getId());
  }

  @Override
  public File uploadAttachment(
      UUID feedbackId, String fileName, String mimeType, long size, FileContent content) {
    Feedback feedback = fetchFeedbackAndCheckFeedbackRight(feedbackId);

    if (feedback.getStatus() == EFeedbackStatus.SEEN) {
      throw new FeedbackSeenException();
    }

    File file = fileResourceService.upload(fileName, mimeType, size, content, true);
    feedback.addAttachment(file);
    feedbackRepository.save(feedback);

    return file;
  }

  @Override
  public void deleteAttachment(UUID feedbackId, UUID attachmentId) {
    Feedback feedback = fetchFeedbackAndCheckFeedbackRight(feedbackId);

    if (feedback.getStatus() == EFeedbackStatus.SEEN) {
      throw new FeedbackSeenException();
    }

    feedback.findAttachment(attachmentId).orElseThrow(FileNotFoundException::new);
    feedback.removeAttachment(attachmentId);
    feedbackRepository.save(feedback);
    fileResourceService.delete(attachmentId);
  }

  @Override
  public FileDownload downloadAttachment(UUID feedbackId, UUID attachmentId) {
    Feedback feedback =
        feedbackRepository.findById(feedbackId).orElseThrow(FeedbackNotFoundException::new);
    User loggedInUser = loggedInUserService.getLoggedInUser();

    boolean hasFeedbackRight =
        activityAuthorizationService
            .getLoggedInStaffRights(feedback.getDeclaredActivity().getActivity().getId())
            .contains(EActivityRight.FEEDBACK);
    boolean isOwningStudent =
        loggedInUser.equals(feedback.getDeclaredActivity().getStudent().getUser())
            && (feedback.getStatus() == EFeedbackStatus.SUBMITTED
                || feedback.getStatus() == EFeedbackStatus.SEEN);

    if (!hasFeedbackRight && !isOwningStudent) {
      throw new UserNotAuthorizedException();
    }

    feedback.findAttachment(attachmentId).orElseThrow(FileNotFoundException::new);

    return fileResourceService.download(attachmentId);
  }

  private Feedback fetchFeedbackAndCheckFeedbackRight(UUID feedbackId) {
    Feedback feedback =
        feedbackRepository.findById(feedbackId).orElseThrow(FeedbackNotFoundException::new);
    requireFeedbackRight(feedback);
    return feedback;
  }

  private void requireFeedbackRight(Feedback feedback) {
    activityAuthorizationService.checkRight(
        loggedInUserService.getLoggedInStaff(),
        feedback.getDeclaredActivity().getActivity().getId(),
        EActivityRight.FEEDBACK);
  }

  @Override
  public Set<UUID> findAttachmentIdsUsedByTraceSnapshots(
      List<UUID> declaredActivityIds, List<UUID> traceIds) {
    if (declaredActivityIds.isEmpty() || traceIds.isEmpty()) {
      return Set.of();
    }

    return feedbackRepository.findAttachmentIdsUsedByTraceSnapshots(
        withMainDeclaredActivityIds(declaredActivityIds), traceIds);
  }

  private List<UUID> withMainDeclaredActivityIds(List<UUID> declaredActivityIds) {
    var mainDeclaredActivityIds =
        declaredActivityService
            .getMainDeclaredActivitiesOf(
                declaredActivityService.findAllDeclaredActivitiesByIds(declaredActivityIds))
            .values()
            .stream()
            .map(DeclaredActivity::getId);

    return Stream.concat(declaredActivityIds.stream(), mainDeclaredActivityIds).distinct().toList();
  }

  @Override
  public FeedbackDashboardData getFeedbackDashboard(UUID activityId) {
    Staff staff = loggedInUserService.getLoggedInStaff();

    var activity = activityId != null ? activityService.getActivityById(activityId) : null;
    if (activity != null) {
      activityAuthorizationService.checkRight(staff, activity.getId(), EActivityRight.FEEDBACK);
    }

    int newCount = feedbackRepository.countByStatus(staff, activity, EFeedbackStatus.NEW);
    int inProcessCount =
        feedbackRepository.countByStatus(staff, activity, EFeedbackStatus.IN_PROCESS);
    int submittedCount =
        feedbackRepository.countByStatus(staff, activity, EFeedbackStatus.SUBMITTED);
    int seenCount = feedbackRepository.countByStatus(staff, activity, EFeedbackStatus.SEEN);

    int pendingFeedbacks = newCount + inProcessCount;
    int processedFeedbacks = submittedCount + seenCount;
    int totalFeedbacks = processedFeedbacks + pendingFeedbacks;

    return new FeedbackDashboardData(
        newCount, pendingFeedbacks, processedFeedbacks, totalFeedbacks);
  }

  @Override
  public void deletePendingFeedbacks(List<UUID> declaredActivityIds) {
    if (declaredActivityIds.isEmpty()) {
      return;
    }

    List<Feedback> pendingFeedbacks =
        declaredActivityIds.stream()
            .flatMap(
                declaredActivityId ->
                    feedbackRepository
                        .findAllByDeclaredActivityId(
                            declaredActivityId, EFeedbackStatus.NEW, EFeedbackStatus.IN_PROCESS)
                        .stream())
            .toList();

    if (pendingFeedbacks.isEmpty()) {
      return;
    }

    List<UUID> attachmentIds =
        pendingFeedbacks.stream()
            .flatMap(feedback -> feedback.getAttachments().stream())
            .map(File::getId)
            .toList();

    feedbackRepository.removeAllFromDatabase(pendingFeedbacks);
    attachmentIds.forEach(fileResourceService::delete);
  }

  @Override
  public void deleteByDeclaredActivityId(DeclaredActivity declaredActivity) {
    feedbackRepository.deleteByDeclaredActivityId(declaredActivity);
  }

  @Override
  public List<UUID> deleteAllOfDeclaredActivities(List<UUID> declaredActivityIds) {
    if (declaredActivityIds.isEmpty()) {
      return List.of();
    }

    List<Feedback> feedbacks =
        declaredActivityIds.stream()
            .flatMap(
                declaredActivityId ->
                    feedbackRepository.findAllByDeclaredActivityId(declaredActivityId).stream())
            .toList();

    if (feedbacks.isEmpty()) {
      return List.of();
    }

    List<UUID> attachmentIds =
        feedbacks.stream()
            .flatMap(feedback -> feedback.getAttachments().stream())
            .map(File::getId)
            .toList();

    feedbackRepository.removeAllFromDatabase(feedbacks);
    attachmentIds.forEach(fileResourceService::delete);

    return feedbacks.stream().map(Feedback::getId).toList();
  }
}
