package fr.avenirsesr.portfolio.shared.domain.model;

import fr.avenirsesr.portfolio.common.data.domain.FetchGraph;

/**
 * The relations to load with each entity, as {@link FetchGraph FetchGraphs}.
 *
 * <p>Each method returns a new graph, which the caller can extend. The "full" graphs hold every
 * relation that the mapper of the entity reads: the repositories load them by default, so that
 * mapping never triggers a lazy loading.
 */
public final class FetchGraphs {
  private FetchGraphs() {}

  /** A student or a staff, with its user and pictures. */
  public static FetchGraph profile() {
    return FetchGraph.of("user", "coverPicture", "profilePicture");
  }

  /** A skill, with its referential. */
  public static FetchGraph skill() {
    return FetchGraph.of("referential");
  }

  /** An activity (or a draft) without its files, which only its details show. */
  public static FetchGraph activitySummary() {
    return FetchGraph.of("banner", "links", "targetInstitutionIds", "targetGroupIds")
        .with("author", profile());
  }

  /** An activity (or a draft) with all its relations. */
  public static FetchGraph activity() {
    return activitySummary().with("files");
  }

  /** A declared activity, with its student and its activity, without the activity files. */
  public static FetchGraph declaredActivitySummary() {
    return FetchGraph.init().with("student", profile()).with("activity", activitySummary());
  }

  /** A declared activity with all its relations. */
  public static FetchGraph declaredActivity() {
    return FetchGraph.init().with("student", profile()).with("activity", activity());
  }

  /** A feedback with all its relations. */
  public static FetchGraph feedback() {
    return FetchGraph.of("attachments").with("declaredActivity", declaredActivity());
  }

  /** An element owned by a student (trace, experience, program…), with its student. */
  public static FetchGraph ownedByStudent() {
    return FetchGraph.init().with("student", profile());
  }

  /** A trace with all its relations. */
  public static FetchGraph trace() {
    return ownedByStudent().with("attachment");
  }

  /** A skill progress with all its relations. */
  public static FetchGraph skillProgress() {
    return ownedByStudent().with("skill", skill());
  }

  /** A self-knowledge element with all its relations. */
  public static FetchGraph selfKnowledgeElement() {
    return ownedByStudent().with("files", "links");
  }

  /** An authorization on an activity (or a draft) with all its relations. */
  public static FetchGraph activityAuthorization() {
    return FetchGraph.of("rights").with("staff", profile());
  }
}
