package fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper;

import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityStaffOverviewDTO;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffOverviewData;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(
    componentModel = "spring",
    uses = {StaffInfoDtoMapper.class})
public interface ActivityStaffOverviewDtoMapper {
  @Mapping(target = "activityId", source = "activityId")
  @Mapping(target = "states", source = "states")
  @Mapping(target = "leaders", source = "leaders")
  ActivityStaffOverviewDTO toDTO(ActivityStaffOverviewData data);
}
