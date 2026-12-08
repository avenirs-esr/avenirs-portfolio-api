package fr.avenirsesr.portfolio.staff.activity.domain.data;

import fr.avenirsesr.portfolio.common.group.domain.data.GroupData;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionData;

public record ActivityTargetsData(
    TargetResolutionData<InstitutionData> institutions, TargetResolutionData<GroupData> groups) {
  public static ActivityTargetsData empty() {
    return new ActivityTargetsData(TargetResolutionData.empty(), TargetResolutionData.empty());
  }
}
