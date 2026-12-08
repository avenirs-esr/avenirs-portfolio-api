package fr.avenirsesr.portfolio.staff.activity.domain.data;

import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;

public record ActivityTargetsData(
    TargetResolutionData<InstitutionReadModel> institutions,
    TargetResolutionData<GroupReadModel> groups) {
  public static ActivityTargetsData empty() {
    return new ActivityTargetsData(TargetResolutionData.empty(), TargetResolutionData.empty());
  }
}
