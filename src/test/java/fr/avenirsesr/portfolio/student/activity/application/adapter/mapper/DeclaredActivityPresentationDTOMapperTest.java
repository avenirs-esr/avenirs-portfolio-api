package fr.avenirsesr.portfolio.student.activity.application.adapter.mapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.shared.application.adapter.mapper.OptionalMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityContentDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.GroupsResolutionDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.InstitutionsResolutionDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.SubActivityOverviewDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityContentDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.domain.data.SubActivityOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityDetailsDTO;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssociationsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityDetailsData;
import fr.avenirsesr.portfolio.student.activity.domain.data.FeedbackData;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StudentFixture;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeclaredActivityPresentationDTOMapperTest {

  @Spy private OptionalMapper optionalMapper = Mappers.getMapper(OptionalMapper.class);

  @Mock private ActivityContentDtoMapper activityContentDtoMapper;

  @Spy
  private FeedbackOverviewDTOMapper feedbackOverviewDTOMapper =
      Mappers.getMapper(FeedbackOverviewDTOMapper.class);

  @InjectMocks private DeclaredActivityDetailsDTOMapperImpl mapper;

  @Test
  void shouldMapDeclaredActivityToDetailsDTO() {
    BddLogger.given("a declared activity");

    Student student = StudentFixture.create().toModel();
    Activity activity = ActivityFixture.create().toModel();
    DeclaredActivity declaredActivity =
        DeclaredActivity.create(
            UUID.randomUUID(),
            student,
            activity,
            null,
            "My reflection",
            LocalDate.now(),
            LocalDate.now().plusMonths(3),
            null);

    when(activityContentDtoMapper.toDTO(activity)).thenReturn(toActivityContentDTO(activity));

    BddLogger.when("mapping to DeclaredActivityDetailsDTO");

    DeclaredActivityDetailsDTO dto =
        mapper.toDTO(
            new DeclaredActivityDetailsData(declaredActivity, List.of(), List.of()),
            EDeclaredActivityStatus.SUBSCRIBED);

    BddLogger.then("it should map activity via ActivityDtoMapper and include status");

    assertNotNull(dto);
    assertEquals(declaredActivity.getId(), dto.id());
    assertNotNull(dto.activity());
    assertEquals(activity.getId(), dto.activity().id());
    assertEquals(activity.getTitle(), dto.activity().title());
    assertEquals(EDeclaredActivityStatus.SUBSCRIBED, dto.status());
    assertFalse(dto.valorized());
    assertNotNull(dto.subActivities());
    assertTrue(dto.subActivities().isEmpty());
  }

  @Test
  void shouldMapSubActivitiesFromDetailsDataInOrder() {
    BddLogger.given("a declared activity whose activity holds 2 sub-activities");

    Student student = StudentFixture.create().toModel();
    Activity activity = ActivityFixture.create().toModel();
    DeclaredActivity declaredActivity =
        DeclaredActivity.create(UUID.randomUUID(), student, activity, null, null, null, null, null);

    SubActivityOverviewData firstSubActivity =
        new SubActivityOverviewData(UUID.randomUUID(), "Première étape", null, null, true);
    SubActivityOverviewData secondSubActivity =
        new SubActivityOverviewData(UUID.randomUUID(), "Deuxième étape", null, null, true);

    when(activityContentDtoMapper.toDTO(activity)).thenReturn(toActivityContentDTO(activity));
    when(activityContentDtoMapper.toSubActivityOverviewDTO(any(SubActivityOverviewData.class)))
        .thenAnswer(
            invocation -> {
              SubActivityOverviewData subActivity = invocation.getArgument(0);
              return new SubActivityOverviewDTO(
                  subActivity.id(),
                  subActivity.title(),
                  subActivity.startDate(),
                  subActivity.endDate(),
                  subActivity.publishable());
            });

    BddLogger.when("mapping DeclaredActivityDetailsData with sub-activities");

    DeclaredActivityDetailsDTO dto =
        mapper.toDTO(
            new DeclaredActivityDetailsData(
                declaredActivity, List.of(firstSubActivity, secondSubActivity), List.of()),
            EDeclaredActivityStatus.SUBSCRIBED);

    BddLogger.then("the sub-activities are listed with their id and title, in the same order");

    assertEquals(
        List.of(
            new SubActivityOverviewDTO(firstSubActivity.id(), "Première étape", null, null, true),
            new SubActivityOverviewDTO(secondSubActivity.id(), "Deuxième étape", null, null, true)),
        dto.subActivities());
  }

  @Test
  void shouldMapFeedbacksFromDetailsDataToFeedbackOverviewDTOs() {
    BddLogger.given("a declared activity with 2 FeedbackData");

    Student student = StudentFixture.create().toModel();
    Activity activity = ActivityFixture.create().toModel();
    DeclaredActivity declaredActivity =
        DeclaredActivity.create(UUID.randomUUID(), student, activity, null, null, null, null, null);

    when(activityContentDtoMapper.toDTO(activity)).thenReturn(toActivityContentDTO(activity));

    UUID feedbackId1 = UUID.randomUUID();
    UUID feedbackId2 = UUID.randomUUID();

    FeedbackData feedbackData1 =
        new FeedbackData(
            feedbackId1,
            Instant.now(),
            Instant.now(),
            declaredActivity,
            null,
            null,
            EFeedbackStatus.NEW,
            1,
            DeclaredActivityAssociationsData.empty(),
            List.of(),
            List.of());

    FeedbackData feedbackData2 =
        new FeedbackData(
            feedbackId2,
            Instant.now(),
            Instant.now(),
            declaredActivity,
            null,
            "Mon retour",
            EFeedbackStatus.SUBMITTED,
            2,
            DeclaredActivityAssociationsData.empty(),
            List.of(),
            List.of());

    BddLogger.when("mapping DeclaredActivityDetailsData with feedbacks");

    DeclaredActivityDetailsDTO dto =
        mapper.toDTO(
            new DeclaredActivityDetailsData(
                declaredActivity, List.of(), List.of(feedbackData1, feedbackData2)),
            EDeclaredActivityStatus.SUBMITTED_FOR_ASSESSMENT);

    BddLogger.then("the feedbacks list is mapped and contains 2 FeedbackOverviewDTOs");

    assertNotNull(dto.feedbacks());
    assertEquals(2, dto.feedbacks().size());
    assertEquals(EDeclaredActivityStatus.SUBMITTED_FOR_ASSESSMENT, dto.status());
    assertEquals(feedbackId1, dto.feedbacks().get(0).id());
    assertEquals(EFeedbackStatus.NEW, dto.feedbacks().get(0).status());
    assertEquals(feedbackId2, dto.feedbacks().get(1).id());
    assertEquals(EFeedbackStatus.SUBMITTED, dto.feedbacks().get(1).status());
  }

  @Test
  void shouldMapEmptyFeedbacksListWhenNoFeedbacks() {
    BddLogger.given("a declared activity with no feedbacks");

    Student student = StudentFixture.create().toModel();
    Activity activity = ActivityFixture.create().toModel();
    DeclaredActivity declaredActivity =
        DeclaredActivity.create(UUID.randomUUID(), student, activity, null, null, null, null, null);

    when(activityContentDtoMapper.toDTO(activity)).thenReturn(toActivityContentDTO(activity));

    BddLogger.when("mapping DeclaredActivityDetailsData with empty feedbacks");

    DeclaredActivityDetailsDTO dto =
        mapper.toDTO(
            new DeclaredActivityDetailsData(declaredActivity, List.of(), List.of()),
            EDeclaredActivityStatus.SUBSCRIBED);

    BddLogger.then("the feedbacks list is empty");

    assertNotNull(dto.feedbacks());
    assertTrue(dto.feedbacks().isEmpty());
    assertEquals(EDeclaredActivityStatus.SUBSCRIBED, dto.status());
  }

  private ActivityContentDTO toActivityContentDTO(Activity activity) {
    return new ActivityContentDTO(
        activity.getId(),
        activity.getTitle(),
        activity.getThematic(),
        activity.getStatus(),
        activity.getSummary(),
        activity.getDescription(),
        activity.getRecommendedCompletionContexts().orElse(null),
        activity.getStartDate().orElse(null),
        activity.getEndDate().orElse(null),
        activity.isEnableReflection(),
        activity.getTraceAllowedAssociations(),
        activity.getFeedbackAllowedIterations(),
        true,
        false,
        List.of(),
        List.of(),
        List.of(),
        InstitutionsResolutionDTO.empty(),
        GroupsResolutionDTO.empty(),
        false,
        null,
        null,
        List.of(),
        activity.getCreatedAt(),
        activity.getUpdatedAt());
  }
}
