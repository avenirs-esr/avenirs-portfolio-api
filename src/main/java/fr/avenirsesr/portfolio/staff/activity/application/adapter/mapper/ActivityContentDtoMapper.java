package fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper;

import fr.avenirsesr.portfolio.common.group.application.adapter.mapper.GroupDTOMapper;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import fr.avenirsesr.portfolio.common.institution.application.adapter.mapper.InstitutionDTOMapper;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import fr.avenirsesr.portfolio.shared.application.adapter.dto.FileDTO;
import fr.avenirsesr.portfolio.shared.application.adapter.mapper.OptionalMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityAssessmentDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityContentDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.GroupsResolutionDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.InstitutionsResolutionDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.SubActivityOverviewDTO;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityTargetsData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.TargetResolutionData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityAssessment;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityDraft;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(
    componentModel = "spring",
    uses = OptionalMapper.class,
    imports = {GroupsResolutionDTO.class, InstitutionsResolutionDTO.class})
public interface ActivityContentDtoMapper {
  @Mapping(target = "activityStatus", source = "activity.status")
  @Mapping(target = "haveDraft", expression = "java(false)")
  @Mapping(target = "hasEnrolledStudent", expression = "java(null)")
  @Mapping(target = "rights", expression = "java(java.util.List.of())")
  @Mapping(target = "files", source = "files")
  @Mapping(target = "subActivities", expression = "java(java.util.List.of())")
  @Mapping(target = "targetInstitutions", expression = "java(InstitutionsResolutionDTO.empty())")
  @Mapping(target = "targetGroups", expression = "java(GroupsResolutionDTO.empty())")
  ActivityContentDTO toDTO(Activity activity, List<FileDTO> files);

  @Mapping(target = "activityStatus", source = "activity.status")
  @Mapping(target = "haveDraft", expression = "java(false)")
  @Mapping(target = "hasEnrolledStudent", expression = "java(null)")
  @Mapping(target = "rights", expression = "java(java.util.List.of())")
  @Mapping(target = "subActivities", expression = "java(java.util.List.of())")
  @Mapping(target = "targetInstitutions", expression = "java(InstitutionsResolutionDTO.empty())")
  @Mapping(target = "targetGroups", expression = "java(GroupsResolutionDTO.empty())")
  ActivityContentDTO toDTO(Activity activity);

  @Mapping(target = "activityStatus", source = "activity.status")
  @Mapping(target = "haveDraft", expression = "java(false)")
  @Mapping(target = "hasEnrolledStudent", expression = "java(null)")
  @Mapping(target = "rights", expression = "java(java.util.List.of())")
  @Mapping(target = "subActivities", source = "subActivities")
  @Mapping(target = "targetInstitutions", expression = "java(InstitutionsResolutionDTO.empty())")
  @Mapping(target = "targetGroups", expression = "java(GroupsResolutionDTO.empty())")
  ActivityContentDTO toDTOWithSubActivities(
      Activity activity, List<SubActivityOverviewData> subActivities);

  @Mapping(target = "activityStatus", source = "activity.status")
  @Mapping(target = "haveDraft", expression = "java(false)")
  @Mapping(target = "hasEnrolledStudent", expression = "java(null)")
  @Mapping(target = "rights", expression = "java(java.util.List.of())")
  @Mapping(target = "files", source = "files")
  @Mapping(target = "subActivities", source = "subActivities")
  @Mapping(target = "targetInstitutions", expression = "java(InstitutionsResolutionDTO.empty())")
  @Mapping(target = "targetGroups", expression = "java(GroupsResolutionDTO.empty())")
  ActivityContentDTO toDTOWithSubActivities(
      Activity activity, List<FileDTO> files, List<SubActivityOverviewData> subActivities);

  @Mapping(target = "activityStatus", expression = "java(EActivityStatus.DRAFT)")
  @Mapping(target = "haveDraft", expression = "java(false)")
  @Mapping(target = "hasEnrolledStudent", source = "hasEnrolledStudent")
  @Mapping(target = "rights", source = "rights")
  @Mapping(target = "files", source = "files")
  @Mapping(target = "subActivities", source = "subActivities")
  @Mapping(target = "targetInstitutions", source = "targets.institutions")
  @Mapping(target = "targetGroups", source = "targets.groups")
  ActivityContentDTO toDTO(
      ActivityDraft activity,
      Boolean hasEnrolledStudent,
      Set<EActivityRight> rights,
      List<FileDTO> files,
      List<SubActivityOverviewData> subActivities,
      ActivityTargetsData targets);

  @Mapping(target = "activityStatus", source = "activityStatus")
  @Mapping(target = "haveDraft", source = "haveDraft")
  @Mapping(target = "hasEnrolledStudent", source = "hasEnrolledStudent")
  @Mapping(target = "rights", source = "rights")
  @Mapping(target = "files", source = "files")
  @Mapping(target = "subActivities", source = "subActivities")
  @Mapping(target = "targetInstitutions", source = "targets.institutions")
  @Mapping(target = "targetGroups", source = "targets.groups")
  ActivityContentDTO toDTO(
      Activity activity,
      EActivityStatus activityStatus,
      Boolean haveDraft,
      Boolean hasEnrolledStudent,
      Set<EActivityRight> rights,
      List<FileDTO> files,
      List<SubActivityOverviewData> subActivities,
      ActivityTargetsData targets);

  SubActivityOverviewDTO toSubActivityOverviewDTO(SubActivityOverviewData subActivity);

  default InstitutionsResolutionDTO toInstitutionsResolutionDTO(
      TargetResolutionData<InstitutionReadModel> resolution) {
    if (resolution == null) {
      return null;
    }

    return new InstitutionsResolutionDTO(
        resolution.resolved().stream().map(InstitutionDTOMapper::toDto).toList(),
        resolution.unresolved());
  }

  default GroupsResolutionDTO toGroupsResolutionDTO(
      TargetResolutionData<GroupReadModel> resolution) {
    if (resolution == null) {
      return null;
    }

    return new GroupsResolutionDTO(
        resolution.resolved().stream().map(GroupDTOMapper::toDto).toList(),
        resolution.unresolved());
  }

  default ActivityAssessmentDTO toAssessmentDTO(Optional<ActivityAssessment> assessment) {
    return assessment == null
        ? null
        : assessment
            .map(
                value ->
                    new ActivityAssessmentDTO(value.comment(), value.grade(), value.validation()))
            .orElse(null);
  }
}
