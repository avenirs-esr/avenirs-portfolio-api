package fr.avenirsesr.portfolio.staff.activity.domain.service;

import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.ACTIVITY_RECOMMENDED_COMPLETION_CONTEXTS;
import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.LINK_LENGTH;
import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.RICH_TEXT_STORED_LENGTH;
import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.SUMMARY_LENGTH;
import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.TITLE_LENGTH;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.requireNotBlankAndEnrichedMaxLength;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.requireNotBlankAndMaxLength;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.requireNotNull;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateDateOrder;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateOptionalTextMaxLength;
import static fr.avenirsesr.portfolio.common.validation.domain.utils.FieldValidationUtils.validateUrl;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.ACTIVITY_TITLE;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.BANNER;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.DESCRIPTION;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.FILES_AND_LINKS;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.RECOMMENDED_COMPLETION_CONTEXTS;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.SUB_ACTIVITIES;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.SUMMARY;
import static fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField.THEMATIC;

import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PageInfo;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.EUserCategory;
import fr.avenirsesr.portfolio.common.error.domain.exception.FieldValidationException;
import fr.avenirsesr.portfolio.common.error.domain.exception.SubActivityNotPublishableException;
import fr.avenirsesr.portfolio.common.error.domain.exception.UserNotFoundException;
import fr.avenirsesr.portfolio.common.error.domain.model.enums.EErrorCode;
import fr.avenirsesr.portfolio.common.file.domain.exception.FileNotFoundException;
import fr.avenirsesr.portfolio.common.file.domain.exception.FileTypeNotSupportedException;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.common.file.domain.model.FileContent;
import fr.avenirsesr.portfolio.common.file.domain.model.FileDownload;
import fr.avenirsesr.portfolio.common.file.domain.model.enums.EFileType;
import fr.avenirsesr.portfolio.common.file.domain.port.input.FileResourceService;
import fr.avenirsesr.portfolio.common.security.domain.exception.UserNotAuthorizedException;
import fr.avenirsesr.portfolio.common.statistic.domain.model.enums.EStatisticEventType;
import fr.avenirsesr.portfolio.file.domain.mapper.FileDataMapper;
import fr.avenirsesr.portfolio.notification.domain.model.notification.ActivityUpdatedNotification;
import fr.avenirsesr.portfolio.notification.domain.model.notification.parameters.ActivityModifiedParameters;
import fr.avenirsesr.portfolio.notification.domain.port.input.NotificationService;
import fr.avenirsesr.portfolio.shared.domain.port.input.LoggedInUserService;
import fr.avenirsesr.portfolio.shared.domain.port.input.StatisticEventEmitter;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityDashboardData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityPresentationData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffLibraryData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityTargetsData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityWithStudentStatusData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.InactiveStudentData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.TargetResolutionData;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityDatesException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityDraftNotFoundException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityNotFoundException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityPeriodExcludesSubActivitiesException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityTargetNotAccessibleException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityUnpublishedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityAdditionNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityDeletionNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityFieldNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityOperationNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityOrderMismatchException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityPeriodOutsideMainActivityException;
import fr.avenirsesr.portfolio.staff.activity.domain.mapper.ActivityPresentationDataMapper;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityAssessment;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityDraft;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityNode;
import fr.avenirsesr.portfolio.staff.activity.domain.model.DraftFileUpload;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityAuthorizationService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityDraftRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityViewRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.StaffActivityOverviewRepository;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityToAssessData;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.DeclaredActivityService;
import fr.avenirsesr.portfolio.user.domain.exception.UserIsNotStaffException;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.domain.port.output.client.AccessClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.GroupClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.InstitutionClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.StudentAccessScope;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.StudentRepository;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.UserPrincipalRepository;
import fr.avenirsesr.portfolio.user.infrastructure.configuration.UserPhotoDefaults;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
public class ActivityServiceImpl implements ActivityService {

  private static final Duration DURATION_FOR_LATEST = Duration.ofDays(90);
  private static final Duration DURATION_FOR_RECENT_UNSUBSCRIPTIONS = Duration.ofDays(30);
  private static final Duration DURATION_FOR_STUDENT_INACTIVITY = Duration.ofDays(30);
  private static final Set<EFileType> ALLOWED_DRAFT_FILE_TYPES =
      EnumSet.of(
          EFileType.PDF,
          EFileType.DOC,
          EFileType.DOCX,
          EFileType.ODT,
          EFileType.JPEG,
          EFileType.PNG);
  private final ActivityRepository activityRepository;
  private final ActivityDraftRepository activityDraftRepository;
  private final DeclaredActivityService declaredActivityService;
  private final LoggedInUserService loggedInUserService;
  private final StaffActivityOverviewRepository staffActivityOverviewRepository;
  private final NotificationService notificationService;
  private final FileResourceService fileResourceService;
  private final StudentRepository studentRepository;
  private final ActivityViewRepository activityViewRepository;
  private final AccessClient accessClient;
  private final UserPrincipalRepository userPrincipalRepository;
  private final ActivityAuthorizationService activityAuthorizationService;
  private final StatisticEventEmitter statisticEventEmitter;
  private final InstitutionClient institutionClient;
  private final GroupClient groupClient;

  @Override
  public Activity create(
      UUID id,
      Staff author,
      String title,
      EActivityThematic thematic,
      String summary,
      String description,
      String recommendedCompletionContexts,
      LocalDate startDate,
      LocalDate endDate,
      boolean enableReflection,
      int traceAllowedAssociations,
      int feedbackAllowedIterations,
      List<String> links) {
    requireNotBlankAndMaxLength("title", title, TITLE_LENGTH);
    requireNotNull("thematic", thematic);
    requireNotBlankAndMaxLength("summary", summary, SUMMARY_LENGTH);
    requireNotBlankAndEnrichedMaxLength("description", description, RICH_TEXT_STORED_LENGTH);
    requireNotBlankAndMaxLength(
        "recommendedCompletionContexts",
        recommendedCompletionContexts,
        ACTIVITY_RECOMMENDED_COMPLETION_CONTEXTS);
    if ((startDate == null) != (endDate == null)) {
      throw new ActivityDatesException();
    }

    if (startDate != null) {
      validateDateOrder(startDate, endDate);
    }

    var activity =
        Activity.create(
            id,
            author,
            title,
            thematic,
            summary,
            description,
            recommendedCompletionContexts,
            startDate,
            endDate,
            enableReflection,
            traceAllowedAssociations,
            feedbackAllowedIterations,
            null,
            links,
            List.of(),
            List.of(),
            List.of());
    activityRepository.save(activity);
    activityAuthorizationService.grantAllRights(activity.getId(), author);
    return activity;
  }

  @Override
  public Activity createSubActivity(
      UUID id,
      UUID previousActivityId,
      String title,
      String description,
      String recommendedCompletionContexts,
      LocalDate startDate,
      LocalDate endDate,
      int traceAllowedAssociations,
      List<String> links) {
    requireNotBlankAndMaxLength("title", title, TITLE_LENGTH);
    requireNotBlankAndEnrichedMaxLength("description", description, RICH_TEXT_STORED_LENGTH);
    validateOptionalTextMaxLength(
        "recommendedCompletionContexts",
        recommendedCompletionContexts,
        ACTIVITY_RECOMMENDED_COMPLETION_CONTEXTS);
    if ((startDate == null) != (endDate == null)) {
      throw new ActivityDatesException();
    }
    if (startDate != null) {
      validateDateOrder(startDate, endDate);
    }

    var previousActivity =
        activityRepository.findById(previousActivityId).orElseThrow(ActivityNotFoundException::new);
    var mainActivity = getMainActivityOf(previousActivity);

    var subActivity =
        Activity.createSubActivity(
            id,
            mainActivity.getAuthor(),
            mainActivity.getId(),
            previousActivity.getId(),
            title,
            description,
            recommendedCompletionContexts,
            startDate,
            endDate,
            traceAllowedAssociations,
            links,
            List.of());
    var savedSubActivity = activityRepository.save(subActivity);
    declaredActivityService.createAllOfSubActivities(List.of(subActivity));
    return savedSubActivity;
  }

  private boolean isPublishable(ActivityDraft subActivity) {
    return subActivity.getDescription().isPresent()
        && subActivity.getRecommendedCompletionContexts().isPresent();
  }

  @Override
  public Activity publish(UUID activityDraftId) {
    var staff = loggedInUserService.getLoggedInStaff();
    var draft =
        activityDraftRepository
            .findById(activityDraftId)
            .orElseThrow(ActivityDraftNotFoundException::new);
    requireMainActivity(draft);
    activityAuthorizationService.checkDraftRight(staff, activityDraftId, EActivityRight.PUBLISH);

    if (draft.getThematic().isEmpty()) {
      throw new FieldValidationException(
          EErrorCode.NOT_BLANK, "thematic must be defined to publish an activity");
    }

    if (draft.getSummary().isEmpty()) {
      throw new FieldValidationException(
          EErrorCode.NOT_BLANK, "summary must be defined to publish an activity");
    }

    if (draft.getDescription().isEmpty()) {
      throw new FieldValidationException(
          EErrorCode.NOT_BLANK, "description must be defined to publish an activity");
    }

    draft.getAssessment().ifPresent(ActivityAssessment::validate);

    var subActivityDrafts = activityDraftRepository.findAllSubActivitiesOf(activityDraftId);
    if (subActivityDrafts.stream().anyMatch(subActivityDraft -> !isPublishable(subActivityDraft))) {
      throw new SubActivityNotPublishableException();
    }

    var publishedActivity = activityRepository.findById(activityDraftId);

    Activity activity =
        publishedActivity.orElse(
            Activity.create(
                draft.getId(),
                draft.getAuthor(),
                draft.getTitle(),
                draft.getThematic().orElseThrow(),
                draft.getSummary().orElseThrow(),
                draft.getDescription().orElseThrow(),
                draft.getRecommendedCompletionContexts().orElse(null),
                draft.getStartDate().orElse(null),
                draft.getEndDate().orElse(null),
                draft.isEnableReflection(),
                draft.getTraceAllowedAssociations(),
                draft.getFeedbackAllowedIterations(),
                draft.getBanner().orElse(null),
                draft.getLinks(),
                draft.getFiles(),
                draft.getTargetInstitutionIds(),
                draft.getTargetGroupIds()));
    activity.setNational(draft.isNational());
    activity.setAssessment(draft.getAssessment().orElse(null));

    var removedFileIds = new ArrayList<UUID>();
    var enrolledDeclaredActivities = List.<DeclaredActivity>of();
    var updatedFields = new ArrayList<EActivityUpdatableField>();
    if (publishedActivity.isPresent()) {
      removedFileIds.addAll(removedFileIdsOf(activity, draft));
      enrolledDeclaredActivities = declaredActivityService.getEnrolledStudents(activity);
      updatedFields.addAll(updateActivity(activity, draft, !enrolledDeclaredActivities.isEmpty()));
      activity.setStatus(EActivityStatus.PUBLISHED);
    }

    var savedActivity = activityRepository.save(activity);
    activityAuthorizationService.applyDraftAuthorizationsToActivity(savedActivity.getId());
    var subActivitiesPublication =
        publishSubActivities(
            activityDraftId, subActivityDrafts, !enrolledDeclaredActivities.isEmpty());
    removedFileIds.addAll(subActivitiesPublication.removedFileIds());
    if (!subActivitiesPublication.updatedTitles().isEmpty()) {
      updatedFields.add(SUB_ACTIVITIES);
    }
    notifyActivityUpdated(
        new ActivityModifiedParameters(
            activity.getTitle(), updatedFields, subActivitiesPublication.updatedTitles()),
        enrolledDeclaredActivities);

    removeSubActivityDrafts(subActivityDrafts);
    activityDraftRepository.removeFromDatabase(draft);
    removedFileIds.forEach(fileResourceService::delete);
    if (publishedActivity.isEmpty()) {
      statisticEventEmitter.emit(
          EStatisticEventType.ACTIVITY_PUBLISHED,
          staff.getUser(),
          EUserCategory.STAFF,
          "ACTIVITY",
          savedActivity.getId());
    }
    return savedActivity;
  }

  private record SubActivitiesPublication(List<UUID> removedFileIds, List<String> updatedTitles) {}

  private SubActivitiesPublication publishSubActivities(
      UUID activityId, List<ActivityDraft> subActivityDrafts, boolean hasEnrolledStudents) {
    var draftIds = subActivityDrafts.stream().map(ActivityDraft::getId).collect(Collectors.toSet());
    var keptInDraft =
        activityRepository.findAllSubActivitiesOf(activityId).stream()
            .collect(
                Collectors.partitioningBy(subActivity -> draftIds.contains(subActivity.getId())));
    var deletedFileIds = deleteSubActivities(keptInDraft.get(false));
    var publication =
        saveSubActivities(keptInDraft.get(true), subActivityDrafts, hasEnrolledStudents);
    return new SubActivitiesPublication(
        Stream.concat(deletedFileIds.stream(), publication.removedFileIds().stream()).toList(),
        publication.updatedTitles());
  }

  private List<UUID> deleteSubActivities(List<Activity> deletedSubActivities) {
    var fileIds =
        deletedSubActivities.stream()
            .flatMap(
                subActivity ->
                    fileIdsOf(subActivity.getBanner().orElse(null), subActivity.getFiles()))
            .toList();
    deletedSubActivities.forEach(
        subActivity -> activityViewRepository.deleteAllByActivityId(subActivity.getId()));
    declaredActivityService.deleteAllOfSubActivities(deletedSubActivities);
    removeSubActivities(deletedSubActivities);
    return fileIds;
  }

  private SubActivitiesPublication saveSubActivities(
      List<Activity> keptSubActivities,
      List<ActivityDraft> subActivityDrafts,
      boolean hasEnrolledStudents) {
    var publishedById =
        keptSubActivities.stream().collect(Collectors.toMap(Activity::getId, Function.identity()));
    var removedFileIds = new ArrayList<UUID>();
    var updatedTitles = new ArrayList<String>();
    var currentSubActivities = new ArrayList<Activity>();
    var newSubActivities = new ArrayList<Activity>();
    for (var position = 0; position < subActivityDrafts.size(); position++) {
      var subActivityDraft = subActivityDrafts.get(position);
      var published = publishedById.get(subActivityDraft.getId());
      if (published == null) {
        var newSubActivity = subActivityOf(subActivityDraft);
        updatedTitles.add(subActivityDraft.getTitle());
        currentSubActivities.add(newSubActivity);
        newSubActivities.add(newSubActivity);
        continue;
      }
      removedFileIds.addAll(removedFileIdsOf(published, subActivityDraft));
      var moved = keptSubActivities.indexOf(published) != position;
      var changed = updateSubActivity(published, subActivityDraft, hasEnrolledStudents);
      if (moved || changed) {
        updatedTitles.add(published.getTitle());
      }
      currentSubActivities.add(published);
    }
    if (!currentSubActivities.isEmpty()) {
      activityRepository.saveAll(currentSubActivities);
    }
    declaredActivityService.createAllOfSubActivities(newSubActivities);
    return new SubActivitiesPublication(removedFileIds, updatedTitles);
  }

  private boolean updateSubActivity(
      Activity subActivity, ActivityDraft subActivityDraft, boolean hasEnrolledStudents) {
    var periodChanged = !hasSamePeriod(subActivity, subActivityDraft);
    var fieldsChanged =
        !updateActivity(subActivity, subActivityDraft, hasEnrolledStudents).isEmpty();
    subActivity.attachAsSubActivity(
        subActivityDraft.getMainActivityId().orElseThrow(),
        subActivityDraft.getPreviousActivityId().orElseThrow());
    return periodChanged || fieldsChanged;
  }

  private static boolean hasSamePeriod(Activity activity, ActivityDraft draft) {
    return activity.getStartDate().equals(draft.getStartDate())
        && activity.getEndDate().equals(draft.getEndDate());
  }

  private Activity subActivityOf(ActivityDraft subActivityDraft) {
    return Activity.createSubActivity(
        subActivityDraft.getId(),
        subActivityDraft.getAuthor(),
        subActivityDraft.getMainActivityId().orElseThrow(),
        subActivityDraft.getPreviousActivityId().orElseThrow(),
        subActivityDraft.getTitle(),
        subActivityDraft.getDescription().orElseThrow(),
        subActivityDraft.getRecommendedCompletionContexts().orElseThrow(),
        subActivityDraft.getStartDate().orElse(null),
        subActivityDraft.getEndDate().orElse(null),
        subActivityDraft.getTraceAllowedAssociations(),
        subActivityDraft.getLinks(),
        subActivityDraft.getFiles());
  }

  private List<UUID> removedFileIdsOf(Activity activity, ActivityDraft draft) {
    var draftFileIds = draft.getFiles().stream().map(File::getId).collect(Collectors.toSet());
    return activity.getFiles().stream()
        .map(File::getId)
        .filter(id -> !draftFileIds.contains(id))
        .toList();
  }

  private record FieldSync<T>(
      EActivityUpdatableField field, T currentValue, T newValue, Consumer<T> setter) {
    boolean applyIfChanged() {
      if (Objects.equals(currentValue, newValue)) {
        return false;
      }
      setter.accept(newValue);
      return true;
    }
  }

  private List<EActivityUpdatableField> updateActivity(
      Activity activity, ActivityDraft draft, boolean hasEnrolledStudents) {
    var syncs =
        List.of(
            new FieldSync<>(
                ACTIVITY_TITLE, activity.getTitle(), draft.getTitle(), activity::setTitle),
            new FieldSync<>(
                SUMMARY,
                activity.getSummary(),
                draft.getSummary().orElse(null),
                activity::setSummary),
            new FieldSync<>(
                DESCRIPTION,
                activity.getDescription(),
                draft.getDescription().orElse(null),
                activity::setDescription),
            new FieldSync<>(
                RECOMMENDED_COMPLETION_CONTEXTS,
                activity.getRecommendedCompletionContexts().orElse(null),
                draft.getRecommendedCompletionContexts().orElse(null),
                activity::setRecommendedCompletionContexts),
            new FieldSync<>(
                THEMATIC,
                activity.getThematic(),
                draft.getThematic().orElse(null),
                activity::setThematic),
            new FieldSync<>(
                BANNER,
                activity.getBanner().orElse(null),
                draft.getBanner().orElse(null),
                activity::setBanner),
            new FieldSync<>(
                FILES_AND_LINKS,
                new HashSet<>(activity.getLinks()),
                new HashSet<>(draft.getLinks()),
                links -> activity.setLinks(links.stream().toList())),
            new FieldSync<>(
                FILES_AND_LINKS, activity.getFiles(), draft.getFiles(), activity::setFiles));

    var updatedFields =
        syncs.stream().filter(FieldSync::applyIfChanged).map(FieldSync::field).distinct().toList();

    activity.setStartDate(draft.getStartDate().orElse(null));
    activity.setEndDate(draft.getEndDate().orElse(null));
    activity.setTargetInstitutionIds(draft.getTargetInstitutionIds());
    activity.setTargetGroupIds(draft.getTargetGroupIds());
    activity.setNational(draft.isNational());

    if (!hasEnrolledStudents) {
      activity.setTraceAllowedAssociations(draft.getTraceAllowedAssociations());
      activity.setFeedbackAllowedIterations(draft.getFeedbackAllowedIterations());
      activity.setEnableReflection(draft.isEnableReflection());
    }

    return updatedFields;
  }

  private void notifyActivityUpdated(
      ActivityModifiedParameters parameters, List<DeclaredActivity> declaredActivities) {
    if (declaredActivities.isEmpty() || parameters.updatedFields().isEmpty()) {
      return;
    }
    notificationService.notifyAll(
        declaredActivities.stream()
            .map(
                declaredActivity ->
                    new ActivityUpdatedNotification(
                        declaredActivity.getStudent().getUser(), declaredActivity, parameters))
            .toList());
  }

  @Override
  public Activity unpublish(UUID activityId) {
    var staff = loggedInUserService.getLoggedInStaff();
    var activity =
        activityRepository.findById(activityId).orElseThrow(ActivityNotFoundException::new);
    requireMainActivity(activity);
    activityAuthorizationService.checkRight(staff, activityId, EActivityRight.PUBLISH);
    if (activity.getStatus() == EActivityStatus.UNPUBLISHED) {
      throw new ActivityUnpublishedException();
    }
    activity.setStatus(EActivityStatus.UNPUBLISHED);
    return activityRepository.save(activity);
  }

  @Override
  public void deleteDraft(UUID activityDraftId) {
    var staff = loggedInUserService.getLoggedInStaff();
    var draft =
        activityDraftRepository
            .findById(activityDraftId)
            .orElseThrow(ActivityDraftNotFoundException::new);
    requireMainActivity(draft);
    activityAuthorizationService.checkDraftRight(staff, activityDraftId, EActivityRight.EDIT);

    removeSubActivityDrafts(activityDraftRepository.findAllSubActivitiesOf(activityDraftId));
    activityDraftRepository.removeFromDatabase(draft);
    activityAuthorizationService.deleteAllOfDraft(activityDraftId);
    log.info("Deleted activity draft with id: {}", activityDraftId);
  }

  @Override
  public void deleteActivityDefinitively(UUID activityId) {
    var activity =
        activityRepository.findById(activityId).orElseThrow(ActivityNotFoundException::new);
    requireMainActivity(activity);
    var draft = activityDraftRepository.findById(activityId);
    var subActivities = activityRepository.findAllSubActivitiesOf(activityId);
    var subActivityDrafts = activityDraftRepository.findAllSubActivitiesOf(activityId);
    var fileIds =
        Stream.of(
                fileIdsOf(activity.getBanner().orElse(null), activity.getFiles()),
                draft
                    .map(it -> fileIdsOf(it.getBanner().orElse(null), it.getFiles()))
                    .orElseGet(Stream::empty),
                subActivities.stream()
                    .flatMap(it -> fileIdsOf(it.getBanner().orElse(null), it.getFiles())),
                subActivityDrafts.stream()
                    .flatMap(it -> fileIdsOf(it.getBanner().orElse(null), it.getFiles())))
            .flatMap(ids -> ids)
            .distinct()
            .toList();
    var subActivityIds =
        Stream.concat(
                subActivities.stream().map(Activity::getId),
                subActivityDrafts.stream().map(ActivityDraft::getId))
            .distinct()
            .toList();

    declaredActivityService.deleteAllOfSubActivities(subActivities);
    declaredActivityService.deleteAllOfActivity(activity);
    activityViewRepository.deleteAllByActivityId(activityId);
    subActivityIds.forEach(activityViewRepository::deleteAllByActivityId);
    removeSubActivityDrafts(subActivityDrafts);
    draft.ifPresent(activityDraftRepository::removeFromDatabase);
    removeSubActivities(subActivities);
    activityRepository.removeFromDatabase(activity);
    activityAuthorizationService.deleteAllOfActivity(activityId);
    activityAuthorizationService.deleteAllOfDraft(activityId);
    fileIds.forEach(fileResourceService::delete);

    log.info("Definitively deleted activity {} and every element linked to it", activityId);
  }

  private Stream<UUID> fileIdsOf(File banner, List<File> files) {
    return Stream.concat(Stream.ofNullable(banner), files.stream()).map(File::getId);
  }

  private static <T extends ActivityNode> List<T> tailFirst(List<T> orderedSubActivities) {
    return orderedSubActivities.reversed();
  }

  @Override
  public Activity getActivityById(UUID id) {
    return activityRepository.findById(id).orElseThrow(ActivityNotFoundException::new);
  }

  @Override
  public ActivityDraft getActivityDraftById(UUID id) {
    return getDraftWithAnyRight(id, EActivityRight.MANAGEMENT_RIGHTS);
  }

  @Override
  public Activity getMainActivityOf(Activity activity) {
    return activity
        .getMainActivityId()
        .map(
            mainActivityId ->
                activityRepository
                    .findById(mainActivityId)
                    .orElseThrow(ActivityNotFoundException::new))
        .orElse(activity);
  }

  @Override
  public List<Activity> getSubActivitiesOf(UUID activityId) {
    return activityRepository.findAllSubActivitiesOf(activityId);
  }

  @Override
  public void requireMainActivity(ActivityNode activity) {
    if (activity.isSubActivity()) {
      throw new SubActivityOperationNotAllowedException();
    }
  }

  @Override
  public List<SubActivityOverviewData> getSubActivityOverviews(UUID activityId) {
    return activityRepository.findAllSubActivitiesOf(activityId).stream()
        .map(
            subActivity ->
                new SubActivityOverviewData(
                    subActivity.getId(),
                    subActivity.getTitle(),
                    subActivity.getStartDate().orElse(null),
                    subActivity.getEndDate().orElse(null),
                    true))
        .toList();
  }

  @Override
  public List<SubActivityOverviewData> getDraftSubActivityOverviews(UUID activityDraftId) {
    return activityDraftRepository.findAllSubActivitiesOf(activityDraftId).stream()
        .map(
            subActivity ->
                new SubActivityOverviewData(
                    subActivity.getId(),
                    subActivity.getTitle(),
                    subActivity.getStartDate().orElse(null),
                    subActivity.getEndDate().orElse(null),
                    isPublishable(subActivity)))
        .toList();
  }

  @Override
  public ActivityTargetsData resolveTargets(
      List<UUID> targetInstitutionIds, List<UUID> targetGroupIds) {
    return new ActivityTargetsData(
        TargetResolutionData.resolve(targetInstitutionIds, institutionClient::getById),
        TargetResolutionData.resolve(targetGroupIds, groupClient::getById));
  }

  @Override
  public ActivityPresentationData getActivityPresentation(EActivityStatus activityStatus, UUID id) {
    return switch (activityStatus) {
      case PUBLISHED, UNPUBLISHED -> {
        Activity activity =
            activityRepository.findById(id).orElseThrow(ActivityNotFoundException::new);
        var mainActivity = getMainActivityOf(activity);
        var declaredActivity = declaredActivityService.getByActivity(mainActivity);
        var declaredActivityId = declaredActivity.map(DeclaredActivity::getId);
        var declaredActivityStatus =
            declaredActivity.map(declaredActivityService::getDeclaredActivityStatus);
        activityViewRepository.recordView(
            activity.getId(), loggedInUserService.getLoggedInStudent().getId());
        yield ActivityPresentationDataMapper.toData(
            activity,
            mainActivity.getStatus(),
            declaredActivityId.orElse(null),
            declaredActivityStatus.orElse(null),
            FileDataMapper.mapFileData(
                activity.getBanner(), UserPhotoDefaults.DEFAULT_COVER_FILE_URL),
            getSubActivityOverviews(activity.getId()));
      }
      case DRAFT -> {
        var draft =
            activityDraftRepository.findById(id).orElseThrow(ActivityDraftNotFoundException::new);
        yield ActivityPresentationDataMapper.toData(
            draft,
            FileDataMapper.mapFileData(draft.getBanner(), UserPhotoDefaults.DEFAULT_COVER_FILE_URL),
            getDraftSubActivityOverviews(draft.getId()));
      }
    };
  }

  @Override
  public ActivityDashboardData getActivityDashboard(UUID activityId) {
    loggedInUserService.getLoggedInStaff();
    var activity =
        activityRepository.findById(activityId).orElseThrow(ActivityNotFoundException::new);
    requireMainActivity(activity);

    return new ActivityDashboardData(
        activityViewRepository.countUniqueViews(activityId),
        declaredActivityService.countEnrolledStudents(activity),
        declaredActivityService.countUnsubscriptionsSince(
            activity, Instant.now().minus(DURATION_FOR_RECENT_UNSUBSCRIPTIONS)),
        countInactiveStudents(activityId, activity));
  }

  private int countInactiveStudents(UUID activityId, Activity activity) {
    var enrolledStudentIds = declaredActivityService.getEnrolledStudentIds(activity);
    if (enrolledStudentIds.isEmpty()) {
      return 0;
    }
    var since = Instant.now().minus(DURATION_FOR_STUDENT_INACTIVITY);
    return enrolledStudentIds.size()
        - activityViewRepository.countViewersSince(activityId, enrolledStudentIds, since);
  }

  @Override
  public List<InactiveStudentData> getInactiveStudents(UUID activityId) {
    loggedInUserService.getLoggedInStaff();
    var activity =
        activityRepository.findById(activityId).orElseThrow(ActivityNotFoundException::new);
    requireMainActivity(activity);

    var since = Instant.now().minus(DURATION_FOR_STUDENT_INACTIVITY);
    var inactiveDeclaredActivities =
        declaredActivityService.getEnrolledStudentsNotViewedSince(activity, since);
    if (inactiveDeclaredActivities.isEmpty()) {
      return List.of();
    }

    var lastViewedAtByStudent =
        activityViewRepository.findLastViewedAtByStudents(
            activityId,
            inactiveDeclaredActivities.stream()
                .map(declaredActivity -> declaredActivity.getStudent().getId())
                .toList());

    return inactiveDeclaredActivities.stream()
        .map(
            declaredActivity ->
                new InactiveStudentData(
                    declaredActivity.getStudent(),
                    declaredActivity.getCreatedAt(),
                    lastViewedAtByStudent.get(declaredActivity.getStudent().getId())))
        .toList();
  }

  @Override
  public Map<EActivityThematic, List<Activity>> getActivityNavigation() {
    return activityRepository.findAll().stream()
        .filter(a -> !a.isSubActivity())
        .filter(a -> a.getStatus() != EActivityStatus.UNPUBLISHED)
        .collect(
            Collectors.groupingBy(
                Activity::getThematic,
                () -> new EnumMap<>(EActivityThematic.class),
                Collectors.toList()));
  }

  @Override
  public PagedResult<ActivityStaffOverviewData> staffActivityWorkingSpace(
      PageCriteria pageCriteria, EActivityStatus activityStatus) {
    var staff = loggedInUserService.getLoggedInStaff();
    var paged =
        staffActivityOverviewRepository.findAllAccessibleByStaffAndStatus(
            staff, activityStatus, pageCriteria);

    var leaders =
        withLeaders(overviewIds(paged.content(), false), overviewIds(paged.content(), true));
    return new PagedResult<>(
        paged.content().stream()
            .map(d -> d.withLeaders(leaders.getOrDefault(d.activityId(), List.of())))
            .toList(),
        paged.pageInfo());
  }

  @Override
  public PagedResult<ActivityStaffLibraryData> staffActivityLibrary(
      EActivityThematic thematic, PageCriteria pageCriteria) {
    loggedInUserService.getLoggedInStaff();
    var paged = activityRepository.findAllStaffOverview(thematic, pageCriteria);

    var activityIds = paged.content().stream().map(ActivityStaffLibraryData::activityId).toList();
    var leaders = activityAuthorizationService.getLeadersByActivityIds(activityIds);

    return new PagedResult<>(
        paged.content().stream()
            .map(d -> d.withLeaders(leaders.getOrDefault(d.activityId(), List.of())))
            .toList(),
        paged.pageInfo());
  }

  private Map<UUID, List<Staff>> withLeaders(
      Collection<UUID> activityIds, Collection<UUID> draftIds) {
    var leaders =
        new HashMap<UUID, List<Staff>>(
            activityAuthorizationService.getLeadersByActivityIds(activityIds));
    leaders.putAll(activityAuthorizationService.getLeadersByDraftIds(draftIds));
    return leaders;
  }

  private static boolean isDraftOnly(ActivityStaffOverviewData d) {
    return d.states().stream().allMatch(s -> s.activityStatus() == EActivityStatus.DRAFT);
  }

  private static List<UUID> overviewIds(List<ActivityStaffOverviewData> content, boolean draft) {
    return content.stream()
        .filter(d -> isDraftOnly(d) == draft)
        .map(ActivityStaffOverviewData::activityId)
        .toList();
  }

  @Override
  public PagedResult<ActivityWithStudentStatusData> activitiesView(
      EActivityThematic thematic, PageCriteria pageCriteria) {
    var student = loggedInUserService.getLoggedInStudent();
    var scope = studentScope(student);
    var pagedActivities =
        activityRepository.findAll(
            thematic, pageCriteria, scope.institutionIds(), scope.groupIds(), student.getId());
    var subscribedActivities = declaredActivityService.getAllDeclaredActivitiesOf(student);
    var statusByDeclaredActivity =
        declaredActivityService.getDeclaredActivityStatus(subscribedActivities);

    return new PagedResult<>(
        pagedActivities.content().stream()
            .map(
                activity -> {
                  var declaredActivity =
                      subscribedActivities.stream()
                          .filter(a -> a.getActivity().equals(activity))
                          .findFirst();

                  return new ActivityWithStudentStatusData(
                      activity,
                      activity.getCreatedAt().isAfter(Instant.now().minus(DURATION_FOR_LATEST)),
                      declaredActivity.map(statusByDeclaredActivity::get).orElse(null));
                })
            .toList(),
        pagedActivities.pageInfo());
  }

  @Override
  public PagedResult<ActivityWithStudentStatusData> latestActivitiesView(
      PageCriteria pageCriteria) {
    var student = loggedInUserService.getLoggedInStudent();
    var subscribedActivities = declaredActivityService.getAllDeclaredActivitiesOf(student);
    var scope = studentScope(student);
    var pagedActivities =
        activityRepository.findLatest(
            DURATION_FOR_LATEST,
            subscribedActivities.stream().map(DeclaredActivity::getActivity).toList(),
            pageCriteria,
            scope.institutionIds(),
            scope.groupIds());
    return new PagedResult<>(
        pagedActivities.content().stream()
            .map(activity -> new ActivityWithStudentStatusData(activity, true, null))
            .toList(),
        pagedActivities.pageInfo());
  }

  @Override
  public ActivityDraft createActivityDraft(String title) {
    var staff = loggedInUserService.getLoggedInStaff();
    requireNotBlankAndMaxLength("title", title, TITLE_LENGTH);
    var draft = ActivityDraft.create(title, staff);
    var savedDraft = activityDraftRepository.save(draft);
    activityAuthorizationService.grantAllDraftRights(savedDraft.getId(), staff);
    return savedDraft;
  }

  @Override
  public ActivityDraft createSubActivityDraft(UUID activityDraftId, String title) {
    var mainDraft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    requireMainActivity(mainDraft);
    if (hasEnrolledStudents(activityDraftId)) {
      throw new SubActivityAdditionNotAllowedException();
    }
    requireNotBlankAndMaxLength("title", title, TITLE_LENGTH);

    var subActivities = activityDraftRepository.findAllSubActivitiesOf(activityDraftId);
    var previousActivityId =
        subActivities.isEmpty() ? activityDraftId : subActivities.getLast().getId();

    return activityDraftRepository.save(
        ActivityDraft.createSubActivity(
            title, mainDraft.getAuthor(), activityDraftId, previousActivityId));
  }

  @Override
  public void updateSubActivityDraftsOrder(UUID activityDraftId, List<UUID> orderedSubActivityIds) {
    var mainDraft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    requireMainActivity(mainDraft);

    var subActivitiesById =
        activityDraftRepository.findAllSubActivitiesOf(activityDraftId).stream()
            .collect(Collectors.toMap(ActivityDraft::getId, Function.identity()));
    if (orderedSubActivityIds == null
        || orderedSubActivityIds.size() != subActivitiesById.size()
        || !subActivitiesById.keySet().equals(new HashSet<>(orderedSubActivityIds))) {
      throw new SubActivityOrderMismatchException();
    }

    var reordered = new ArrayList<ActivityDraft>();
    var previousActivityId = activityDraftId;
    for (var subActivityId : orderedSubActivityIds) {
      var subActivity = subActivitiesById.get(subActivityId);
      subActivity.attachAsSubActivity(activityDraftId, previousActivityId);
      reordered.add(subActivity);
      previousActivityId = subActivityId;
    }
    if (!reordered.isEmpty()) {
      activityDraftRepository.saveAll(reordered);
    }
    log.info("Reordered the sub-activities of activity draft with id: {}", activityDraftId);
  }

  @Override
  public void deleteSubActivityDraft(UUID activityDraftId, UUID subActivityId) {
    var mainDraft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    requireMainActivity(mainDraft);
    if (hasEnrolledStudents(activityDraftId)) {
      throw new SubActivityDeletionNotAllowedException();
    }

    var subActivities = activityDraftRepository.findAllSubActivitiesOf(activityDraftId);
    var subActivity =
        subActivities.stream()
            .filter(candidate -> candidate.getId().equals(subActivityId))
            .findFirst()
            .orElseThrow(ActivityDraftNotFoundException::new);
    var previousActivityId = subActivity.getPreviousActivityId().orElseThrow();
    subActivities.stream()
        .filter(candidate -> candidate.getPreviousActivityId().orElseThrow().equals(subActivityId))
        .findFirst()
        .ifPresent(
            next -> {
              next.attachAsSubActivity(activityDraftId, previousActivityId);
              activityDraftRepository.save(next);
            });

    var publishedFileIds =
        activityRepository
            .findById(subActivityId)
            .map(published -> fileIdsOf(published.getBanner().orElse(null), published.getFiles()))
            .orElseGet(Stream::empty)
            .collect(Collectors.toSet());
    activityDraftRepository.removeFromDatabase(subActivity);
    fileIdsOf(subActivity.getBanner().orElse(null), subActivity.getFiles())
        .filter(fileId -> !publishedFileIds.contains(fileId))
        .forEach(fileResourceService::delete);
    log.info(
        "Deleted sub-activity draft with id: {} from activity draft with id: {}",
        subActivityId,
        activityDraftId);
  }

  @Override
  public ActivityDraft updateActivityDraft(
      UUID id,
      String title,
      EActivityThematic thematic,
      String summary,
      String description,
      String recommendedCompletionContexts,
      LocalDate startDate,
      LocalDate endDate,
      Integer traceAllowedAssociations,
      Integer feedbackAllowedIterations,
      Boolean enableReflection,
      List<String> links,
      Boolean enableCompletionPeriod,
      List<UUID> targetInstitutionIds,
      List<UUID> targetGroupIds,
      Boolean national,
      ActivityAssessment assessment) {
    var loggedInStaff = loggedInUserService.getLoggedInStaff();
    var draft =
        activityDraftRepository.findById(id).orElseThrow(ActivityDraftNotFoundException::new);
    activityAuthorizationService.checkDraftRight(
        loggedInStaff, draft.getMainActivityId().orElse(id), EActivityRight.EDIT);

    if (draft.isSubActivity()) {
      rejectIfProvided("thematic", thematic);
      rejectIfProvided("summary", summary);
      rejectIfProvided("feedbackAllowedIterations", feedbackAllowedIterations);
      rejectIfProvided("enableReflection", enableReflection);
      rejectIfProvided("targetInstitutionIds", targetInstitutionIds);
      rejectIfProvided("targetGroupIds", targetGroupIds);
      rejectIfProvided("national", national);
      rejectIfProvided("assessment", assessment);
    }

    validateTargetPerimeter(loggedInStaff, targetInstitutionIds, targetGroupIds);
    validateOptionalTextMaxLength("summary", summary, SUMMARY_LENGTH);
    validateOptionalTextMaxLength("description", description, RICH_TEXT_STORED_LENGTH);
    validateOptionalTextMaxLength(
        "recommendedCompletionContexts",
        recommendedCompletionContexts,
        ACTIVITY_RECOMMENDED_COMPLETION_CONTEXTS);
    if (startDate != null) {
      validateDateOrder(startDate, endDate);
    }
    if ((startDate == null) != (endDate == null)
        || (Boolean.TRUE.equals(enableCompletionPeriod) && startDate == null)) {
      throw new ActivityDatesException();
    }
    if (Boolean.TRUE.equals(enableCompletionPeriod)) {
      validatePeriodAgainstRelatedActivities(draft, startDate, endDate);
    }
    if (assessment != null) {
      assessment.validate();
    }

    if (title != null) {
      requireNotBlankAndMaxLength("title", title, TITLE_LENGTH);
      draft.setTitle(title);
    }
    if (thematic != null) draft.setThematic(thematic);
    if (summary != null) draft.setSummary(summary);
    if (description != null) draft.setDescription(description);
    if (recommendedCompletionContexts != null)
      draft.setRecommendedCompletionContexts(recommendedCompletionContexts);
    if (Boolean.TRUE.equals(enableCompletionPeriod)) {
      draft.setStartDate(startDate);
      draft.setEndDate(endDate);
    } else if (Boolean.FALSE.equals(enableCompletionPeriod)) {
      draft.setStartDate(null);
      draft.setEndDate(null);
    }

    if (!hasEnrolledStudents(draft.getMainActivityId().orElse(id))) {
      if (traceAllowedAssociations != null)
        draft.setTraceAllowedAssociations(traceAllowedAssociations);
      if (feedbackAllowedIterations != null)
        draft.setFeedbackAllowedIterations(feedbackAllowedIterations);
      if (enableReflection != null) draft.setEnableReflection(enableReflection);
    }

    if (links != null && !links.isEmpty()) {
      links.forEach(
          link -> {
            requireNotBlankAndMaxLength("link", link, LINK_LENGTH);
            validateUrl(link);
          });
      draft.setLinks(links);
    }

    if (targetInstitutionIds != null) draft.setTargetInstitutionIds(targetInstitutionIds);
    if (targetGroupIds != null) draft.setTargetGroupIds(targetGroupIds);
    if (national != null) draft.setNational(national);

    if (assessment != null) {
      draft.setAssessment(assessment.isEmpty() ? null : assessment);
    }

    var updatedDraft = activityDraftRepository.save(draft);
    log.info("Updated activity draft with id: {}", id);
    return updatedDraft;
  }

  private static void rejectIfProvided(String fieldName, Object value) {
    if (value != null) {
      throw new SubActivityFieldNotAllowedException(fieldName);
    }
  }

  private void validatePeriodAgainstRelatedActivities(
      ActivityDraft draft, LocalDate startDate, LocalDate endDate) {
    if (draft.isSubActivity()) {
      var mainDraft =
          activityDraftRepository
              .findById(draft.getMainActivityId().orElseThrow())
              .orElseThrow(ActivityDraftNotFoundException::new);
      if (mainDraft.getStartDate().isPresent()
          && !isWithinPeriod(
              startDate,
              endDate,
              mainDraft.getStartDate().orElseThrow(),
              mainDraft.getEndDate().orElseThrow())) {
        throw new SubActivityPeriodOutsideMainActivityException();
      }
      return;
    }

    var coversSubActivities =
        activityDraftRepository.findAllSubActivitiesOf(draft.getId()).stream()
            .filter(subActivityDraft -> subActivityDraft.getStartDate().isPresent())
            .allMatch(
                subActivityDraft ->
                    isWithinPeriod(
                        subActivityDraft.getStartDate().orElseThrow(),
                        subActivityDraft.getEndDate().orElseThrow(),
                        startDate,
                        endDate));
    if (!coversSubActivities) {
      throw new ActivityPeriodExcludesSubActivitiesException();
    }
  }

  private static boolean isWithinPeriod(
      LocalDate startDate, LocalDate endDate, LocalDate periodStart, LocalDate periodEnd) {
    return !startDate.isBefore(periodStart) && !endDate.isAfter(periodEnd);
  }

  private void validateTargetPerimeter(
      Staff staff, List<UUID> targetInstitutionIds, List<UUID> targetGroupIds) {
    boolean hasInstitutionTargets = targetInstitutionIds != null && !targetInstitutionIds.isEmpty();
    boolean hasGroupTargets = targetGroupIds != null && !targetGroupIds.isEmpty();

    if ((hasInstitutionTargets || hasGroupTargets)
        && !accessClient.staffHasAccess(
            eppnOf(staff.getId()), targetInstitutionIds, targetGroupIds)) {
      throw new ActivityTargetNotAccessibleException();
    }
  }

  private StudentAccessScope studentScope(Student student) {
    return accessClient.getStudentScope(eppnOf(student.getId()));
  }

  private String eppnOf(UUID userId) {
    return userPrincipalRepository.findEppnByUserId(userId).orElseThrow(UserNotFoundException::new);
  }

  @Override
  public ActivityDraft createDraftFromActivity(UUID activityId) {
    var staff = loggedInUserService.getLoggedInStaff();
    var activity =
        activityRepository.findById(activityId).orElseThrow(ActivityNotFoundException::new);
    requireMainActivity(activity);
    activityAuthorizationService.checkRight(staff, activityId, EActivityRight.EDIT);

    var activityDraft = activityDraftRepository.findById(activityId);

    if (activityDraft.isPresent()) {
      return activityDraft.get();
    }

    var savedDraft = activityDraftRepository.save(draftOf(activity));
    var subActivities = activityRepository.findAllSubActivitiesOf(activityId);
    if (!subActivities.isEmpty()) {
      activityDraftRepository.saveAll(subActivities.stream().map(this::draftOf).toList());
    }
    activityAuthorizationService.copyActivityAuthorizationsToDraft(activityId);
    if (!hasEnrolledStudents(activityId)) {
      removeSubActivities(subActivities);
      activityRepository.removeFromDatabase(activity);
    }
    return savedDraft;
  }

  private ActivityDraft draftOf(Activity activity) {
    var draft =
        ActivityDraft.toDomain(
            activity.getId(),
            activity.getCreatedAt(),
            activity.getUpdatedAt(),
            activity.getTitle(),
            activity.getAuthor(),
            activity.getThematic(),
            activity.getSummary(),
            activity.getDescription(),
            activity.getRecommendedCompletionContexts().orElse(null),
            activity.getStartDate().orElse(null),
            activity.getEndDate().orElse(null),
            activity.getTraceAllowedAssociations(),
            activity.getFeedbackAllowedIterations(),
            activity.isEnableReflection(),
            activity.getBanner().orElse(null),
            activity.getLinks(),
            activity.getFiles(),
            activity.getTargetInstitutionIds(),
            activity.getTargetGroupIds(),
            activity.isNational(),
            activity.getAssessment().orElse(null));
    activity
        .getMainActivityId()
        .ifPresent(
            mainActivityId ->
                draft.attachAsSubActivity(
                    mainActivityId, activity.getPreviousActivityId().orElseThrow()));
    return draft;
  }

  @Override
  public ActivityDraft duplicateActivity(UUID activityId, String title) {
    var staff = loggedInUserService.getLoggedInStaff();
    requireNotBlankAndMaxLength("title", title, TITLE_LENGTH);

    var now = Instant.now();
    var publishedSource = activityRepository.findById(activityId);

    if (publishedSource.isPresent()) {
      var source = publishedSource.get();
      requireMainActivity(source);
      var duplicate =
          saveDuplicate(duplicateOf(source, UUID.randomUUID(), staff, title, now), staff);
      saveDuplicatedSubActivities(
          activityRepository.findAllSubActivitiesOf(activityId),
          duplicate.getId(),
          (subActivity, id) -> duplicateOf(subActivity, id, staff, subActivity.getTitle(), now));
      return duplicate;
    }

    var draftSource =
        activityDraftRepository.findById(activityId).orElseThrow(ActivityNotFoundException::new);
    requireMainActivity(draftSource);
    var duplicate =
        saveDuplicate(duplicateOf(draftSource, UUID.randomUUID(), staff, title, now), staff);
    saveDuplicatedSubActivities(
        activityDraftRepository.findAllSubActivitiesOf(activityId),
        duplicate.getId(),
        (subActivity, id) -> duplicateOf(subActivity, id, staff, subActivity.getTitle(), now));
    return duplicate;
  }

  private ActivityDraft saveDuplicate(ActivityDraft duplicate, Staff staff) {
    var savedDuplicate = activityDraftRepository.save(duplicate);
    activityAuthorizationService.grantAllDraftRights(savedDuplicate.getId(), staff);
    return savedDuplicate;
  }

  private <T extends ActivityNode> void saveDuplicatedSubActivities(
      List<T> orderedSourceSubActivities,
      UUID duplicateMainActivityId,
      BiFunction<T, UUID, ActivityDraft> duplicator) {
    if (orderedSourceSubActivities.isEmpty()) {
      return;
    }
    var duplicates = new ArrayList<ActivityDraft>();
    var previousActivityId = duplicateMainActivityId;
    for (var sourceSubActivity : orderedSourceSubActivities) {
      var duplicate = duplicator.apply(sourceSubActivity, UUID.randomUUID());
      duplicate.attachAsSubActivity(duplicateMainActivityId, previousActivityId);
      previousActivityId = duplicate.getId();
      duplicates.add(duplicate);
    }
    activityDraftRepository.saveAll(duplicates);
  }

  private ActivityDraft duplicateOf(
      Activity source, UUID id, Staff author, String title, Instant now) {
    return ActivityDraft.toDomain(
        id,
        now,
        now,
        title,
        author,
        source.getThematic(),
        source.getSummary(),
        source.getDescription(),
        source.getRecommendedCompletionContexts().orElse(null),
        source.getStartDate().orElse(null),
        source.getEndDate().orElse(null),
        source.getTraceAllowedAssociations(),
        source.getFeedbackAllowedIterations(),
        source.isEnableReflection(),
        source.getBanner().map(banner -> fileResourceService.copy(banner.getId())).orElse(null),
        source.getLinks(),
        source.getFiles().stream().map(file -> fileResourceService.copy(file.getId())).toList(),
        source.getTargetInstitutionIds(),
        source.getTargetGroupIds(),
        source.isNational(),
        source.getAssessment().orElse(null));
  }

  private ActivityDraft duplicateOf(
      ActivityDraft source, UUID id, Staff author, String title, Instant now) {
    return ActivityDraft.toDomain(
        id,
        now,
        now,
        title,
        author,
        source.getThematic().orElse(null),
        source.getSummary().orElse(null),
        source.getDescription().orElse(null),
        source.getRecommendedCompletionContexts().orElse(null),
        source.getStartDate().orElse(null),
        source.getEndDate().orElse(null),
        source.getTraceAllowedAssociations(),
        source.getFeedbackAllowedIterations(),
        source.isEnableReflection(),
        source.getBanner().map(banner -> fileResourceService.copy(banner.getId())).orElse(null),
        source.getLinks(),
        source.getFiles().stream().map(file -> fileResourceService.copy(file.getId())).toList(),
        source.getTargetInstitutionIds(),
        source.getTargetGroupIds(),
        source.isNational(),
        source.getAssessment().orElse(null));
  }

  private void removeSubActivities(List<Activity> orderedSubActivities) {
    if (!orderedSubActivities.isEmpty()) {
      activityRepository.removeAllFromDatabase(tailFirst(orderedSubActivities));
    }
  }

  private void removeSubActivityDrafts(List<ActivityDraft> orderedSubActivityDrafts) {
    if (!orderedSubActivityDrafts.isEmpty()) {
      activityDraftRepository.removeAllFromDatabase(tailFirst(orderedSubActivityDrafts));
    }
  }

  @Override
  public Boolean hasEnrolledStudents(UUID activityId) {
    return activityRepository
        .findById(activityId)
        .map(activity -> declaredActivityService.countEnrolledStudents(activity) > 0)
        .orElse(false);
  }

  @Override
  public Boolean hasDraftForActivity(UUID activityId) {
    return activityDraftRepository.existsById(activityId);
  }

  @Override
  public File uploadDraftBanner(
      UUID activityDraftId, String fileName, String mimeType, long size, FileContent content) {
    var draft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    requireMainActivity(draft);
    if (!EFileType.fromMimeType(mimeType).isImage()) {
      throw new FileTypeNotSupportedException();
    }
    var file = fileResourceService.upload(fileName, mimeType, size, content, false);
    draft.setBanner(file);
    activityDraftRepository.save(draft);
    return file;
  }

  @Override
  public void deleteDraftBanner(UUID activityDraftId) {
    var draft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    requireMainActivity(draft);
    var banner = draft.getBanner();
    var bannerId = banner.map(File::getId).orElse(null);

    draft.setBanner(null);
    activityDraftRepository.save(draft);

    if (bannerId == null) {
      return;
    }
    var stillUsedByPublishedActivity =
        activityRepository
            .findById(activityDraftId)
            .flatMap(Activity::getBanner)
            .map(File::getId)
            .map(bannerId::equals)
            .orElse(false);

    if (!stillUsedByPublishedActivity) {
      banner.ifPresent(file -> fileResourceService.delete(file.getId()));
    }
  }

  @Override
  public File addDraftFile(
      UUID activityDraftId, String fileName, String mimeType, long size, FileContent content) {
    var draft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    if (!ALLOWED_DRAFT_FILE_TYPES.contains(EFileType.fromMimeType(mimeType))) {
      throw new FileTypeNotSupportedException();
    }
    var file = fileResourceService.upload(fileName, mimeType, size, content, true);
    draft.addFile(file);
    activityDraftRepository.save(draft);
    return file;
  }

  @Override
  public void deleteDraftFile(UUID activityDraftId, UUID fileId) {
    var draft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    requireFileAttached(draft.getFiles(), fileId);
    draft.removeFile(fileId);
    activityDraftRepository.save(draft);
    var stillUsedByPublishedActivity =
        activityRepository
            .findById(activityDraftId)
            .map(activity -> activity.getFiles().stream().anyMatch(f -> f.getId().equals(fileId)))
            .orElse(false);
    if (!stillUsedByPublishedActivity) {
      fileResourceService.delete(fileId);
    }
  }

  @Override
  public List<File> addDraftFiles(UUID activityDraftId, List<DraftFileUpload> uploads) {
    var draft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);
    uploads.forEach(
        file -> {
          if (!ALLOWED_DRAFT_FILE_TYPES.contains(EFileType.fromMimeType(file.mimeType()))) {
            throw new FileTypeNotSupportedException();
          }
        });

    List<File> files =
        uploads.stream()
            .map(
                fileUpload ->
                    fileResourceService.upload(
                        fileUpload.fileName(),
                        fileUpload.mimeType(),
                        fileUpload.size(),
                        fileUpload.content(),
                        true))
            .toList();

    draft.addFiles(files);
    activityDraftRepository.save(draft);
    return files;
  }

  @Override
  public void deleteDraftFiles(UUID activityDraftId, Collection<UUID> fileIds) {
    var draft = getDraftWithRight(activityDraftId, EActivityRight.EDIT);

    var attachedIds = draft.getFiles().stream().map(File::getId).collect(Collectors.toSet());
    var toRemove = fileIds.stream().filter(attachedIds::contains).collect(Collectors.toSet());
    if (toRemove.isEmpty()) {
      return;
    }

    draft.removeFiles(toRemove);
    activityDraftRepository.save(draft);

    var publishedFileIds =
        activityRepository
            .findById(activityDraftId)
            .map(
                activity ->
                    activity.getFiles().stream().map(File::getId).collect(Collectors.toSet()))
            .orElse(Set.of());

    toRemove.stream()
        .filter(id -> !publishedFileIds.contains(id))
        .forEach(fileResourceService::delete);
  }

  @Override
  public FileDownload downloadActivityFile(UUID activityId, UUID fileId) {
    var activity =
        activityRepository.findById(activityId).orElseThrow(ActivityNotFoundException::new);
    if (!canDownloadActivityFiles(activity)) {
      throw new UserNotAuthorizedException();
    }
    requireFileAttached(activity.getFiles(), fileId);
    return fileResourceService.download(fileId);
  }

  @Override
  public FileDownload downloadDraftFile(UUID activityDraftId, UUID fileId) {
    var draft = getDraftWithAnyRight(activityDraftId, EActivityRight.MANAGEMENT_RIGHTS);
    requireFileAttached(draft.getFiles(), fileId);
    return fileResourceService.download(fileId);
  }

  private boolean canDownloadActivityFiles(Activity activity) {
    if (isLoggedInUserStaff()) {
      return true;
    }
    return studentRepository
        .findById(loggedInUserService.getLoggedInUser().getId())
        .map(student -> declaredActivityService.isEnrolled(getMainActivityOf(activity), student))
        .orElse(false);
  }

  private void requireFileAttached(List<File> files, UUID fileId) {
    if (files.stream().noneMatch(file -> file.getId().equals(fileId))) {
      throw new FileNotFoundException();
    }
  }

  private boolean isLoggedInUserStaff() {
    try {
      return loggedInUserService.getLoggedInStaff() != null;
    } catch (UserIsNotStaffException e) {
      return false;
    }
  }

  private ActivityDraft getDraftWithRight(UUID activityDraftId, EActivityRight right) {
    var staff = loggedInUserService.getLoggedInStaff();
    var draft =
        activityDraftRepository
            .findById(activityDraftId)
            .orElseThrow(ActivityDraftNotFoundException::new);
    activityAuthorizationService.checkDraftRight(
        staff, draft.getMainActivityId().orElse(activityDraftId), right);
    return draft;
  }

  private ActivityDraft getDraftWithAnyRight(UUID activityDraftId, Set<EActivityRight> rights) {
    var staff = loggedInUserService.getLoggedInStaff();
    var draft =
        activityDraftRepository
            .findById(activityDraftId)
            .orElseThrow(ActivityDraftNotFoundException::new);
    activityAuthorizationService.checkAnyDraftRight(
        staff, draft.getMainActivityId().orElse(activityDraftId), rights);
    return draft;
  }

  @Override
  public PagedResult<Activity> getActivitiesWithFeedbacks(
      List<EFeedbackStatus> statuses, PageCriteria pageCriteria) {
    Staff staff = loggedInUserService.getLoggedInStaff();
    var statusArray =
        statuses == null ? new EFeedbackStatus[0] : statuses.toArray(EFeedbackStatus[]::new);
    return activityRepository.findWithFeedbacks(staff.getId(), pageCriteria, statusArray);
  }

  @Override
  public PagedResult<DeclaredActivityToAssessData> getDeclaredActivitiesToAssess(
      List<EActivityAssessmentStatus> statuses,
      List<EActivityAssessmentType> types,
      PageCriteria pageCriteria) {
    if (!activityAuthorizationService.hasLoggedInStaffAuthorizationOnAnyActivity(
        EActivityRight.EVALUATION)) {
      return new PagedResult<>(
          List.of(), new PageInfo(pageCriteria.page(), pageCriteria.pageSize(), 0));
    }

    Staff staff = loggedInUserService.getLoggedInStaff();
    var pagedResult =
        declaredActivityService.getDeclaredActivitiesToAssessBy(
            staff, statuses, types, pageCriteria);
    var statusByDeclaredActivity =
        declaredActivityService.getDeclaredActivityStatus(pagedResult.content());

    return new PagedResult<>(
        pagedResult.content().stream()
            .map(
                declaredActivity ->
                    new DeclaredActivityToAssessData(
                        declaredActivity, statusByDeclaredActivity.get(declaredActivity)))
            .toList(),
        pagedResult.pageInfo());
  }
}
