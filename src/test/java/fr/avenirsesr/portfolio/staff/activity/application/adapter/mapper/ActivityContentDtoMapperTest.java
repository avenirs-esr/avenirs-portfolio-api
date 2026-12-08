package fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.group.application.adapter.dto.GroupDTO;
import fr.avenirsesr.portfolio.common.group.application.adapter.dto.GroupReferenceDTO;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReferenceData;
import fr.avenirsesr.portfolio.common.group.domain.model.enums.EGroupType;
import fr.avenirsesr.portfolio.common.institution.application.adapter.dto.InstitutionDTO;
import fr.avenirsesr.portfolio.common.institution.application.adapter.dto.InstitutionReferenceDTO;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReferenceData;
import fr.avenirsesr.portfolio.common.institution.domain.model.enums.EInstitutionType;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.shared.application.adapter.dto.FileDTO;
import fr.avenirsesr.portfolio.shared.application.adapter.mapper.OptionalMapper;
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
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StaffFixture;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActivityContentDtoMapperTest {

  @Spy private OptionalMapper optionalMapper = Mappers.getMapper(OptionalMapper.class);

  @InjectMocks private ActivityContentDtoMapperImpl mapper;

  @Test
  void shouldMapActivityToDTO() {
    BddLogger.given("an activity");
    Activity activity = ActivityFixture.create().toModel();

    BddLogger.when("mapping to ActivityContentDTO");
    ActivityContentDTO dto = mapper.toDTO(activity);

    BddLogger.then("it should return a correct ActivityContentDTO");
    assertNotNull(dto);
    assertEquals(activity.getId(), dto.id());
    assertEquals(activity.getTitle(), dto.title());
    assertEquals(activity.getThematic(), dto.thematic());
    assertEquals(activity.getStatus(), dto.activityStatus());
    assertEquals(activity.getSummary(), dto.summary());
    assertEquals(activity.getDescription(), dto.description());
    assertEquals(
        activity.getRecommendedCompletionContexts().orElse(null),
        dto.recommendedCompletionContexts());
    assertNull(dto.hasEnrolledStudent());
  }

  @Test
  void shouldMapNationalFromActivity() {
    BddLogger.given("a national activity");
    Activity activity = ActivityFixture.create().withNational(true).toModel();

    BddLogger.when("mapping to ActivityContentDTO");
    ActivityContentDTO dto = mapper.toDTO(activity);

    BddLogger.then("national should be true");
    assertTrue(dto.national());
  }

  @Test
  void shouldMapNationalFromDraft() {
    BddLogger.given("a national activity draft");
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());
    draft.setNational(true);

    BddLogger.when("mapping to ActivityContentDTO");
    ActivityContentDTO dto =
        mapper.toDTO(draft, null, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("national should be true");
    assertTrue(dto.national());
  }

  @Test
  void shouldMapEmptyOptionalFieldsToNull() {
    BddLogger.given("an activity with empty optional fields");
    Activity activity =
        ActivityFixture.create()
            .withDescription(null)
            .withRecommendedCompletionContexts(null)
            .toModel();

    BddLogger.when("mapping to ActivityContentDTO");
    ActivityContentDTO dto = mapper.toDTO(activity);

    BddLogger.then("optional fields should be mapped to null");
    assertNotNull(dto);
    assertNull(dto.description());
    assertNull(dto.recommendedCompletionContexts());
  }

  @Test
  void shouldMapDraftHasEnrolledStudentWhenProvided() {
    BddLogger.given("an activity draft and a computed hasEnrolledStudent value");
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());

    BddLogger.when("mapping to ActivityContentDTO with hasEnrolledStudent = true");
    ActivityContentDTO dto =
        mapper.toDTO(draft, true, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("hasEnrolledStudent should be true");
    assertEquals(Boolean.TRUE, dto.hasEnrolledStudent());
  }

  @Test
  void shouldMapDraftHasEnrolledStudentToNullWhenNotProvided() {
    BddLogger.given("an activity draft with no known enrolled student value");
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());

    BddLogger.when("mapping to ActivityContentDTO with hasEnrolledStudent = null");
    ActivityContentDTO dto =
        mapper.toDTO(draft, null, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("hasEnrolledStudent should be null");
    assertNull(dto.hasEnrolledStudent());
  }

  @Test
  void shouldMapHasEnrolledStudentOfAPublishedActivityWhenProvided() {
    BddLogger.given("a published activity and a computed hasEnrolledStudent value");
    Activity activity = ActivityFixture.create().toModel();

    BddLogger.when("mapping to ActivityContentDTO with hasEnrolledStudent = true");
    ActivityContentDTO dto =
        mapper.toDTO(
            activity,
            activity.getStatus(),
            false,
            true,
            Set.of(),
            List.of(),
            List.of(),
            ActivityTargetsData.empty());

    BddLogger.then("hasEnrolledStudent should be true");
    assertEquals(Boolean.TRUE, dto.hasEnrolledStudent());
  }

  @Test
  void shouldMapDraftActivityStatusToDraft() {
    BddLogger.given("an activity draft");
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());

    BddLogger.when("mapping to ActivityContentDTO");
    ActivityContentDTO dto =
        mapper.toDTO(draft, null, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("activityStatus should be DRAFT");
    assertEquals(EActivityStatus.DRAFT, dto.activityStatus());
  }

  @Test
  void shouldMapDraftFilesWhenProvided() {
    BddLogger.given("an activity draft and a list of files");
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());
    List<FileDTO> files =
        List.of(
            new FileDTO(UUID.randomUUID(), "file1.txt", "/files/file1.txt"),
            new FileDTO(UUID.randomUUID(), "file2.txt", "/files/file2.txt"));

    BddLogger.when("mapping to ActivityContentDTO with files");
    ActivityContentDTO dto =
        mapper.toDTO(draft, null, Set.of(), files, List.of(), ActivityTargetsData.empty());

    BddLogger.then("files should be correctly mapped");
    assertEquals(files, dto.files());
  }

  @Test
  void shouldMapDraftFilesToEmptyListWhenNotProvided() {
    BddLogger.given("an activity draft with no files");
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());

    BddLogger.when("mapping to ActivityContentDTO with no files");
    ActivityContentDTO dto =
        mapper.toDTO(draft, null, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("files should be an empty list");
    assertNotNull(dto);
    assertTrue(dto.files().isEmpty());
  }

  @Test
  void shouldMapTheSubActivitiesAndTheMainActivityOfTheContent() {
    BddLogger.given("a main activity with a sub-activity, and a sub-activity draft");
    Activity activity = ActivityFixture.create().toModel();
    UUID subActivityId = UUID.randomUUID();
    UUID datedSubActivityId = UUID.randomUUID();
    var subActivities =
        List.of(
            new SubActivityOverviewData(subActivityId, "First step", null, null, true),
            new SubActivityOverviewData(
                datedSubActivityId,
                "Dated step",
                LocalDate.parse("2026-10-01"),
                LocalDate.parse("2026-10-31"),
                false));
    ActivityDraft subActivityDraft =
        ActivityDraft.create("First step", StaffFixture.create().toModel());
    subActivityDraft.attachAsSubActivity(activity.getId(), activity.getId());

    BddLogger.when("mapping both to ActivityContentDTO");
    ActivityContentDTO activityDto =
        mapper.toDTO(
            activity,
            EActivityStatus.UNPUBLISHED,
            false,
            false,
            Set.of(),
            List.of(),
            subActivities,
            ActivityTargetsData.empty());
    ActivityContentDTO subActivityDto =
        mapper.toDTO(
            subActivityDraft, false, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("the main activity should list its sub-activities, their period and status");
    assertEquals(
        List.of(
            new SubActivityOverviewDTO(subActivityId, "First step", null, null, true),
            new SubActivityOverviewDTO(
                datedSubActivityId,
                "Dated step",
                LocalDate.parse("2026-10-01"),
                LocalDate.parse("2026-10-31"),
                false)),
        activityDto.subActivities());
    assertEquals(EActivityStatus.UNPUBLISHED, activityDto.activityStatus());
    assertNull(activityDto.mainActivityId());

    BddLogger.and("the sub-activity should point to its main activity");
    assertEquals(activity.getId(), subActivityDto.mainActivityId());
    assertTrue(subActivityDto.subActivities().isEmpty());
  }

  @Test
  void shouldMapTheGivenFilesAndSubActivitiesOfAnActivity() {
    BddLogger.given("an activity, its files and its sub-activities");
    Activity activity = ActivityFixture.create().toModel();
    List<FileDTO> files =
        List.of(new FileDTO(UUID.randomUUID(), "consigne.pdf", "/files/consigne.pdf"));
    UUID subActivityId = UUID.randomUUID();
    var subActivities =
        List.of(new SubActivityOverviewData(subActivityId, "First step", null, null, true));

    BddLogger.when("mapping to ActivityContentDTO with them");
    ActivityContentDTO dto = mapper.toDTOWithSubActivities(activity, files, subActivities);

    BddLogger.then("it should carry the given files and sub-activities");
    assertEquals(files, dto.files());
    assertEquals(
        List.of(new SubActivityOverviewDTO(subActivityId, "First step", null, null, true)),
        dto.subActivities());
  }

  @Test
  void shouldMapTheRightsOfTheLoggedInStaff() {
    BddLogger.given("an activity, a draft and the rights of the logged-in staff");
    Activity activity = ActivityFixture.create().toModel();
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());
    Set<EActivityRight> rights = EnumSet.of(EActivityRight.EDIT, EActivityRight.PUBLISH);

    BddLogger.when("mapping to ActivityContentDTO with the rights");
    ActivityContentDTO activityDto =
        mapper.toDTO(
            activity,
            activity.getStatus(),
            true,
            false,
            rights,
            List.of(),
            List.of(),
            ActivityTargetsData.empty());
    ActivityContentDTO draftDto =
        mapper.toDTO(draft, null, rights, List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("the rights should be carried by both DTOs");
    assertEquals(List.of(EActivityRight.EDIT, EActivityRight.PUBLISH), activityDto.rights());
    assertEquals(Boolean.TRUE, activityDto.haveDraft());
    assertEquals(List.of(EActivityRight.EDIT, EActivityRight.PUBLISH), draftDto.rights());
  }

  @Test
  void shouldMapNoRightWhenMappingAnActivityWithoutContext() {
    BddLogger.given("an activity");
    Activity activity = ActivityFixture.create().toModel();

    BddLogger.when("mapping to ActivityContentDTO without rights");
    BddLogger.then("the rights should be empty");
    assertTrue(mapper.toDTO(activity).rights().isEmpty());
    assertTrue(mapper.toDTO(activity, List.of()).rights().isEmpty());
  }

  @Test
  void shouldMapTheResolvedAndUnresolvedTargetsOfAnActivityAndOfADraft() {
    BddLogger.given("an activity, a draft and their partially resolved targets");
    Activity activity = ActivityFixture.create().toModel();
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());
    UUID institutionId = UUID.randomUUID();
    UUID parentInstitutionId = UUID.randomUUID();
    UUID groupId = UUID.randomUUID();
    UUID parentGroupId = UUID.randomUUID();
    UUID unknownInstitutionId = UUID.randomUUID();
    UUID unknownGroupId = UUID.randomUUID();
    var institution =
        new InstitutionReadModel(
            institutionId, "IUT de Rennes", EInstitutionType.SECONDARY, parentInstitutionId);
    var group =
        new GroupReadModel(
            groupId,
            "BUT Informatique - Parcours IA",
            EGroupType.PROGRAM_OPTION,
            new InstitutionReferenceData(institutionId, "IUT de Rennes"),
            new GroupReferenceData(parentGroupId, "BUT Informatique", EGroupType.PROGRAM),
            42);
    var targets =
        new ActivityTargetsData(
            new TargetResolutionData<>(List.of(institution), List.of(unknownInstitutionId)),
            new TargetResolutionData<>(List.of(group), List.of(unknownGroupId)));

    BddLogger.when("mapping to ActivityContentDTO with the targets");
    ActivityContentDTO activityDto =
        mapper.toDTO(
            activity, activity.getStatus(), false, false, Set.of(), List.of(), List.of(), targets);
    ActivityContentDTO draftDto =
        mapper.toDTO(draft, null, Set.of(), List.of(), List.of(), targets);

    BddLogger.then("both DTOs should carry the resolved targets and the unresolved ids");
    var expectedInstitution =
        new InstitutionDTO(
            institutionId, "IUT de Rennes", EInstitutionType.SECONDARY, parentInstitutionId);
    var expectedGroup =
        new GroupDTO(
            groupId,
            "BUT Informatique - Parcours IA",
            EGroupType.PROGRAM_OPTION,
            new InstitutionReferenceDTO(institutionId, "IUT de Rennes"),
            new GroupReferenceDTO(parentGroupId, "BUT Informatique", EGroupType.PROGRAM),
            42);
    var expectedInstitutions =
        new InstitutionsResolutionDTO(List.of(expectedInstitution), List.of(unknownInstitutionId));
    var expectedGroups = new GroupsResolutionDTO(List.of(expectedGroup), List.of(unknownGroupId));
    assertEquals(expectedInstitutions, activityDto.targetInstitutions());
    assertEquals(expectedGroups, activityDto.targetGroups());
    assertEquals(expectedInstitutions, draftDto.targetInstitutions());
    assertEquals(expectedGroups, draftDto.targetGroups());
  }

  @Test
  void shouldMapNoTargetWhenMappingAnActivityWithoutContext() {
    BddLogger.given("an activity targeting an institution and a group");
    Activity activity = ActivityFixture.create().toModel();
    activity.setTargetInstitutionIds(List.of(UUID.randomUUID()));
    activity.setTargetGroupIds(List.of(UUID.randomUUID()));

    BddLogger.when("mapping to ActivityContentDTO without resolved targets");
    BddLogger.then("the targets should be empty");
    assertEquals(InstitutionsResolutionDTO.empty(), mapper.toDTO(activity).targetInstitutions());
    assertEquals(GroupsResolutionDTO.empty(), mapper.toDTO(activity).targetGroups());
    assertEquals(
        InstitutionsResolutionDTO.empty(), mapper.toDTO(activity, List.of()).targetInstitutions());
    assertEquals(GroupsResolutionDTO.empty(), mapper.toDTO(activity, List.of()).targetGroups());
  }

  @Test
  void shouldMapAssessmentFromActivity() {
    BddLogger.given("an activity allowing a comment and a grade");
    Activity activity =
        ActivityFixture.create().withAssessment(new ActivityAssessment(true, 20, null)).toModel();

    BddLogger.when("mapping to ActivityContentDTO");
    ActivityContentDTO dto = mapper.toDTO(activity);

    BddLogger.then("the assessment should be carried by the DTO");
    assertNotNull(dto.assessment());
    assertEquals(Boolean.TRUE, dto.assessment().comment());
    assertEquals(20, dto.assessment().grade());
    assertNull(dto.assessment().validation());
  }

  @Test
  void shouldMapAssessmentFromDraft() {
    BddLogger.given("an activity draft allowing a validation");
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());
    draft.setAssessment(new ActivityAssessment(null, null, true));

    BddLogger.when("mapping to ActivityContentDTO");
    ActivityContentDTO dto =
        mapper.toDTO(draft, null, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());

    BddLogger.then("the assessment should be carried by the DTO");
    assertNotNull(dto.assessment());
    assertEquals(Boolean.TRUE, dto.assessment().validation());
    assertNull(dto.assessment().grade());
  }

  @Test
  void shouldMapAssessmentToNullWhenAbsent() {
    BddLogger.given("an activity and a draft without assessment");
    Activity activity = ActivityFixture.create().toModel();
    ActivityDraft draft = ActivityDraft.create("draft title", StaffFixture.create().toModel());

    BddLogger.when("mapping to ActivityContentDTO");
    BddLogger.then("the assessment should be null");
    assertNull(mapper.toDTO(activity).assessment());
    assertNull(
        mapper
            .toDTO(draft, null, Set.of(), List.of(), List.of(), ActivityTargetsData.empty())
            .assessment());
  }
}
