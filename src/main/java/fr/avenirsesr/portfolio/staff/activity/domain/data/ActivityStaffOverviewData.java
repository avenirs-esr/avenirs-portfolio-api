package fr.avenirsesr.portfolio.staff.activity.domain.data;

import fr.avenirsesr.portfolio.user.domain.model.Staff;
import java.util.List;
import java.util.UUID;

public record ActivityStaffOverviewData(
    UUID activityId, List<Staff> leaders, List<ActivityStaffLibraryData> states) {
  public ActivityStaffOverviewData withLeaders(List<Staff> leaders) {
    return new ActivityStaffOverviewData(activityId, leaders, states);
  }
}
