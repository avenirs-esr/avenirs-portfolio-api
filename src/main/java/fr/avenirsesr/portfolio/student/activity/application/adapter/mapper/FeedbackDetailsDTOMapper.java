package fr.avenirsesr.portfolio.student.activity.application.adapter.mapper;

import fr.avenirsesr.portfolio.common.data.domain.model.User;
import fr.avenirsesr.portfolio.file.application.adapter.mapper.FileDtoMapper;
import fr.avenirsesr.portfolio.shared.application.adapter.mapper.OptionalMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityContentDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.FeedbackDetailsDTO;
import fr.avenirsesr.portfolio.student.activity.domain.data.FeedbackData;
import fr.avenirsesr.portfolio.student.experience.application.adapter.dto.DeclaredExperienceViewDTO;
import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.skill.application.adapter.mapper.SkillProgressMapper;
import fr.avenirsesr.portfolio.student.trace.application.adapter.mapper.TraceDetailMapper;
import fr.avenirsesr.portfolio.user.application.adapter.dto.UserInfoDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(
    componentModel = "spring",
    uses = {
      OptionalMapper.class,
      TraceDetailMapper.class,
      SkillProgressMapper.class,
      FileDtoMapper.class
    })
public interface FeedbackDetailsDTOMapper {

  @Mapping(source = "feedbackData.id", target = "id")
  @Mapping(source = "feedbackData.declaredActivity.id", target = "declaredActivityId")
  @Mapping(source = "activity", target = "activity")
  @Mapping(source = "feedbackData.declaredActivity.student.user", target = "student")
  @Mapping(source = "feedbackData.reflexion", target = "reflexion")
  @Mapping(source = "feedbackData.feedback", target = "feedback")
  @Mapping(source = "feedbackData.status", target = "status")
  @Mapping(source = "feedbackData.associations", target = "associations")
  @Mapping(source = "feedbackData.attachments", target = "attachments")
  @Mapping(source = "feedbackData.createdAt", target = "createdAt")
  @Mapping(source = "feedbackData.updatedAt", target = "updatedAt")
  FeedbackDetailsDTO toDTO(FeedbackData feedbackData, ActivityContentDTO activity);

  UserInfoDTO toUserInfoDTO(User user);

  @Mapping(target = "declaredExperienceAssociationCountDTO", ignore = true)
  DeclaredExperienceViewDTO toDeclaredExperienceViewDTO(DeclaredExperience declaredExperience);
}
