package fr.avenirsesr.portfolio.staff.activity.domain.port.input;

import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.common.file.domain.model.FileContent;
import fr.avenirsesr.portfolio.common.file.domain.model.FileDownload;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityDashboardData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityPresentationData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffLibraryData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityTargetsData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityWithStudentStatusData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.InactiveStudentData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityAssessment;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityDraft;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityNode;
import fr.avenirsesr.portfolio.staff.activity.domain.model.DraftFileUpload;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityToAssessData;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ActivityService {
  Activity create(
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
      List<String> links);

  Activity createSubActivity(
      UUID id,
      UUID previousActivityId,
      String title,
      String description,
      String recommendedCompletionContexts,
      LocalDate startDate,
      LocalDate endDate,
      int traceAllowedAssociations,
      List<String> links);

  Activity publish(UUID activityDraftId);

  Activity unpublish(UUID activityId);

  void deleteDraft(UUID activityDraftId);

  void deleteActivityDefinitively(UUID activityId);

  Activity getActivityById(UUID id);

  ActivityDraft getActivityDraftById(UUID id);

  Activity getMainActivityOf(Activity activity);

  List<Activity> getSubActivitiesOf(UUID activityId);

  void requireMainActivity(ActivityNode activity);

  List<SubActivityOverviewData> getSubActivityOverviews(UUID activityId);

  List<SubActivityOverviewData> getDraftSubActivityOverviews(UUID activityDraftId);

  ActivityTargetsData resolveTargets(List<UUID> targetInstitutionIds, List<UUID> targetGroupIds);

  ActivityPresentationData getActivityPresentation(EActivityStatus activityStatus, UUID id);

  ActivityDashboardData getActivityDashboard(UUID activityId);

  List<InactiveStudentData> getInactiveStudents(UUID activityId);

  Map<EActivityThematic, List<Activity>> getActivityNavigation();

  PagedResult<ActivityWithStudentStatusData> activitiesView(
      EActivityThematic thematic, PageCriteria pageCriteria);

  PagedResult<ActivityWithStudentStatusData> latestActivitiesView(PageCriteria pageCriteria);

  PagedResult<ActivityStaffOverviewData> staffActivityWorkingSpace(
      PageCriteria pageCriteria, EActivityStatus activityStatus);

  PagedResult<ActivityStaffLibraryData> staffActivityLibrary(
      EActivityThematic thematic, PageCriteria pageCriteria);

  ActivityDraft createActivityDraft(String title);

  ActivityDraft createSubActivityDraft(UUID activityDraftId, String title);

  void updateSubActivityDraftsOrder(UUID activityDraftId, List<UUID> orderedSubActivityIds);

  void deleteSubActivityDraft(UUID activityDraftId, UUID subActivityId);

  ActivityDraft updateActivityDraft(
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
      ActivityAssessment assessment);

  ActivityDraft createDraftFromActivity(UUID activityId);

  ActivityDraft duplicateActivity(UUID activityId, String title);

  Boolean hasEnrolledStudents(UUID activityId);

  Boolean hasDraftForActivity(UUID activityId);

  File uploadDraftBanner(
      UUID activityDraftId, String fileName, String mimeType, long size, FileContent content);

  void deleteDraftBanner(UUID activityDraftId);

  File addDraftFile(
      UUID activityDraftId, String fileName, String mimeType, long size, FileContent content);

  void deleteDraftFile(UUID activityDraftId, UUID fileId);

  List<File> addDraftFiles(UUID activityDraftId, List<DraftFileUpload> uploads);

  void deleteDraftFiles(UUID activityDraftId, Collection<UUID> fileIds);

  FileDownload downloadActivityFile(UUID activityId, UUID fileId);

  FileDownload downloadDraftFile(UUID activityDraftId, UUID fileId);

  PagedResult<Activity> getActivitiesWithFeedbacks(
      List<EFeedbackStatus> statuses, PageCriteria pageCriteria);

  PagedResult<DeclaredActivityToAssessData> getDeclaredActivitiesToAssess(
      List<EActivityAssessmentStatus> statuses,
      List<EActivityAssessmentType> types,
      PageCriteria pageCriteria);
}
