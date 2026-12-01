package fr.avenirsesr.portfolio.student.activity.domain.model.enums;

public enum EDeclaredActivityStatus {
  SUBSCRIBED,
  IN_PROGRESS,
  SUBMITTED_FOR_FEEDBACK,
  SUBMITTED_FOR_ASSESSMENT,
  CONSULTED,
  COMPLETED,
  UNSUBSCRIBED;

  public boolean isOngoing() {
    return this != UNSUBSCRIBED && this != COMPLETED && this != SUBMITTED_FOR_ASSESSMENT;
  }
}
