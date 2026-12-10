package fr.avenirsesr.portfolio.student.activity.domain.data;

import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Represents the details of a feedback. The {@code feedback} and {@code attachments} fields may be
 * respectively {@code null} and empty when the feedback has not yet been submitted (status other
 * than {@link EFeedbackStatus#SUBMITTED}), in order to hide the staff answer from the student until
 * the review is finalised.
 *
 * <p>The {@code subActivities} are the sub-activities of the activity, in their order, and the
 * {@code associations} hold one entry for each of them.
 */
public record FeedbackData(
    UUID id,
    Instant createdAt,
    Instant updatedAt,
    DeclaredActivity declaredActivity,
    String reflexion,
    String feedback,
    EFeedbackStatus status,
    int iteration,
    DeclaredActivityAssociationsData associations,
    List<File> attachments,
    List<SubActivityOverviewData> subActivities) {}
