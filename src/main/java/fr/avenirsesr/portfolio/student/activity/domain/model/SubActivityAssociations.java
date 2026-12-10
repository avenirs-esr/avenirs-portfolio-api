package fr.avenirsesr.portfolio.student.activity.domain.model;

import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.skill.domain.model.SkillProgress;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import java.util.List;
import java.util.UUID;

public record SubActivityAssociations(
    UUID subActivityId,
    List<Trace> traces,
    List<SkillProgress> skillProgresses,
    List<DeclaredExperience> declaredExperiences) {

  public SubActivityAssociations {
    traces = traces == null ? List.of() : List.copyOf(traces);
    skillProgresses = skillProgresses == null ? List.of() : List.copyOf(skillProgresses);
    declaredExperiences =
        declaredExperiences == null ? List.of() : List.copyOf(declaredExperiences);
  }
}
