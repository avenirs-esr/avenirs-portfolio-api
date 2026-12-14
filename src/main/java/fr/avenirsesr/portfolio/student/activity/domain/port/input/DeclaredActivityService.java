package fr.avenirsesr.portfolio.student.activity.domain.port.input;

import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.SortCriteria;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssessmentDetailsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssociationsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityDetailsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.SubDeclaredActivityDetailsData;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.SubActivityAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.skill.domain.model.SkillProgress;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface DeclaredActivityService {
  PagedResult<DeclaredActivity> getDeclaredActivities(
      PageCriteria pageCriteria,
      String keyword,
      List<EActivityThematic> thematics,
      List<EDeclaredActivityStatus> statuses,
      SortCriteria sortCriterias,
      Boolean isValorized);

  List<DeclaredActivity> getAllDeclaredActivitiesOf(Student student);

  PagedResult<DeclaredActivity> getDeclaredActivitiesToAssessBy(
      Staff staff,
      List<EActivityAssessmentStatus> statuses,
      List<EActivityAssessmentType> types,
      PageCriteria pageCriteria);

  Optional<DeclaredActivity> getByActivity(Activity activity);

  Map<UUID, DeclaredActivity> getMainDeclaredActivitiesOf(
      List<DeclaredActivity> declaredActivities);

  Map<UUID, List<DeclaredActivity>> getSubDeclaredActivitiesOf(
      List<DeclaredActivity> mainDeclaredActivities);

  List<SubActivityAssociations> getSubAssociationsOf(DeclaredActivity mainDeclaredActivity);

  DeclaredActivityAssociationsData getAssociationsDetails(
      List<Trace> traces,
      List<SkillProgress> skillProgresses,
      List<DeclaredExperience> declaredExperiences,
      List<SubActivityAssociations> subAssociations,
      List<SubActivityOverviewData> subActivities);

  DeclaredActivity subscribe(UUID activityId, LocalDate startDate, LocalDate endDate);

  DeclaredActivity subscribe(
      UUID declaredActivityId, UUID activityId, LocalDate startDate, LocalDate endDate);

  void unsubscribeMultiple(List<UUID> activityIds);

  void finish(UUID declaredActivityId);

  void submitForAssessment(UUID declaredActivityId);

  void updateReflection(UUID declaredActivityId, String reflection);

  void sendAssessment(UUID declaredActivityId, String comment, Integer grade, Boolean validation);

  DeclaredActivityDetailsData getDeclaredActivityDetails(UUID declaredActivityId);

  SubDeclaredActivityDetailsData getSubActivityDetails(UUID declaredActivityId, UUID subActivityId);

  DeclaredActivityAssessmentDetailsData getAssessmentDetails(UUID declaredActivityId);

  void updateDeclaredActivity(
      UUID declaredActivityId, LocalDate startDate, LocalDate endDate, Boolean valorized);

  PagedResult<DeclaredActivity> searchDeclaredActivity(String keyword, PageCriteria pageCriteria);

  List<DeclaredActivity> findAllDeclaredActivitiesByIds(List<UUID> ids);

  boolean areDeclaredActivitiesUnlocked(List<UUID> declaredActivityIds);

  void checkDeclaredActivitiesUnlocked(List<UUID> declaredActivityIds);

  Map<DeclaredActivity, EDeclaredActivityStatus> getDeclaredActivityStatus(
      List<DeclaredActivity> declaredActivities);

  EDeclaredActivityStatus getDeclaredActivityStatus(DeclaredActivity declaredActivity);

  DeclaredActivity fetchActivityAndCheckLoggedInStudentAuthorization(UUID declaredActivityId);

  DeclaredActivity fetchOwnMainDeclaredActivity(UUID declaredActivityId);

  int countEnrolledStudents(Activity activity);

  int countUnsubscriptionsSince(Activity activity, Instant since);

  List<DeclaredActivity> getEnrolledStudents(Activity activity);

  List<DeclaredActivity> getEnrolledStudentsNotViewedSince(Activity activity, Instant since);

  List<UUID> getEnrolledStudentIds(Activity activity);

  boolean isEnrolled(Activity activity, Student student);

  void delete(UUID declaredActivityId);

  void deleteAllOfActivity(Activity activity);

  void createAllOfSubActivities(List<Activity> subActivities);

  void deleteAllOfSubActivities(List<Activity> subActivities);
}
