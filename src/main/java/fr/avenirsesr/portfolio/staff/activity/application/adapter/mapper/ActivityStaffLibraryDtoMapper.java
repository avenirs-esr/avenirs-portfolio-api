package fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper;

import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityStaffLibraryDTO;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffLibraryData;
import org.mapstruct.Mapper;

@Mapper(
    componentModel = "spring",
    uses = {StaffInfoDtoMapper.class})
public interface ActivityStaffLibraryDtoMapper {
  ActivityStaffLibraryDTO toDTO(ActivityStaffLibraryData data);
}
