package fr.avenirsesr.portfolio.student.activity.domain.data;

import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.skill.domain.data.SkillProgressDetails;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import java.util.List;
import java.util.UUID;

public record SubActivityAssociationsData(
    UUID subActivityId,
    List<Trace> traces,
    List<SkillProgressDetails> skillProgresses,
    List<DeclaredExperience> declaredExperiences) {}
