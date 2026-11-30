package fr.avenirsesr.portfolio.student.activity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityOperationNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityRequiredException;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StudentFixture;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DeclaredActivityTest {

  private final Student student = StudentFixture.create().toModel();

  @Test
  void createSubDeclaredActivity_should_link_the_student_to_the_sub_activity_without_tracking() {
    BddLogger.given("A student and a sub-activity of an activity");
    Activity subActivity = subActivity();

    BddLogger.when("The declared activity of the sub-activity is created");
    DeclaredActivity subDeclaredActivity =
        DeclaredActivity.createSubDeclaredActivity(student, subActivity);

    BddLogger.then("It links the student to the sub-activity and holds no tracking");
    assertThat(subDeclaredActivity.getId()).isNotNull();
    assertThat(subDeclaredActivity.getStudent()).isEqualTo(student);
    assertThat(subDeclaredActivity.getActivity()).isSameAs(subActivity);
    assertThat(subDeclaredActivity.isSubDeclaredActivity()).isTrue();
    assertThat(subDeclaredActivity.getStartedAt()).isEmpty();
    assertThat(subDeclaredActivity.getFinishedAt()).isEmpty();
    assertThat(subDeclaredActivity.getSubmittedAt()).isEmpty();
    assertThat(subDeclaredActivity.getUnsubscribedAt()).isEmpty();
    assertThat(subDeclaredActivity.getAssessment()).isEmpty();
    assertThat(subDeclaredActivity.getReflection()).isNull();
    assertThat(subDeclaredActivity.getStartDate()).isNull();
    assertThat(subDeclaredActivity.getEndDate()).isNull();
    assertThat(subDeclaredActivity.isValorized()).isFalse();
  }

  @Test
  void createSubDeclaredActivity_should_reject_a_main_activity() {
    BddLogger.given("A student and a main activity");
    Activity activity = ActivityFixture.create().toModel();

    BddLogger.when("The declared activity of a sub-activity is created for it");

    BddLogger.then("A SubActivityRequiredException is thrown");
    assertThatThrownBy(() -> DeclaredActivity.createSubDeclaredActivity(student, activity))
        .isInstanceOf(SubActivityRequiredException.class);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("trackingChanges")
  void a_sub_declared_activity_should_reject_any_change_of_its_tracking(
      String field, Consumer<DeclaredActivity> change) {
    BddLogger.given("The declared activity of a sub-activity");
    DeclaredActivity subDeclaredActivity =
        DeclaredActivity.createSubDeclaredActivity(student, subActivity());

    BddLogger.when("Its " + field + " is changed");

    BddLogger.then("A SubActivityOperationNotAllowedException is thrown");
    assertThatThrownBy(() -> change.accept(subDeclaredActivity))
        .isInstanceOf(SubActivityOperationNotAllowedException.class);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("trackingChanges")
  void a_main_declared_activity_should_accept_any_change_of_its_tracking(
      String field, Consumer<DeclaredActivity> change) {
    BddLogger.given("The declared activity of a main activity");
    DeclaredActivity declaredActivity =
        DeclaredActivity.create(
            UUID.randomUUID(),
            student,
            ActivityFixture.create().toModel(),
            null,
            null,
            null,
            null,
            null);

    BddLogger.when("Its " + field + " is changed");

    BddLogger.then("The change is accepted");
    assertThatCode(() -> change.accept(declaredActivity)).doesNotThrowAnyException();
  }

  @Test
  void a_sub_declared_activity_should_accept_its_unchanged_values() {
    BddLogger.given("The declared activity of a sub-activity");
    DeclaredActivity subDeclaredActivity =
        DeclaredActivity.createSubDeclaredActivity(student, subActivity());

    BddLogger.when("Its empty tracking is set again");

    BddLogger.then("Nothing is rejected");
    assertThatCode(
            () -> {
              subDeclaredActivity.setStartedAt(null);
              subDeclaredActivity.setReflection(null);
              subDeclaredActivity.setValorized(false);
              subDeclaredActivity.setUnsubscribedAt(null);
              subDeclaredActivity.setAssessment(null);
            })
        .doesNotThrowAnyException();
  }

  static Stream<Arguments> trackingChanges() {
    return Stream.of(
        change("startedAt", declaredActivity -> declaredActivity.setStartedAt(Instant.now())),
        change("reflection", declaredActivity -> declaredActivity.setReflection("Ma réflexion")),
        change("startDate", declaredActivity -> declaredActivity.setStartDate(LocalDate.now())),
        change("endDate", declaredActivity -> declaredActivity.setEndDate(LocalDate.now())),
        change("finishedAt", declaredActivity -> declaredActivity.setFinishedAt(Instant.now())),
        change("submittedAt", declaredActivity -> declaredActivity.setSubmittedAt(Instant.now())),
        change("valorized", declaredActivity -> declaredActivity.setValorized(true)),
        change("unsubscribedAt", declaredActivity -> declaredActivity.unsubscribe(Instant.now())),
        change(
            "assessment",
            declaredActivity -> declaredActivity.setAssessment(aRequestedAssessment())));
  }

  private static Arguments change(String field, Consumer<DeclaredActivity> change) {
    return Arguments.of(field, change);
  }

  private static DeclaredActivityAssessment aRequestedAssessment() {
    return DeclaredActivityAssessment.requested(Instant.now());
  }

  private Activity subActivity() {
    Activity subActivity = ActivityFixture.create().toModel();
    subActivity.attachAsSubActivity(UUID.randomUUID(), UUID.randomUUID());
    return subActivity;
  }
}
