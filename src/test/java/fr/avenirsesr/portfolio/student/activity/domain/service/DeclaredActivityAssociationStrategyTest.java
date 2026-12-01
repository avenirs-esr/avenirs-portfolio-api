package fr.avenirsesr.portfolio.student.activity.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PageInfo;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.security.domain.exception.UserNotAuthorizedException;
import fr.avenirsesr.portfolio.shared.domain.port.input.LoggedInUserService;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.activity.domain.data.SubDeclaredActivityAssociationData;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityAlreadyFinishedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityNotFoundException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityUnsubscribedException;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.DeclaredActivityService;
import fr.avenirsesr.portfolio.student.association.domain.data.AssociationSearchResultData;
import fr.avenirsesr.portfolio.student.association.domain.filter.AssociationSearchFilter;
import fr.avenirsesr.portfolio.student.association.domain.model.Association;
import fr.avenirsesr.portfolio.student.association.domain.model.EAssociationContextType;
import fr.avenirsesr.portfolio.student.association.domain.model.EAssociationType;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StudentFixture;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeclaredActivityAssociationStrategyTest {

  @Mock private DeclaredActivityService declaredActivityService;
  @Mock private LoggedInUserService loggedInUserService;

  @InjectMocks private DeclaredActivityAssociationStrategy strategy;

  private Activity subActivityOf(Activity mainActivity, String title, String description) {
    var subActivity =
        ActivityFixture.create().withTitle(title).withDescription(description).toModel();
    subActivity.attachAsSubActivity(mainActivity.getId(), mainActivity.getId());
    return subActivity;
  }

  private DeclaredActivity declaredActivityOf(UUID id, Student student) {
    var declaredActivity = mock(DeclaredActivity.class);
    lenient().when(declaredActivity.getId()).thenReturn(id);
    lenient().when(declaredActivity.getStudent()).thenReturn(student);

    return declaredActivity;
  }

  private DeclaredActivity declaredActivityWithTraceLimit(UUID id, int traceAllowedAssociations) {
    var activity = mock(Activity.class);
    when(activity.getTraceAllowedAssociations()).thenReturn(traceAllowedAssociations);

    var declaredActivity = declaredActivityOf(id, null);
    when(declaredActivity.getActivity()).thenReturn(activity);

    return declaredActivity;
  }

  private DeclaredActivity subDeclaredActivityOf(UUID id, Student student) {
    var declaredActivity = declaredActivityOf(id, student);
    lenient().when(declaredActivity.isSubDeclaredActivity()).thenReturn(true);

    return declaredActivity;
  }

  private Association associationWith(DeclaredActivity declaredActivity, UUID traceId) {
    return Association.create(
        declaredActivity.getId(), traceId, EAssociationType.DECLARED_ACTIVITY_TRACE);
  }

  @Test
  void getContextType_should_return_the_declared_activity_context() {
    assertThat(strategy.getContextType()).isEqualTo(EAssociationContextType.DECLARED_ACTIVITY);
  }

  @Test
  void checkLoggedInStudentOwns_should_throw_when_a_declared_activity_does_not_exist() {
    UUID declaredActivityId = UUID.randomUUID();

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of());

    assertThatThrownBy(() -> strategy.checkLoggedInStudentOwns(List.of(declaredActivityId)))
        .isInstanceOf(DeclaredActivityNotFoundException.class);
  }

  @Test
  void checkLoggedInStudentOwns_should_throw_when_it_belongs_to_another_student() {
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity =
        declaredActivityOf(declaredActivityId, StudentFixture.create().toModel());

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(StudentFixture.create().toModel());

    assertThatThrownBy(() -> strategy.checkLoggedInStudentOwns(List.of(declaredActivityId)))
        .isInstanceOf(UserNotAuthorizedException.class);
  }

  @Test
  void checkLoggedInStudentCanAssociate_should_throw_when_the_student_unsubscribed() {
    var student = StudentFixture.create().toModel();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = declaredActivityOf(declaredActivityId, student);
    when(declaredActivity.isUnsubscribed()).thenReturn(true);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(student);

    assertThatThrownBy(
            () ->
                strategy.checkLoggedInStudentCanAssociate(
                    declaredActivityId, EAssociationType.DECLARED_ACTIVITY_TRACE, 1))
        .isInstanceOf(DeclaredActivityUnsubscribedException.class);
  }

  @Test
  void
      checkLoggedInStudentCanAssociate_should_not_throw_when_the_student_owns_a_subscribed_declared_activity() {
    var student = StudentFixture.create().toModel();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = declaredActivityOf(declaredActivityId, student);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(student);

    strategy.checkLoggedInStudentCanAssociate(
        declaredActivityId, EAssociationType.DECLARED_ACTIVITY_TRACE, 10);
  }

  @Test
  void checkLoggedInStudentCanUnassociate_should_throw_when_the_activity_is_finished() {
    var student = StudentFixture.create().toModel();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = declaredActivityOf(declaredActivityId, student);
    when(declaredActivity.getFinishedAt()).thenReturn(Optional.of(Instant.now()));

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(student);

    assertThatThrownBy(
            () -> strategy.checkLoggedInStudentCanUnassociate(List.of(declaredActivityId)))
        .isInstanceOf(DeclaredActivityAlreadyFinishedException.class);
  }

  @Test
  void checkLoggedInStudentOwns_should_accept_the_declared_activity_of_a_sub_activity() {
    var student = StudentFixture.create().toModel();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = subDeclaredActivityOf(declaredActivityId, student);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(student);

    assertThatCode(() -> strategy.checkLoggedInStudentOwns(List.of(declaredActivityId)))
        .doesNotThrowAnyException();
  }

  @Test
  void
      checkLoggedInStudentCanAssociate_should_accept_the_sub_activity_of_an_ongoing_main_activity() {
    var student = StudentFixture.create().toModel();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = subDeclaredActivityOf(declaredActivityId, student);
    var mainDeclaredActivity = declaredActivityOf(UUID.randomUUID(), student);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
    when(declaredActivityService.getMainDeclaredActivitiesOf(List.of(declaredActivity)))
        .thenReturn(Map.of(declaredActivityId, mainDeclaredActivity));

    assertThatCode(
            () ->
                strategy.checkLoggedInStudentCanAssociate(
                    declaredActivityId, EAssociationType.DECLARED_ACTIVITY_TRACE, 1))
        .doesNotThrowAnyException();
  }

  @Test
  void checkLoggedInStudentCanAssociate_should_throw_when_the_student_left_the_main_activity() {
    var student = StudentFixture.create().toModel();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = subDeclaredActivityOf(declaredActivityId, student);
    var mainDeclaredActivity = declaredActivityOf(UUID.randomUUID(), student);
    when(mainDeclaredActivity.isUnsubscribed()).thenReturn(true);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
    when(declaredActivityService.getMainDeclaredActivitiesOf(List.of(declaredActivity)))
        .thenReturn(Map.of(declaredActivityId, mainDeclaredActivity));

    assertThatThrownBy(
            () ->
                strategy.checkLoggedInStudentCanAssociate(
                    declaredActivityId, EAssociationType.DECLARED_ACTIVITY_TRACE, 1))
        .isInstanceOf(DeclaredActivityUnsubscribedException.class);
  }

  @Test
  void checkLoggedInStudentCanUnassociate_should_throw_when_the_main_activity_is_finished() {
    var student = StudentFixture.create().toModel();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = subDeclaredActivityOf(declaredActivityId, student);
    var mainDeclaredActivity = declaredActivityOf(UUID.randomUUID(), student);
    when(mainDeclaredActivity.getFinishedAt()).thenReturn(Optional.of(Instant.now()));

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
    when(declaredActivityService.getMainDeclaredActivitiesOf(List.of(declaredActivity)))
        .thenReturn(Map.of(declaredActivityId, mainDeclaredActivity));

    assertThatThrownBy(
            () -> strategy.checkLoggedInStudentCanUnassociate(List.of(declaredActivityId)))
        .isInstanceOf(DeclaredActivityAlreadyFinishedException.class);
  }

  @Test
  void getAssociationLimits_should_return_the_trace_limit_of_the_limited_declared_activities() {
    UUID firstId = UUID.randomUUID();
    UUID secondId = UUID.randomUUID();

    var first = declaredActivityWithTraceLimit(firstId, 3);
    var second = declaredActivityWithTraceLimit(secondId, 1);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(firstId, secondId)))
        .thenReturn(List.of(first, second));

    var limits =
        strategy.getAssociationLimits(
            List.of(firstId, secondId), EAssociationType.DECLARED_ACTIVITY_TRACE);

    assertThat(limits).isEqualTo(Map.of(firstId, 3, secondId, 1));
  }

  @Test
  void getAssociationLimits_should_not_return_the_declared_activities_with_unlimited_traces() {
    UUID limitedId = UUID.randomUUID();
    UUID unlimitedId = UUID.randomUUID();

    var limited = declaredActivityWithTraceLimit(limitedId, 2);
    var unlimited = declaredActivityWithTraceLimit(unlimitedId, -1);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(limitedId, unlimitedId)))
        .thenReturn(List.of(limited, unlimited));

    var limits =
        strategy.getAssociationLimits(
            List.of(limitedId, unlimitedId), EAssociationType.DECLARED_ACTIVITY_TRACE);

    assertThat(limits).isEqualTo(Map.of(limitedId, 2));
  }

  @Test
  void getAssociationLimits_should_return_nothing_for_another_association_type() {
    var limits =
        strategy.getAssociationLimits(
            List.of(UUID.randomUUID()), EAssociationType.DECLARED_ACTIVITY_DECLARED_SKILL);

    assertThat(limits).isEmpty();
    verify(declaredActivityService, never()).findAllDeclaredActivitiesByIds(any());
  }

  @Test
  void search_should_disable_the_finished_declared_activities() {
    UUID declaredActivityId = UUID.randomUUID();
    var pageCriteria = new PageCriteria(0, 10);

    var activity = mock(Activity.class);
    when(activity.getTitle()).thenReturn("Activity");
    when(activity.getThematic()).thenReturn(EActivityThematic.EXPERIENCES);

    var declaredActivity = mock(DeclaredActivity.class);
    when(declaredActivity.getId()).thenReturn(declaredActivityId);
    when(declaredActivity.getActivity()).thenReturn(activity);
    when(declaredActivity.getFinishedAt()).thenReturn(Optional.of(Instant.now()));

    when(declaredActivityService.searchDeclaredActivity("kw", pageCriteria))
        .thenReturn(new PagedResult<>(List.of(declaredActivity), new PageInfo(0, 10, 1)));
    when(declaredActivityService.getSubDeclaredActivitiesOf(List.of(declaredActivity)))
        .thenReturn(Map.of(declaredActivityId, List.of()));

    var result = strategy.search("kw", AssociationSearchFilter.NONE, pageCriteria);

    assertThat(result.content())
        .containsExactly(
            new AssociationSearchResultData(
                declaredActivityId, "Activity", EActivityThematic.EXPERIENCES.name(), true));
  }

  @Test
  void search_should_return_the_declared_activities_of_the_sub_activities_as_children() {
    var student = StudentFixture.create().toModel();
    var pageCriteria = new PageCriteria(0, 10);
    var activity =
        ActivityFixture.create()
            .withTitle("Activity")
            .withThematic(EActivityThematic.EXPERIENCES)
            .withDescription("<p>Activity</p>")
            .toModel();
    var declaredActivity =
        DeclaredActivity.create(UUID.randomUUID(), student, activity, null, null, null, null, null);
    var firstSubDeclaredActivity =
        DeclaredActivity.createSubDeclaredActivity(
            student, subActivityOf(activity, "Sub-activity", "<p>Sub-activity</p>"));
    var secondSubDeclaredActivity =
        DeclaredActivity.createSubDeclaredActivity(
            student, subActivityOf(activity, "Review", "<p>Review</p>"));

    when(declaredActivityService.searchDeclaredActivity("sub-activity", pageCriteria))
        .thenReturn(new PagedResult<>(List.of(declaredActivity), new PageInfo(0, 10, 1)));
    when(declaredActivityService.getSubDeclaredActivitiesOf(List.of(declaredActivity)))
        .thenReturn(
            Map.of(
                declaredActivity.getId(),
                List.of(firstSubDeclaredActivity, secondSubDeclaredActivity)));

    var result = strategy.search("sub-activity", AssociationSearchFilter.NONE, pageCriteria);

    assertThat(result.content())
        .containsExactly(
            new AssociationSearchResultData(
                declaredActivity.getId(),
                "Activity",
                EActivityThematic.EXPERIENCES.name(),
                false,
                false,
                null,
                List.of(
                    new AssociationSearchResultData(
                        firstSubDeclaredActivity.getId(), "Sub-activity", null, false),
                    new AssociationSearchResultData(
                        secondSubDeclaredActivity.getId(), "Review", null, false))));
    assertThat(result.pageInfo()).isEqualTo(new PageInfo(0, 10, 1));
  }

  @Test
  void search_should_disable_the_sub_activities_of_a_finished_declared_activity() {
    var student = StudentFixture.create().toModel();
    var pageCriteria = new PageCriteria(0, 10);
    var activity = ActivityFixture.create().withThematic(EActivityThematic.EXPERIENCES).toModel();
    var declaredActivity =
        DeclaredActivity.create(
            UUID.randomUUID(), student, activity, Instant.now(), null, null, null, Instant.now());
    var subDeclaredActivity =
        DeclaredActivity.createSubDeclaredActivity(
            student, subActivityOf(activity, "Sub-activity", "<p>Sub-activity</p>"));

    when(declaredActivityService.searchDeclaredActivity("kw", pageCriteria))
        .thenReturn(new PagedResult<>(List.of(declaredActivity), new PageInfo(0, 10, 1)));
    when(declaredActivityService.getSubDeclaredActivitiesOf(List.of(declaredActivity)))
        .thenReturn(Map.of(declaredActivity.getId(), List.of(subDeclaredActivity)));

    var result = strategy.search("kw", AssociationSearchFilter.NONE, pageCriteria);

    assertThat(result.content())
        .singleElement()
        .satisfies(
            data -> {
              assertThat(data.disabled()).isTrue();
              assertThat(data.children())
                  .singleElement()
                  .satisfies(child -> assertThat(child.disabled()).isTrue());
            });
  }

  @Test
  void toAssociatedElements_should_return_the_declared_activities_with_their_status() {
    UUID traceId = UUID.randomUUID();
    UUID declaredActivityId = UUID.randomUUID();

    var declaredActivity = mock(DeclaredActivity.class);
    when(declaredActivity.getId()).thenReturn(declaredActivityId);

    var association =
        Association.create(declaredActivityId, traceId, EAssociationType.DECLARED_ACTIVITY_TRACE);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of(declaredActivity));
    when(declaredActivityService.getDeclaredActivityStatus(List.of(declaredActivity)))
        .thenReturn(Map.of(declaredActivity, EDeclaredActivityStatus.IN_PROGRESS));

    var result = strategy.toAssociatedElements(List.of(association), Trace.class, false);

    assertThat(result.declaredActivityAssociations())
        .singleElement()
        .satisfies(
            data -> {
              assertThat(data.associationId()).isEqualTo(association.getId());
              assertThat(data.declaredActivity()).isEqualTo(declaredActivity);
              assertThat(data.status()).isEqualTo(EDeclaredActivityStatus.IN_PROGRESS);
            });
  }

  @Test
  void toAssociatedElements_should_leave_out_the_declared_activities_not_ongoing_when_asked() {
    UUID traceId = UUID.randomUUID();
    var ongoing = declaredActivityOf(UUID.randomUUID(), null);
    var completed = declaredActivityOf(UUID.randomUUID(), null);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(
            List.of(ongoing.getId(), completed.getId())))
        .thenReturn(List.of(ongoing, completed));
    when(declaredActivityService.getDeclaredActivityStatus(List.of(ongoing, completed)))
        .thenReturn(
            Map.of(
                ongoing,
                EDeclaredActivityStatus.IN_PROGRESS,
                completed,
                EDeclaredActivityStatus.COMPLETED));

    var result =
        strategy.toAssociatedElements(
            List.of(associationWith(ongoing, traceId), associationWith(completed, traceId)),
            Trace.class,
            true);

    assertThat(result.declaredActivityAssociations())
        .singleElement()
        .satisfies(data -> assertThat(data.declaredActivity()).isEqualTo(ongoing));
  }

  @Test
  void toAssociatedElements_should_nest_the_sub_activities_under_their_main_activity() {
    UUID traceId = UUID.randomUUID();
    UUID subDeclaredActivityId = UUID.randomUUID();
    var mainDeclaredActivity = declaredActivityOf(UUID.randomUUID(), null);
    var otherDeclaredActivity = declaredActivityOf(UUID.randomUUID(), null);
    var subDeclaredActivity = subDeclaredActivityOf(subDeclaredActivityId, null);
    var otherAssociation = associationWith(otherDeclaredActivity, traceId);
    var subAssociation = associationWith(subDeclaredActivity, traceId);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(
            List.of(subDeclaredActivityId, otherDeclaredActivity.getId())))
        .thenReturn(List.of(subDeclaredActivity, otherDeclaredActivity));
    when(declaredActivityService.getMainDeclaredActivitiesOf(
            List.of(subDeclaredActivity, otherDeclaredActivity)))
        .thenReturn(Map.of(subDeclaredActivityId, mainDeclaredActivity));
    when(declaredActivityService.getDeclaredActivityStatus(
            List.of(mainDeclaredActivity, otherDeclaredActivity)))
        .thenReturn(
            Map.of(
                mainDeclaredActivity,
                EDeclaredActivityStatus.IN_PROGRESS,
                otherDeclaredActivity,
                EDeclaredActivityStatus.COMPLETED));

    var result =
        strategy.toAssociatedElements(
            List.of(subAssociation, otherAssociation), Trace.class, false);

    assertThat(result.declaredActivityAssociations())
        .satisfiesExactly(
            data -> {
              assertThat(data.associationId()).isNull();
              assertThat(data.declaredActivity()).isEqualTo(mainDeclaredActivity);
              assertThat(data.status()).isEqualTo(EDeclaredActivityStatus.IN_PROGRESS);
              assertThat(data.subAssociations())
                  .singleElement()
                  .satisfies(
                      association -> {
                        assertThat(association.associationId()).isEqualTo(subAssociation.getId());
                        assertThat(association.subDeclaredActivity())
                            .isEqualTo(subDeclaredActivity);
                      });
            },
            data -> {
              assertThat(data.associationId()).isEqualTo(otherAssociation.getId());
              assertThat(data.declaredActivity()).isEqualTo(otherDeclaredActivity);
              assertThat(data.subAssociations()).isEmpty();
            });
  }

  @Test
  void
      toAssociatedElements_should_attach_the_sub_activities_to_the_association_of_their_main_activity() {
    UUID traceId = UUID.randomUUID();
    UUID subDeclaredActivityId = UUID.randomUUID();
    var mainDeclaredActivity = declaredActivityOf(UUID.randomUUID(), null);
    var subDeclaredActivity = subDeclaredActivityOf(subDeclaredActivityId, null);
    var mainAssociation = associationWith(mainDeclaredActivity, traceId);
    var subAssociation = associationWith(subDeclaredActivity, traceId);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(
            List.of(mainDeclaredActivity.getId(), subDeclaredActivityId)))
        .thenReturn(List.of(mainDeclaredActivity, subDeclaredActivity));
    when(declaredActivityService.getMainDeclaredActivitiesOf(
            List.of(mainDeclaredActivity, subDeclaredActivity)))
        .thenReturn(Map.of(subDeclaredActivityId, mainDeclaredActivity));
    when(declaredActivityService.getDeclaredActivityStatus(List.of(mainDeclaredActivity)))
        .thenReturn(Map.of(mainDeclaredActivity, EDeclaredActivityStatus.IN_PROGRESS));

    var result =
        strategy.toAssociatedElements(List.of(mainAssociation, subAssociation), Trace.class, false);

    assertThat(result.declaredActivityAssociations())
        .singleElement()
        .satisfies(
            data -> {
              assertThat(data.associationId()).isEqualTo(mainAssociation.getId());
              assertThat(data.subAssociations())
                  .extracting(SubDeclaredActivityAssociationData::associationId)
                  .containsExactly(subAssociation.getId());
            });
  }

  @Test
  void
      toAssociatedElements_should_leave_out_the_sub_activities_of_a_main_activity_not_ongoing_when_asked() {
    UUID traceId = UUID.randomUUID();
    UUID subDeclaredActivityId = UUID.randomUUID();
    var mainDeclaredActivity = declaredActivityOf(UUID.randomUUID(), null);
    var subDeclaredActivity = subDeclaredActivityOf(subDeclaredActivityId, null);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(subDeclaredActivityId)))
        .thenReturn(List.of(subDeclaredActivity));
    when(declaredActivityService.getMainDeclaredActivitiesOf(List.of(subDeclaredActivity)))
        .thenReturn(Map.of(subDeclaredActivityId, mainDeclaredActivity));
    when(declaredActivityService.getDeclaredActivityStatus(List.of(mainDeclaredActivity)))
        .thenReturn(Map.of(mainDeclaredActivity, EDeclaredActivityStatus.COMPLETED));

    var result =
        strategy.toAssociatedElements(
            List.of(associationWith(subDeclaredActivity, traceId)), Trace.class, true);

    assertThat(result.declaredActivityAssociations()).isEmpty();
  }

  @Test
  void toAssociatedElements_should_throw_when_a_declared_activity_is_missing() {
    UUID traceId = UUID.randomUUID();
    UUID declaredActivityId = UUID.randomUUID();

    var association =
        Association.create(declaredActivityId, traceId, EAssociationType.DECLARED_ACTIVITY_TRACE);

    when(declaredActivityService.findAllDeclaredActivitiesByIds(List.of(declaredActivityId)))
        .thenReturn(List.of());
    when(declaredActivityService.getDeclaredActivityStatus(List.of())).thenReturn(Map.of());

    assertThatThrownBy(
            () -> strategy.toAssociatedElements(List.of(association), Trace.class, false))
        .isInstanceOf(DeclaredActivityNotFoundException.class);
  }
}
