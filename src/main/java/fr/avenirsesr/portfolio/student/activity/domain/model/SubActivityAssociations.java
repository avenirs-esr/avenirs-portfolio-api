package fr.avenirsesr.portfolio.student.activity.domain.model;

import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.skill.domain.model.SkillProgress;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import java.util.List;
import java.util.UUID;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@EqualsAndHashCode
@ToString
public class SubActivityAssociations {
  private final UUID subActivityId;
  private final List<Trace> traces;
  private final List<SkillProgress> skillProgresses;
  private final List<DeclaredExperience> declaredExperiences;

  private SubActivityAssociations(
      UUID subActivityId,
      List<Trace> traces,
      List<SkillProgress> skillProgresses,
      List<DeclaredExperience> declaredExperiences) {
    this.subActivityId = subActivityId;
    this.traces = traces == null ? List.of() : List.copyOf(traces);
    this.skillProgresses = skillProgresses == null ? List.of() : List.copyOf(skillProgresses);
    this.declaredExperiences =
        declaredExperiences == null ? List.of() : List.copyOf(declaredExperiences);
  }

  public static SubActivityAssociations create(
      UUID subActivityId,
      List<Trace> traces,
      List<SkillProgress> skillProgresses,
      List<DeclaredExperience> declaredExperiences) {
    return new SubActivityAssociations(subActivityId, traces, skillProgresses, declaredExperiences);
  }

  public static SubActivityAssociations toDomain(
      UUID subActivityId,
      List<Trace> traces,
      List<SkillProgress> skillProgresses,
      List<DeclaredExperience> declaredExperiences) {
    return new SubActivityAssociations(subActivityId, traces, skillProgresses, declaredExperiences);
  }

  public static SubActivityAssociations empty(UUID subActivityId) {
    return new SubActivityAssociations(subActivityId, List.of(), List.of(), List.of());
  }
}
