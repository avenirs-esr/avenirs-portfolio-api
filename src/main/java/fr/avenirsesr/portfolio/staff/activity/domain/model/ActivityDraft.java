package fr.avenirsesr.portfolio.staff.activity.domain.model;

import fr.avenirsesr.portfolio.common.data.domain.model.AvenirsBaseModel;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Setter
public class ActivityDraft extends AvenirsBaseModel implements ActivityNode {
  @Getter private final Staff author;
  @Getter private String title;

  private EActivityThematic thematic;
  private String summary;
  private String description;
  private String recommendedCompletionContexts;
  private LocalDate startDate;
  private LocalDate endDate;
  private File banner;
  @Getter private List<String> links;
  @Getter private List<File> files;
  @Getter private List<UUID> targetInstitutionIds;
  @Getter private List<UUID> targetGroupIds;
  @Getter private boolean national;
  @Getter private int traceAllowedAssociations;
  @Getter private int feedbackAllowedIterations;
  @Getter private boolean enableReflection;
  private ActivityAssessment assessment;

  @Setter(AccessLevel.NONE)
  private UUID mainActivityId;

  @Setter(AccessLevel.NONE)
  private UUID previousActivityId;

  private static final int DEFAULT_TRACE_ALLOWED_ASSOCIATION = -1;
  private static final int DEFAULT_FEEDBACK_ALLOWED_ITERATIONS = -1;

  private ActivityDraft(
      UUID id,
      Instant createdAt,
      Instant updatedAt,
      String title,
      Staff author,
      EActivityThematic thematic,
      String summary,
      String description,
      String recommendedCompletionContexts,
      LocalDate startDate,
      LocalDate endDate,
      int traceAllowedAssociations,
      int feedbackAllowedIterations,
      boolean enableReflection,
      File banner,
      List<String> links,
      List<File> files,
      List<UUID> targetInstitutionIds,
      List<UUID> targetGroupIds,
      boolean national,
      ActivityAssessment assessment) {
    super(id, createdAt, updatedAt);
    this.title = title;
    this.author = author;
    this.thematic = thematic;
    this.summary = summary;
    this.description = description;
    this.recommendedCompletionContexts = recommendedCompletionContexts;
    this.startDate = startDate;
    this.endDate = endDate;
    this.traceAllowedAssociations = traceAllowedAssociations;
    this.enableReflection = enableReflection;
    this.feedbackAllowedIterations = feedbackAllowedIterations;
    this.banner = banner;
    this.links = new ArrayList<>(links == null ? List.of() : links);
    this.files = new ArrayList<>(files == null ? List.of() : files);
    this.targetInstitutionIds =
        new ArrayList<>(targetInstitutionIds == null ? List.of() : targetInstitutionIds);
    this.targetGroupIds = new ArrayList<>(targetGroupIds == null ? List.of() : targetGroupIds);
    this.national = national;
    this.assessment = assessment;
  }

  public static ActivityDraft create(String title, Staff createdBy) {
    return new ActivityDraft(
        UUID.randomUUID(),
        Instant.now(),
        Instant.now(),
        title,
        createdBy,
        null,
        null,
        null,
        null,
        null,
        null,
        DEFAULT_TRACE_ALLOWED_ASSOCIATION,
        DEFAULT_FEEDBACK_ALLOWED_ITERATIONS,
        true,
        null,
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        false,
        null);
  }

  public static ActivityDraft createSubActivity(
      String title, Staff author, UUID mainActivityId, UUID previousActivityId) {
    Instant now = Instant.now();
    var subActivity =
        new ActivityDraft(
            UUID.randomUUID(),
            now,
            now,
            title,
            author,
            null,
            null,
            null,
            null,
            null,
            null,
            DEFAULT_TRACE_ALLOWED_ASSOCIATION,
            0,
            false,
            null,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            false,
            null);
    subActivity.attachAsSubActivity(mainActivityId, previousActivityId);
    return subActivity;
  }

  public static ActivityDraft toDomain(
      UUID id,
      Instant createdAt,
      Instant updatedAt,
      String title,
      Staff createdBy,
      EActivityThematic thematic,
      String summary,
      String description,
      String recommendedCompletionContexts,
      LocalDate startDate,
      LocalDate endDate,
      int traceAllowedAssociations,
      int feedbackAllowedIterations,
      boolean enableReflection,
      File banner,
      List<String> links,
      List<File> files,
      List<UUID> targetInstitutionIds,
      List<UUID> targetGroupIds,
      boolean national,
      ActivityAssessment assessment) {
    return new ActivityDraft(
        id,
        createdAt,
        updatedAt,
        title,
        createdBy,
        thematic,
        summary,
        description,
        recommendedCompletionContexts,
        startDate,
        endDate,
        traceAllowedAssociations,
        feedbackAllowedIterations,
        enableReflection,
        banner,
        links,
        files,
        targetInstitutionIds,
        targetGroupIds,
        national,
        assessment);
  }

  public Optional<EActivityThematic> getThematic() {
    return Optional.ofNullable(thematic);
  }

  public Optional<String> getSummary() {
    return Optional.ofNullable(summary);
  }

  public Optional<String> getDescription() {
    return Optional.ofNullable(description);
  }

  public Optional<String> getRecommendedCompletionContexts() {
    return Optional.ofNullable(recommendedCompletionContexts);
  }

  public Optional<LocalDate> getStartDate() {
    return Optional.ofNullable(startDate);
  }

  public Optional<LocalDate> getEndDate() {
    return Optional.ofNullable(endDate);
  }

  public Optional<File> getBanner() {
    return Optional.ofNullable(banner);
  }

  public Optional<ActivityAssessment> getAssessment() {
    return Optional.ofNullable(assessment);
  }

  @Override
  public Optional<UUID> getMainActivityId() {
    return Optional.ofNullable(mainActivityId);
  }

  @Override
  public Optional<UUID> getPreviousActivityId() {
    return Optional.ofNullable(previousActivityId);
  }

  public void attachAsSubActivity(UUID mainActivityId, UUID previousActivityId) {
    this.mainActivityId = Objects.requireNonNull(mainActivityId);
    this.previousActivityId = Objects.requireNonNull(previousActivityId);
  }

  public void addLinks(List<String> links) {
    this.links.addAll(links);
  }

  public void addFile(File file) {
    this.files.add(file);
  }

  public void addFiles(Collection<File> files) {
    this.files.addAll(files);
  }

  public void removeFile(UUID fileId) {
    this.files.removeIf(file -> file.getId().equals(fileId));
  }

  public void removeFiles(Collection<UUID> fileIds) {
    files.removeIf(file -> fileIds.contains(file.getId()));
  }
}
