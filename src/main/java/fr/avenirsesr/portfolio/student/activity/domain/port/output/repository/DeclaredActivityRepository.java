package fr.avenirsesr.portfolio.student.activity.domain.port.output.repository;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.SortCriteria;
import fr.avenirsesr.portfolio.common.data.domain.port.output.repository.GenericRepositoryPort;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeclaredActivityRepository extends GenericRepositoryPort<DeclaredActivity> {
  List<DeclaredActivity> findAllByStudent(Student student, FetchGraph fetchGraph);

  PagedResult<DeclaredActivity> findAllByStudent(
      Student student, String keyword, PageCriteria pageCriteria, FetchGraph fetchGraph);

  List<DeclaredActivity> findAllByActivityIdAndStudent(
      List<UUID> activityIds, Student student, FetchGraph fetchGraph);

  PagedResult<DeclaredActivity> findStudentActivitiesByProgressAndDate(
      Student student,
      String keyword,
      List<EActivityThematic> thematics,
      List<EDeclaredActivityStatus> statuses,
      SortCriteria sortCriterias,
      PageCriteria pageCriteria,
      Boolean isValorized,
      FetchGraph fetchGraph);

  PagedResult<DeclaredActivity> findAllSubmittedForAssessmentBy(
      UUID staffId,
      Collection<EActivityAssessmentStatus> statuses,
      Collection<EActivityAssessmentType> types,
      PageCriteria pageCriteria,
      FetchGraph fetchGraph);

  Optional<DeclaredActivity> findByActivity(Student student, Activity activity);

  Optional<DeclaredActivity> findByStudentIdAndActivityId(UUID studentId, UUID activityId);

  int countEnrolledByActivity(Activity activity);

  int countUnsubscribedByActivitySince(Activity activity, Instant since);

  List<DeclaredActivity> findAllEnrolledByActivity(Activity activity, FetchGraph fetchGraph);

  List<DeclaredActivity> findAllEnrolledNotViewedSince(
      Activity activity, Instant since, FetchGraph fetchGraph);

  List<UUID> findEnrolledStudentIdsByActivity(Activity activity);

  List<DeclaredActivity> findAllByActivity(Activity activity, FetchGraph fetchGraph);

  List<DeclaredActivity> findAllByActivityIds(List<UUID> activityIds, FetchGraph fetchGraph);

  List<DeclaredActivity> findAllByStudentAndMainActivityIds(
      Student student, List<UUID> mainActivityIds, FetchGraph fetchGraph);

  List<DeclaredActivity> findAllByStudentIdsAndActivityIds(
      Collection<UUID> studentIds, Collection<UUID> activityIds, FetchGraph fetchGraph);
}
