package fr.avenirsesr.portfolio.student.activity.domain.data;

import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import java.util.List;

public record DeclaredActivityAssessmentDetailsData(
    DeclaredActivity declaredActivity,
    List<SubActivityOverviewData> subActivities,
    DeclaredActivityAssociationsData associations,
    EActivityAssessmentStatus status) {}
