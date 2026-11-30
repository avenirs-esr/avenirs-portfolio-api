package fr.avenirsesr.portfolio.student.activity.domain.model;

import fr.avenirsesr.portfolio.common.data.domain.model.AvenirsBaseModel;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityOperationNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityRequiredException;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public class DeclaredActivity extends AvenirsBaseModel {
  private final Student student;
  private final Activity activity;

  @Getter(AccessLevel.NONE)
  private Instant startedAt;

  private String reflection;
  private LocalDate startDate;
  private LocalDate endDate;

  @Getter(AccessLevel.NONE)
  private Instant finishedAt;

  @Getter(AccessLevel.NONE)
  private Instant submittedAt;

  private boolean valorized;

  @Getter(AccessLevel.NONE)
  private Instant unsubscribedAt;

  @Getter(AccessLevel.NONE)
  private DeclaredActivityAssessment assessment;

  private DeclaredActivity(
      UUID id,
      Student student,
      Activity activity,
      Instant startedAt,
      String reflection,
      LocalDate startDate,
      LocalDate endDate,
      Instant finishedAt,
      Instant submittedAt,
      boolean valorized,
      Instant unsubscribedAt,
      DeclaredActivityAssessment assessment,
      Instant createdAt,
      Instant updatedAt) {
    super(id, createdAt, updatedAt);
    this.student = student;
    this.activity = activity;
    this.startedAt = startedAt;
    this.reflection = reflection;
    this.startDate = startDate;
    this.endDate = endDate;
    this.finishedAt = finishedAt;
    this.submittedAt = submittedAt;
    this.valorized = valorized;
    this.unsubscribedAt = unsubscribedAt;
    this.assessment = assessment;
  }

  public static DeclaredActivity create(
      UUID id,
      Student student,
      Activity activity,
      Instant startedAt,
      String reflection,
      LocalDate startDate,
      LocalDate endDate,
      Instant finishedAt) {
    return new DeclaredActivity(
        id,
        student,
        activity,
        startedAt,
        reflection,
        startDate,
        endDate,
        finishedAt,
        null,
        false,
        null,
        null,
        Instant.now(),
        Instant.now());
  }

  public static DeclaredActivity createSubDeclaredActivity(Student student, Activity subActivity) {
    if (!subActivity.isSubActivity()) {
      throw new SubActivityRequiredException();
    }

    return create(UUID.randomUUID(), student, subActivity, null, null, null, null, null);
  }

  public static DeclaredActivity toDomain(
      UUID id,
      Student student,
      Activity activity,
      Instant startedAt,
      String reflection,
      LocalDate startDate,
      LocalDate endDate,
      Instant finishedAt,
      Instant submittedAt,
      boolean valorized,
      Instant unsubscribedAt,
      DeclaredActivityAssessment assessment,
      Instant createdAt,
      Instant updatedAt) {
    return new DeclaredActivity(
        id,
        student,
        activity,
        startedAt,
        reflection,
        startDate,
        endDate,
        finishedAt,
        submittedAt,
        valorized,
        unsubscribedAt,
        assessment,
        createdAt,
        updatedAt);
  }

  public Optional<Instant> getFinishedAt() {
    return Optional.ofNullable(finishedAt);
  }

  public Optional<Instant> getSubmittedAt() {
    return Optional.ofNullable(submittedAt);
  }

  public Optional<Instant> getStartedAt() {
    return Optional.ofNullable(startedAt);
  }

  public Optional<Instant> getUnsubscribedAt() {
    return Optional.ofNullable(unsubscribedAt);
  }

  public Optional<DeclaredActivityAssessment> getAssessment() {
    return Optional.ofNullable(assessment);
  }

  public void unsubscribe(Instant unsubscribedAt) {
    setUnsubscribedAt(unsubscribedAt);
  }

  public boolean isSubDeclaredActivity() {
    return activity != null && activity.isSubActivity();
  }

  public boolean isUnsubscribed() {
    return unsubscribedAt != null;
  }

  public void setStartedAt(Instant startedAt) {
    this.startedAt = requireUnchangedIfSubDeclaredActivity(this.startedAt, startedAt);
  }

  public void setReflection(String reflection) {
    this.reflection = requireUnchangedIfSubDeclaredActivity(this.reflection, reflection);
  }

  public void setStartDate(LocalDate startDate) {
    this.startDate = requireUnchangedIfSubDeclaredActivity(this.startDate, startDate);
  }

  public void setEndDate(LocalDate endDate) {
    this.endDate = requireUnchangedIfSubDeclaredActivity(this.endDate, endDate);
  }

  public void setFinishedAt(Instant finishedAt) {
    this.finishedAt = requireUnchangedIfSubDeclaredActivity(this.finishedAt, finishedAt);
  }

  public void setSubmittedAt(Instant submittedAt) {
    this.submittedAt = requireUnchangedIfSubDeclaredActivity(this.submittedAt, submittedAt);
  }

  public void setValorized(boolean valorized) {
    this.valorized = requireUnchangedIfSubDeclaredActivity(this.valorized, valorized);
  }

  public void setUnsubscribedAt(Instant unsubscribedAt) {
    this.unsubscribedAt =
        requireUnchangedIfSubDeclaredActivity(this.unsubscribedAt, unsubscribedAt);
  }

  public void setAssessment(DeclaredActivityAssessment assessment) {
    this.assessment = requireUnchangedIfSubDeclaredActivity(this.assessment, assessment);
  }

  private <T> T requireUnchangedIfSubDeclaredActivity(T currentValue, T newValue) {
    if (isSubDeclaredActivity() && !Objects.equals(currentValue, newValue)) {
      throw new SubActivityOperationNotAllowedException();
    }

    return newValue;
  }
}
