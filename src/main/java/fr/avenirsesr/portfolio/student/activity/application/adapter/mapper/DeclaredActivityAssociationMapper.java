package fr.avenirsesr.portfolio.student.activity.application.adapter.mapper;

import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityAssociationDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityViewDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.SubDeclaredActivityAssociationDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.SubDeclaredActivityViewDTO;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssociationData;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DeclaredActivityAssociationMapper {

  @Mapping(
      target = "declaredActivity",
      expression = "java(toDeclaredActivityViewDTO(data.declaredActivity(), data.status()))")
  @Mapping(target = "subAssociations", expression = "java(toSubAssociationDTOs(data))")
  DeclaredActivityAssociationDTO toDTO(DeclaredActivityAssociationData data);

  default DeclaredActivityViewDTO toDeclaredActivityViewDTO(
      DeclaredActivity declaredActivity, EDeclaredActivityStatus status) {
    return new DeclaredActivityViewDTO(
        declaredActivity.getId(),
        declaredActivity.getActivity().getId(),
        declaredActivity.getActivity().getTitle(),
        declaredActivity.getActivity().getThematic(),
        declaredActivity.getActivity().getSummary(),
        declaredActivity.getActivity().getDescription(),
        declaredActivity.getActivity().getStartDate().orElse(null),
        declaredActivity.getActivity().getEndDate().orElse(null),
        status,
        declaredActivity.getStartDate(),
        declaredActivity.getEndDate(),
        declaredActivity.isValorized(),
        declaredActivity.getUpdatedAt());
  }

  default List<SubDeclaredActivityAssociationDTO> toSubAssociationDTOs(
      DeclaredActivityAssociationData data) {
    return data.subAssociations().stream()
        .map(
            subAssociation ->
                new SubDeclaredActivityAssociationDTO(
                    subAssociation.associationId(),
                    toSubDeclaredActivityViewDTO(
                        subAssociation.subDeclaredActivity(), data.status())))
        .toList();
  }

  default SubDeclaredActivityViewDTO toSubDeclaredActivityViewDTO(
      DeclaredActivity subDeclaredActivity, EDeclaredActivityStatus status) {
    var subActivity = subDeclaredActivity.getActivity();

    return new SubDeclaredActivityViewDTO(
        subDeclaredActivity.getId(),
        subActivity.getId(),
        subActivity.getTitle(),
        subActivity.getDescription(),
        subActivity.getStartDate().orElse(null),
        subActivity.getEndDate().orElse(null),
        status);
  }
}
