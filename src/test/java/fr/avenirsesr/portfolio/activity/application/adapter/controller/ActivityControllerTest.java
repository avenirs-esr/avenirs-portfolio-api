package fr.avenirsesr.portfolio.activity.application.adapter.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.data.application.adapter.response.PagedResponse;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PageInfo;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import fr.avenirsesr.portfolio.common.institution.domain.model.enums.EInstitutionType;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.shared.application.adapter.mapper.FileDTOMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.controller.ActivityController;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityAuthorizationDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityContentDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityFeedbacksPreviewDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityOverviewDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityStaffLibraryDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityStaffOverviewDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityStaffOverviewStateDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.GroupsResolutionDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.InstitutionsResolutionDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.StaffInfoDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityAuthorizationDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityContentDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityFeedbacksPreviewMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityOverviewDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityStaffLibraryDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityStaffOverviewDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityAuthorizationsRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDraftCreationRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDuplicationRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.StaffAuthorizationRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.response.ActivityDraftCreationResponse;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityAuthorizationDefinition;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffLibraryData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityTargetsData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityWithStudentStatusData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.TargetResolutionData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityAuthorization;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityDraft;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityAuthorizationService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityService;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StaffFixture;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class ActivityControllerTest {

  @Mock private ActivityService activityService;
  @Mock private ActivityAuthorizationService activityAuthorizationService;
  @Mock private ActivityAuthorizationDtoMapper activityAuthorizationDtoMapper;
  @Mock private ActivityOverviewDtoMapper activityOverviewDtoMapper;
  @Mock private ActivityStaffOverviewDtoMapper activityStaffOverviewDtoMapper;
  @Mock private ActivityStaffLibraryDtoMapper activityStaffLibraryDtoMapper;
  @Mock private ActivityContentDtoMapper activityContentDtoMapper;
  @Mock private ActivityFeedbacksPreviewMapper activityFeedbacksPreviewMapper;
  @Mock private FileDTOMapper fileDTOMapper;

  @InjectMocks private ActivityController controller;

  private Activity activity;
  private Principal principal;
  private static StaffInfoDTO AUTHOR;

  @BeforeEach
  void setUp() {
    var userId = UUID.randomUUID();
    AUTHOR = new StaffInfoDTO(userId, "staff firstname", "staff lastname");
    activity = ActivityFixture.create().toModel();
    principal = () -> userId.toString();
  }

  private static ActivityStaffOverviewData group(ActivityStaffLibraryData state) {
    return new ActivityStaffOverviewData(state.activityId(), List.of(), List.of(state));
  }

  @Test
  void shouldReturnActivitiesViewWithoutThematic() {
    BddLogger.given("an ActivityController");

    PageInfo pageInfo = new PageInfo(0, 10, 1);

    ActivityWithStudentStatusData data =
        new ActivityWithStudentStatusData(activity, true, EDeclaredActivityStatus.SUBSCRIBED);

    PagedResult<ActivityWithStudentStatusData> pagedResult =
        new PagedResult<>(List.of(data), pageInfo);

    when(activityService.activitiesView(eq(null), any(PageCriteria.class))).thenReturn(pagedResult);
    when(activityOverviewDtoMapper.toDTO(data))
        .thenReturn(
            new ActivityOverviewDTO(
                activity.getId(),
                AUTHOR,
                null,
                null,
                EDeclaredActivityStatus.SUBSCRIBED,
                null,
                null,
                null,
                false));

    BddLogger.when("getting activities view without thematic");
    ResponseEntity<PagedResponse<ActivityOverviewDTO>> response =
        controller.getActivitiesView(principal, 0, 10, null);

    BddLogger.then("it should return the activities view");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    ActivityOverviewDTO dto = response.getBody().data().getFirst();
    assertEquals(activity.getId(), dto.id());
    assertEquals(EDeclaredActivityStatus.SUBSCRIBED, dto.status());

    verify(activityService).activitiesView(eq(null), any(PageCriteria.class));
  }

  @Test
  void shouldReturnActivitiesViewWithThematic() {
    BddLogger.given("an ActivityController with thematic filter");

    PageInfo pageInfo = new PageInfo(0, 10, 1);

    ActivityWithStudentStatusData data = new ActivityWithStudentStatusData(activity, true, null);

    PagedResult<ActivityWithStudentStatusData> pagedResult =
        new PagedResult<>(List.of(data), pageInfo);

    when(activityService.activitiesView(eq(EActivityThematic.EXPERIENCES), any(PageCriteria.class)))
        .thenReturn(pagedResult);
    when(activityOverviewDtoMapper.toDTO(data))
        .thenReturn(
            new ActivityOverviewDTO(
                activity.getId(), AUTHOR, null, null, null, null, null, null, false));

    BddLogger.when("getting activities view with thematic");
    var response = controller.getActivitiesView(principal, 0, 10, EActivityThematic.EXPERIENCES);

    BddLogger.then("it should return filtered activities");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    ActivityOverviewDTO dto = response.getBody().data().getFirst();
    assertEquals(activity.getId(), dto.id());
    assertNull(dto.status());

    verify(activityService)
        .activitiesView(eq(EActivityThematic.EXPERIENCES), any(PageCriteria.class));
  }

  @Test
  void shouldReturnEmptyActivitiesView() {
    BddLogger.given("an ActivityController with no activities");

    PageInfo pageInfo = new PageInfo(0, 10, 0);

    PagedResult<ActivityWithStudentStatusData> pagedResult = new PagedResult<>(List.of(), pageInfo);

    when(activityService.activitiesView(any(), any(PageCriteria.class))).thenReturn(pagedResult);

    BddLogger.when("getting activities view with no results");
    var response = controller.getActivitiesView(principal, 0, 10, null);

    BddLogger.then("it should return empty content");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertTrue(response.getBody().data().isEmpty());

    verify(activityService).activitiesView(any(), any(PageCriteria.class));
  }

  @Test
  void shouldReturnLatestActivitiesView() {
    BddLogger.given("an ActivityController for latest activities");

    PageInfo pageInfo = new PageInfo(0, 10, 1);

    ActivityWithStudentStatusData data = new ActivityWithStudentStatusData(activity, false, null);

    PagedResult<ActivityWithStudentStatusData> pagedResult =
        new PagedResult<>(List.of(data), pageInfo);

    when(activityService.latestActivitiesView(any(PageCriteria.class))).thenReturn(pagedResult);
    when(activityOverviewDtoMapper.toDTO(data))
        .thenReturn(
            new ActivityOverviewDTO(
                activity.getId(), AUTHOR, null, null, null, null, null, null, false));

    BddLogger.when("getting latest activities view");
    var response = controller.getLatestActivitiesView(principal, 0, 10);

    BddLogger.then("it should return latest activities with correct data");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    ActivityOverviewDTO dto = response.getBody().data().getFirst();
    assertEquals(activity.getId(), dto.id());
    assertNull(dto.status()); // latest activities have no status

    verify(activityService).latestActivitiesView(any(PageCriteria.class));
  }

  @Test
  void shouldReturnLatestActivitiesViewWithSingleActivity() {
    BddLogger.given("an ActivityController for latest activities");

    PageInfo pageInfo = new PageInfo(0, 10, 1);

    ActivityWithStudentStatusData data = new ActivityWithStudentStatusData(activity, false, null);

    PagedResult<ActivityWithStudentStatusData> pagedResult =
        new PagedResult<>(List.of(data), pageInfo);

    when(activityService.latestActivitiesView(any(PageCriteria.class))).thenReturn(pagedResult);
    when(activityOverviewDtoMapper.toDTO(data))
        .thenReturn(
            new ActivityOverviewDTO(
                activity.getId(), AUTHOR, null, null, null, null, null, null, false));

    BddLogger.when("getting latest activities view");
    var response = controller.getLatestActivitiesView(principal, 0, 10);

    BddLogger.then("it should return latest activities with correct data");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    ActivityOverviewDTO dto = response.getBody().data().getFirst();
    assertEquals(activity.getId(), dto.id());
    assertNull(dto.status()); // latest activities have no status

    verify(activityService).latestActivitiesView(any(PageCriteria.class));
  }

  @Test
  void shouldReturnLatestActivitiesViewWithMultipleActivities() {
    BddLogger.given("an ActivityController with multiple latest activities");

    PageInfo pageInfo = new PageInfo(0, 10, 2);

    Activity activity2 = ActivityFixture.create().toModel();

    List<ActivityWithStudentStatusData> dataList =
        List.of(
            new ActivityWithStudentStatusData(activity, false, null),
            new ActivityWithStudentStatusData(activity2, false, null));

    PagedResult<ActivityWithStudentStatusData> pagedResult = new PagedResult<>(dataList, pageInfo);

    when(activityService.latestActivitiesView(any(PageCriteria.class))).thenReturn(pagedResult);
    when(activityOverviewDtoMapper.toDTO(dataList.get(0)))
        .thenReturn(
            new ActivityOverviewDTO(
                activity.getId(), AUTHOR, null, null, null, null, null, null, false));
    when(activityOverviewDtoMapper.toDTO(dataList.get(1)))
        .thenReturn(
            new ActivityOverviewDTO(
                activity2.getId(), AUTHOR, null, null, null, null, null, null, false));

    BddLogger.when("getting latest activities view");
    var response = controller.getLatestActivitiesView(principal, 0, 10);

    BddLogger.then("it should return all latest activities");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(2, response.getBody().data().size());

    List<UUID> ids = response.getBody().data().stream().map(ActivityOverviewDTO::id).toList();
    assertTrue(ids.contains(activity.getId()));
    assertTrue(ids.contains(activity2.getId()));

    verify(activityService).latestActivitiesView(any(PageCriteria.class));
  }

  @Test
  void shouldReturnEmptyLatestActivitiesView() {
    BddLogger.given("an ActivityController with no latest activities");

    PageInfo pageInfo = new PageInfo(0, 10, 0);

    PagedResult<ActivityWithStudentStatusData> pagedResult = new PagedResult<>(List.of(), pageInfo);

    when(activityService.latestActivitiesView(any(PageCriteria.class))).thenReturn(pagedResult);

    BddLogger.when("getting latest activities view with no results");
    var response = controller.getLatestActivitiesView(principal, 0, 10);

    BddLogger.then("it should return empty content");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertTrue(response.getBody().data().isEmpty());

    verify(activityService).latestActivitiesView(any(PageCriteria.class));
  }

  @Test
  void shouldReturnActivitiesWithFeedbacks() {
    BddLogger.given("an ActivityController with activities having feedbacks");

    PageInfo pageInfo = new PageInfo(0, 10, 1);
    ActivityFeedbacksPreviewDTO dto = mock(ActivityFeedbacksPreviewDTO.class);

    PagedResult<Activity> pagedResult = new PagedResult<>(List.of(activity), pageInfo);

    when(activityService.getActivitiesWithFeedbacks(anyList(), any(PageCriteria.class)))
        .thenReturn(pagedResult);

    when(activityFeedbacksPreviewMapper.toDTO(activity)).thenReturn(dto);

    BddLogger.when("getting activities with feedbacks");

    var response =
        controller.getActivitiesWithFeedbacks(
            principal, List.of(EFeedbackStatus.values()[0]), 0, 10);

    BddLogger.then("it should return the activities with feedbacks");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());
    assertEquals(dto, response.getBody().data().getFirst());

    verify(activityService)
        .getActivitiesWithFeedbacks(
            eq(List.of(EFeedbackStatus.values()[0])),
            argThat(criteria -> criteria.page() == 0 && criteria.pageSize() == 10));

    verify(activityFeedbacksPreviewMapper).toDTO(activity);
  }

  @Test
  void shouldReturnEmptyActivitiesWithFeedbacks() {
    BddLogger.given("an ActivityController with no activities having feedbacks");

    PageInfo pageInfo = new PageInfo(0, 10, 0);

    when(activityService.getActivitiesWithFeedbacks(anyList(), any(PageCriteria.class)))
        .thenReturn(new PagedResult<>(List.of(), pageInfo));

    BddLogger.when("getting activities with feedbacks with no results");

    var response = controller.getActivitiesWithFeedbacks(principal, List.of(), 0, 10);

    BddLogger.then("it should return an empty result");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertTrue(response.getBody().data().isEmpty());

    verify(activityService)
        .getActivitiesWithFeedbacks(
            eq(List.of()), argThat(criteria -> criteria.page() == 0 && criteria.pageSize() == 10));

    verifyNoInteractions(activityFeedbacksPreviewMapper);
  }

  @Test
  void shouldForwardFeedbackStatusesToService() {
    BddLogger.given("an ActivityController with feedback status");

    PageInfo pageInfo = new PageInfo(0, 10, 0);

    EFeedbackStatus status = EFeedbackStatus.values()[0];

    when(activityService.getActivitiesWithFeedbacks(eq(List.of(status)), any(PageCriteria.class)))
        .thenReturn(new PagedResult<>(List.of(), pageInfo));

    BddLogger.when("getting activities with a feedback status filter");

    controller.getActivitiesWithFeedbacks(principal, List.of(status), 0, 10);

    BddLogger.then("the statuses should be forwarded to the service");

    verify(activityService)
        .getActivitiesWithFeedbacks(
            eq(List.of(status)),
            argThat(criteria -> criteria.page() == 0 && criteria.pageSize() == 10));
  }

  @Test
  void shouldReturnStaffActivityWorkingSpace() {
    BddLogger.given("an ActivityController for staff working space");

    PageInfo pageInfo = new PageInfo(0, 8, 1);
    var staff = mock(Staff.class);

    var overviewData =
        new ActivityStaffLibraryData(
            UUID.randomUUID(),
            "Mon activité",
            EActivityThematic.EXPERIENCES,
            List.of(staff),
            EActivityStatus.PUBLISHED,
            Instant.now());

    var pagedResult = new PagedResult<>(List.of(group(overviewData)), pageInfo);

    when(activityService.staffActivityWorkingSpace(any(PageCriteria.class), eq(null)))
        .thenReturn(pagedResult);

    var expectedState =
        new ActivityStaffOverviewStateDTO(
            overviewData.activityId(),
            EActivityStatus.PUBLISHED,
            EActivityThematic.EXPERIENCES,
            "title",
            Instant.now());

    var expectedDto =
        new ActivityStaffOverviewDTO(
            overviewData.activityId(), List.of(AUTHOR), List.of(expectedState));
    when(activityStaffOverviewDtoMapper.toDTO(group(overviewData))).thenReturn(expectedDto);

    BddLogger.when("getting staff activity working space");
    var response = controller.getStaffActivityWorkingSpace(principal, 0, 8, null);

    BddLogger.then("it should return the working space with correct data");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    var dto = response.getBody().data().getFirst();
    assertEquals(overviewData.activityId(), dto.activityId());
    assertEquals(EActivityStatus.PUBLISHED, dto.states().getFirst().activityStatus());

    verify(activityService).staffActivityWorkingSpace(any(PageCriteria.class), eq(null));
    verify(activityStaffOverviewDtoMapper).toDTO((group(overviewData)));
  }

  @Test
  void shouldReturnStaffActivityWorkingSpaceWithDraftAndPublished() {
    BddLogger.given("an ActivityController with both draft and published activities");

    PageInfo pageInfo = new PageInfo(0, 8, 2);
    var staff = mock(Staff.class);

    UUID activityId = UUID.randomUUID();
    var draft =
        new ActivityStaffLibraryData(
            activityId,
            "Brouillon",
            EActivityThematic.RESUMES,
            List.of(staff),
            EActivityStatus.DRAFT,
            Instant.now());
    var published =
        new ActivityStaffLibraryData(
            activityId,
            "Publiée",
            EActivityThematic.EXPERIENCES,
            List.of(staff),
            EActivityStatus.PUBLISHED,
            Instant.now().minusSeconds(3600));

    var group =
        new ActivityStaffOverviewData(activityId, List.of(staff), List.of(published, draft));

    when(activityService.staffActivityWorkingSpace(any(PageCriteria.class), eq(null)))
        .thenReturn(new PagedResult<>(List.of(group), pageInfo));

    var expectedDto =
        new ActivityStaffOverviewDTO(
            activityId,
            List.of(AUTHOR),
            List.of(
                new ActivityStaffOverviewStateDTO(
                    published.activityId(),
                    EActivityStatus.PUBLISHED,
                    EActivityThematic.EXPERIENCES,
                    "Publiée",
                    published.updatedAt()),
                new ActivityStaffOverviewStateDTO(
                    draft.activityId(),
                    EActivityStatus.DRAFT,
                    EActivityThematic.RESUMES,
                    "Brouillon",
                    draft.updatedAt())));

    when(activityStaffOverviewDtoMapper.toDTO(group)).thenReturn(expectedDto);

    BddLogger.when("getting staff activity working space");
    var response = controller.getStaffActivityWorkingSpace(principal, 0, 8, null);

    BddLogger.then("it should return both draft and published activities");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    var dto = response.getBody().data().getFirst();

    assertEquals(activityId, dto.activityId());
    assertEquals(2, dto.states().size());

    assertEquals(EActivityStatus.PUBLISHED, dto.states().get(0).activityStatus());

    assertEquals(EActivityStatus.DRAFT, dto.states().get(1).activityStatus());

    verify(activityService).staffActivityWorkingSpace(any(PageCriteria.class), eq(null));
    verify(activityStaffOverviewDtoMapper).toDTO(group);
  }

  @Test
  void shouldForwardPageCriteriaToService() {
    BddLogger.given("an ActivityController receiving specific pagination params");

    PageInfo pageInfo = new PageInfo(2, 5, 0);

    when(activityService.staffActivityWorkingSpace(any(PageCriteria.class), eq(null)))
        .thenReturn(new PagedResult<>(List.of(), pageInfo));

    BddLogger.when("getting staff activity working space with page=2 and pageSize=5");
    controller.getStaffActivityWorkingSpace(principal, 2, 5, null);

    BddLogger.then("it should forward the pagination params to the service");

    verify(activityService)
        .staffActivityWorkingSpace(
            argThat(criteria -> criteria.page() == 2 && criteria.pageSize() == 5), eq(null));
  }

  @Test
  void shouldReturnStaffActivityLibrary() {
    BddLogger.given("an ActivityController for staff library");

    PageInfo pageInfo = new PageInfo(0, 8, 1);
    var staff = mock(Staff.class);

    var overviewData =
        new ActivityStaffLibraryData(
            UUID.randomUUID(),
            "Mon activité",
            EActivityThematic.EXPERIENCES,
            List.of(staff),
            EActivityStatus.PUBLISHED,
            Instant.now());

    var pagedResult = new PagedResult<>(List.of(overviewData), pageInfo);

    when(activityService.staffActivityLibrary(eq(null), any(PageCriteria.class)))
        .thenReturn(pagedResult);

    var expectedDto =
        new ActivityStaffLibraryDTO(
            overviewData.activityId(),
            List.of(AUTHOR),
            "title",
            EActivityThematic.EXPERIENCES,
            EActivityStatus.PUBLISHED,
            Instant.now());
    when(activityStaffLibraryDtoMapper.toDTO(overviewData)).thenReturn(expectedDto);

    BddLogger.when("getting staff activity library");
    var response = controller.getStaffActivityLibrary(principal, 0, 8, null);

    BddLogger.then("it should return the library with correct data");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    var dto = response.getBody().data().getFirst();
    assertEquals(overviewData.activityId(), dto.activityId());
    assertEquals(EActivityStatus.PUBLISHED, dto.activityStatus());

    verify(activityService).staffActivityLibrary(eq(null), any(PageCriteria.class));
    verify(activityStaffLibraryDtoMapper).toDTO(overviewData);
  }

  @Test
  void shouldReturnStaffActivityLibraryWithThematic() {
    BddLogger.given("an ActivityController for staff library with thematic filter");

    PageInfo pageInfo = new PageInfo(0, 8, 1);
    var staff = mock(Staff.class);

    var overviewData =
        new ActivityStaffLibraryData(
            UUID.randomUUID(),
            "Mon activité",
            EActivityThematic.EXPERIENCES,
            List.of(staff),
            EActivityStatus.PUBLISHED,
            Instant.now());

    var pagedResult = new PagedResult<>(List.of(overviewData), pageInfo);

    when(activityService.staffActivityLibrary(
            eq(EActivityThematic.EXPERIENCES), any(PageCriteria.class)))
        .thenReturn(pagedResult);

    when(activityStaffLibraryDtoMapper.toDTO(overviewData))
        .thenReturn(
            new ActivityStaffLibraryDTO(
                overviewData.activityId(),
                List.of(AUTHOR),
                "title",
                EActivityThematic.EXPERIENCES,
                EActivityStatus.PUBLISHED,
                Instant.now()));

    BddLogger.when("getting staff activity library with thematic");
    var response =
        controller.getStaffActivityLibrary(principal, 0, 8, EActivityThematic.EXPERIENCES);

    BddLogger.then("it should return filtered activities");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().data().size());

    verify(activityService)
        .staffActivityLibrary(eq(EActivityThematic.EXPERIENCES), any(PageCriteria.class));
  }

  @Test
  void shouldReturnEmptyStaffActivityLibrary() {
    BddLogger.given("an ActivityController with no activities in library");

    PageInfo pageInfo = new PageInfo(0, 8, 0);

    when(activityService.staffActivityLibrary(any(), any(PageCriteria.class)))
        .thenReturn(new PagedResult<>(List.of(), pageInfo));

    BddLogger.when("getting staff activity library with no results");
    var response = controller.getStaffActivityLibrary(principal, 0, 8, null);

    BddLogger.then("it should return empty content");

    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertTrue(response.getBody().data().isEmpty());

    verify(activityService).staffActivityLibrary(any(), any(PageCriteria.class));
    verifyNoInteractions(activityStaffOverviewDtoMapper);
  }

  @Test
  void shouldForwardPageCriteriaToLibraryService() {
    BddLogger.given("an ActivityController receiving specific pagination params");

    PageInfo pageInfo = new PageInfo(2, 5, 0);

    when(activityService.staffActivityLibrary(any(), any(PageCriteria.class)))
        .thenReturn(new PagedResult<>(List.of(), pageInfo));

    BddLogger.when("getting staff activity library with page=2 and pageSize=5");
    controller.getStaffActivityLibrary(principal, 2, 5, null);

    BddLogger.then("it should forward the pagination params to the service");

    verify(activityService)
        .staffActivityLibrary(
            any(), argThat(criteria -> criteria.page() == 2 && criteria.pageSize() == 5));
  }

  @Test
  void shouldApplyMapperToEachItem() {
    BddLogger.given("an ActivityController with multiple activities to map");

    PageInfo pageInfo = new PageInfo(0, 8, 4);
    var staff = mock(Staff.class);

    var g1 =
        group(
            new ActivityStaffLibraryData(
                UUID.randomUUID(),
                "A1",
                EActivityThematic.EXPERIENCES,
                List.of(staff),
                EActivityStatus.PUBLISHED,
                Instant.now()));
    var g2 =
        group(
            new ActivityStaffLibraryData(
                UUID.randomUUID(),
                "A2",
                EActivityThematic.RESUMES,
                List.of(staff),
                EActivityStatus.DRAFT,
                Instant.now()));
    var g3 =
        group(
            new ActivityStaffLibraryData(
                UUID.randomUUID(),
                "A3",
                EActivityThematic.SELF_KNOWLEDGE,
                List.of(staff),
                EActivityStatus.DRAFT,
                Instant.now()));
    var g4 =
        group(
            new ActivityStaffLibraryData(
                UUID.randomUUID(),
                "A4",
                EActivityThematic.OTHER,
                List.of(staff),
                EActivityStatus.DRAFT,
                Instant.now()));

    when(activityService.staffActivityWorkingSpace(any(PageCriteria.class), eq(null)))
        .thenReturn(new PagedResult<>(List.of(g1, g2, g3, g4), pageInfo));

    when(activityStaffOverviewDtoMapper.toDTO(g1))
        .thenReturn(new ActivityStaffOverviewDTO(g1.activityId(), List.of(AUTHOR), List.of()));
    when(activityStaffOverviewDtoMapper.toDTO(g2))
        .thenReturn(new ActivityStaffOverviewDTO(g2.activityId(), List.of(AUTHOR), List.of()));
    when(activityStaffOverviewDtoMapper.toDTO(g3))
        .thenReturn(new ActivityStaffOverviewDTO(g3.activityId(), List.of(AUTHOR), List.of()));
    when(activityStaffOverviewDtoMapper.toDTO(g4))
        .thenReturn(new ActivityStaffOverviewDTO(g4.activityId(), List.of(AUTHOR), List.of()));

    BddLogger.when("getting staff activity working space");
    var response = controller.getStaffActivityWorkingSpace(principal, 0, 8, null);

    BddLogger.then("the mapper should be called once per item");

    assertEquals(4, response.getBody().data().size());
    verify(activityStaffOverviewDtoMapper, times(4)).toDTO(any(ActivityStaffOverviewData.class));
  }

  @Test
  void shouldReturnContentForPublishedActivityWithTheEnrolledStudentsOfTheMainActivity() {
    BddLogger.given("a published activity with enrolled students");
    UUID activityId = activity.getId();
    ActivityContentDTO dto =
        new ActivityContentDTO(
            activityId,
            activity.getTitle(),
            activity.getThematic(),
            activity.getStatus(),
            activity.getSummary(),
            null,
            null,
            null,
            null,
            true,
            0,
            0,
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
            Instant.now(),
            Instant.now());

    when(activityService.getActivityById(activityId)).thenReturn(activity);
    when(activityService.getMainActivityOf(activity)).thenReturn(activity);
    when(activityService.hasEnrolledStudents(activityId)).thenReturn(true);
    when(fileDTOMapper.toFileDTOs(activity.getFiles(), null)).thenReturn(List.of());
    when(activityService.resolveTargets(
            activity.getTargetInstitutionIds(), activity.getTargetGroupIds()))
        .thenReturn(ActivityTargetsData.empty());
    when(activityContentDtoMapper.toDTO(
            activity,
            activity.getStatus(),
            false,
            true,
            Set.of(EActivityRight.EDIT),
            List.of(),
            List.of(),
            ActivityTargetsData.empty()))
        .thenReturn(dto);
    when(activityAuthorizationService.getLoggedInStaffRights(activityId))
        .thenReturn(Set.of(EActivityRight.EDIT));
    BddLogger.when("getting the activity content for status PUBLISHED");

    var request = createMockRequest();
    var response = controller.getActivityContent(request, EActivityStatus.PUBLISHED, activityId);

    BddLogger.then("it should pass the enrolled students of the main activity to the mapper");
    assertEquals(200, response.getStatusCode().value());
    assertEquals(dto, response.getBody());
    verify(activityContentDtoMapper)
        .toDTO(
            activity,
            activity.getStatus(),
            false,
            true,
            Set.of(EActivityRight.EDIT),
            List.of(),
            List.of(),
            ActivityTargetsData.empty());
  }

  @Test
  void shouldReturnContentForUnpublishedActivityWithTheEnrolledStudentsOfTheMainActivity() {
    BddLogger.given("an unpublished activity without enrolled student");
    UUID activityId = activity.getId();
    ActivityContentDTO dto =
        new ActivityContentDTO(
            activityId,
            activity.getTitle(),
            activity.getThematic(),
            activity.getStatus(),
            activity.getSummary(),
            null,
            null,
            null,
            null,
            true,
            0,
            0,
            false,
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
            Instant.now(),
            Instant.now());

    when(activityService.getActivityById(activityId)).thenReturn(activity);
    when(activityService.getMainActivityOf(activity)).thenReturn(activity);
    when(activityService.hasEnrolledStudents(activityId)).thenReturn(false);
    when(fileDTOMapper.toFileDTOs(activity.getFiles(), null)).thenReturn(List.of());
    when(activityService.resolveTargets(
            activity.getTargetInstitutionIds(), activity.getTargetGroupIds()))
        .thenReturn(ActivityTargetsData.empty());
    when(activityContentDtoMapper.toDTO(
            activity,
            activity.getStatus(),
            false,
            false,
            Set.of(EActivityRight.EDIT),
            List.of(),
            List.of(),
            ActivityTargetsData.empty()))
        .thenReturn(dto);
    when(activityAuthorizationService.getLoggedInStaffRights(activityId))
        .thenReturn(Set.of(EActivityRight.EDIT));
    BddLogger.when("getting the activity content for status UNPUBLISHED");

    var request = createMockRequest();
    var response = controller.getActivityContent(request, EActivityStatus.UNPUBLISHED, activityId);

    BddLogger.then("it should pass the enrolled students of the main activity to the mapper");
    assertEquals(200, response.getStatusCode().value());
    assertEquals(dto, response.getBody());
    verify(activityContentDtoMapper)
        .toDTO(
            activity,
            activity.getStatus(),
            false,
            false,
            Set.of(EActivityRight.EDIT),
            List.of(),
            List.of(),
            ActivityTargetsData.empty());
  }

  @Test
  void shouldPassTheEnrolledStudentsOfTheMainActivityWhenGettingASubActivityContent() {
    BddLogger.given("a published sub-activity whose main activity has enrolled students");
    Activity mainActivity = ActivityFixture.create().toModel();
    UUID subActivityId = activity.getId();
    when(activityService.getActivityById(subActivityId)).thenReturn(activity);
    when(activityService.getMainActivityOf(activity)).thenReturn(mainActivity);
    when(activityService.hasEnrolledStudents(mainActivity.getId())).thenReturn(true);

    BddLogger.when("getting the content of the sub-activity");
    controller.getActivityContent(createMockRequest(), EActivityStatus.PUBLISHED, subActivityId);

    BddLogger.then("hasEnrolledStudent should be computed on the main activity");
    verify(activityContentDtoMapper)
        .toDTO(
            eq(activity),
            eq(mainActivity.getStatus()),
            eq(false),
            eq(true),
            any(),
            any(),
            any(),
            any());
    verify(activityService, never()).hasEnrolledStudents(subActivityId);
  }

  @Test
  void shouldReturnContentForDraftUsingComputedHasEnrolledStudent() {
    BddLogger.given("an activity draft");
    UUID draftId = UUID.randomUUID();
    ActivityDraft draft = mock(ActivityDraft.class);
    ActivityContentDTO dto =
        new ActivityContentDTO(
            draftId,
            "title",
            EActivityThematic.EXPERIENCES,
            EActivityStatus.DRAFT,
            "summary",
            null,
            null,
            null,
            null,
            true,
            0,
            0,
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
            Instant.now(),
            Instant.now());

    when(activityService.getActivityDraftById(draftId)).thenReturn(draft);
    when(draft.getId()).thenReturn(draftId);
    when(activityService.hasEnrolledStudents(draftId)).thenReturn(true);
    when(draft.getFiles()).thenReturn(List.of());
    when(fileDTOMapper.toFileDTOs(List.of(), null)).thenReturn(List.of());
    when(activityAuthorizationService.getLoggedInStaffDraftRights(any())).thenReturn(Set.of());
    when(activityService.resolveTargets(List.of(), List.of()))
        .thenReturn(ActivityTargetsData.empty());
    when(activityContentDtoMapper.toDTO(
            draft, true, Set.of(), List.of(), List.of(), ActivityTargetsData.empty()))
        .thenReturn(dto);

    BddLogger.when("getting the activity content for status DRAFT");

    var request = createMockRequest();

    var response = controller.getActivityContent(request, EActivityStatus.DRAFT, draftId);

    BddLogger.then("it should return the DTO built from the computed hasEnrolledStudents value");
    assertEquals(200, response.getStatusCode().value());
    assertEquals(dto, response.getBody());
    verify(activityService).hasEnrolledStudents(draftId);
    verify(activityContentDtoMapper)
        .toDTO(draft, true, Set.of(), List.of(), List.of(), ActivityTargetsData.empty());
  }

  @Test
  void shouldPassTheEnrolledStudentsOfTheMainActivityWhenGettingASubActivityDraftContent() {
    BddLogger.given("a sub-activity draft whose main activity has enrolled students");
    UUID subActivityDraftId = UUID.randomUUID();
    UUID mainActivityId = UUID.randomUUID();
    ActivityDraft subActivityDraft = mock(ActivityDraft.class);
    when(activityService.getActivityDraftById(subActivityDraftId)).thenReturn(subActivityDraft);
    when(subActivityDraft.getMainActivityId()).thenReturn(Optional.of(mainActivityId));
    when(activityService.hasEnrolledStudents(mainActivityId)).thenReturn(true);

    BddLogger.when("getting the content of the sub-activity draft");
    controller.getActivityContent(createMockRequest(), EActivityStatus.DRAFT, subActivityDraftId);

    BddLogger.then("hasEnrolledStudent should be computed on the main activity");
    verify(activityContentDtoMapper)
        .toDTO(eq(subActivityDraft), eq(true), any(), any(), any(), any());
    verify(activityService, never()).hasEnrolledStudents(subActivityDraftId);
  }

  @Test
  void shouldPassTheResolvedTargetsOfThePublishedActivityToTheMapper() {
    BddLogger.given("a published activity targeting an institution and a group");
    UUID activityId = activity.getId();
    UUID institutionId = UUID.randomUUID();
    UUID groupId = UUID.randomUUID();
    activity.setTargetInstitutionIds(List.of(institutionId));
    activity.setTargetGroupIds(List.of(groupId));
    ActivityTargetsData targets = targetsOf(institutionId, groupId);
    when(activityService.getActivityById(activityId)).thenReturn(activity);
    when(activityService.getMainActivityOf(activity)).thenReturn(activity);
    when(activityService.resolveTargets(List.of(institutionId), List.of(groupId)))
        .thenReturn(targets);

    BddLogger.when("getting the activity content for status PUBLISHED");
    controller.getActivityContent(createMockRequest(), EActivityStatus.PUBLISHED, activityId);

    BddLogger.then("the targets resolved from the activity should be passed to the mapper");
    verify(activityContentDtoMapper)
        .toDTO(eq(activity), any(), any(), any(), any(), any(), any(), eq(targets));
  }

  @Test
  void shouldPassTheResolvedTargetsOfTheDraftToTheMapper() {
    BddLogger.given("a draft targeting an institution and a group");
    UUID draftId = UUID.randomUUID();
    UUID institutionId = UUID.randomUUID();
    UUID groupId = UUID.randomUUID();
    ActivityDraft draft = mock(ActivityDraft.class);
    when(draft.getTargetInstitutionIds()).thenReturn(List.of(institutionId));
    when(draft.getTargetGroupIds()).thenReturn(List.of(groupId));
    ActivityTargetsData targets = targetsOf(institutionId, groupId);
    when(activityService.getActivityDraftById(draftId)).thenReturn(draft);
    when(activityService.resolveTargets(List.of(institutionId), List.of(groupId)))
        .thenReturn(targets);

    BddLogger.when("getting the activity content for status DRAFT");
    controller.getActivityContent(createMockRequest(), EActivityStatus.DRAFT, draftId);

    BddLogger.then("the targets resolved from the draft should be passed to the mapper");
    verify(activityContentDtoMapper).toDTO(eq(draft), any(), any(), any(), any(), eq(targets));
  }

  private static ActivityTargetsData targetsOf(UUID institutionId, UUID groupId) {
    return new ActivityTargetsData(
        new TargetResolutionData<>(
            List.of(
                new InstitutionReadModel(
                    institutionId, "IUT de Rennes", EInstitutionType.SECONDARY, null)),
            List.of()),
        new TargetResolutionData<>(List.of(), List.of(groupId)));
  }

  @Test
  void shouldCreateDraftFromActivityAndReturnItsId() {
    BddLogger.given("an existing activity and its author");
    UUID activityId = UUID.randomUUID();
    UUID draftId = UUID.randomUUID();
    ActivityDraft draft = mock(ActivityDraft.class);
    when(draft.getId()).thenReturn(draftId);
    when(activityService.createDraftFromActivity(activityId)).thenReturn(draft);

    BddLogger.when("creating a draft from that activity");
    ResponseEntity<ActivityDraftCreationResponse> response =
        controller.createDraftFromActivity(principal, activityId);

    BddLogger.then("it should return the created draft id");
    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(draftId, response.getBody().draftId());
  }

  @Test
  void shouldCreateSubActivityDraftAndReturnItsId() {
    BddLogger.given("an existing activity draft and a title for the sub-activity");
    UUID activityDraftId = UUID.randomUUID();
    UUID subActivityId = UUID.randomUUID();
    String title = "Première étape";
    ActivityDraft subActivity = mock(ActivityDraft.class);
    when(subActivity.getId()).thenReturn(subActivityId);
    when(activityService.createSubActivityDraft(activityDraftId, title)).thenReturn(subActivity);

    BddLogger.when("adding a sub-activity to that draft");
    ResponseEntity<ActivityDraftCreationResponse> response =
        controller.createSubActivityDraft(
            principal, activityDraftId, new ActivityDraftCreationRequest(title));

    BddLogger.then("it should return 201 with the id of the sub-activity");
    assertEquals(201, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(subActivityId, response.getBody().draftId());
  }

  @Test
  void shouldUpdateTheOrderOfTheSubActivityDraftsAndReturnNoContent() {
    BddLogger.given("an existing activity draft and the ordered ids of its sub-activities");
    UUID activityDraftId = UUID.randomUUID();
    List<UUID> subActivityIds = List.of(UUID.randomUUID(), UUID.randomUUID());

    BddLogger.when("reordering the sub-activities of that draft");
    ResponseEntity<Void> response =
        controller.updateSubActivityDraftsOrder(principal, activityDraftId, subActivityIds);

    BddLogger.then("it should delegate to the service and return 204");
    verify(activityService).updateSubActivityDraftsOrder(activityDraftId, subActivityIds);
    assertEquals(204, response.getStatusCode().value());
  }

  @Test
  void shouldDeleteTheSubActivityDraftAndReturnNoContent() {
    BddLogger.given("an existing activity draft and one of its sub-activities");
    UUID activityDraftId = UUID.randomUUID();
    UUID subActivityId = UUID.randomUUID();

    BddLogger.when("deleting that sub-activity");
    ResponseEntity<Void> response =
        controller.deleteSubActivityDraft(principal, activityDraftId, subActivityId);

    BddLogger.then("it should delegate to the service and return 204");
    verify(activityService).deleteSubActivityDraft(activityDraftId, subActivityId);
    assertEquals(204, response.getStatusCode().value());
  }

  @Test
  void shouldDuplicateActivityAndReturnTheNewDraftId() {
    BddLogger.given("an existing activity and a title for the duplicate");
    UUID activityId = UUID.randomUUID();
    UUID duplicateId = UUID.randomUUID();
    String title = "Copie de l'activité";
    ActivityDraft duplicate = mock(ActivityDraft.class);
    when(duplicate.getId()).thenReturn(duplicateId);
    when(activityService.duplicateActivity(activityId, title)).thenReturn(duplicate);

    BddLogger.when("duplicating that activity with a new title");
    ResponseEntity<ActivityDraftCreationResponse> response =
        controller.duplicateActivity(principal, activityId, new ActivityDuplicationRequest(title));

    BddLogger.then("it should return the id of the newly created draft");
    assertEquals(200, response.getStatusCode().value());
    assertNotNull(response.getBody());
    assertEquals(duplicateId, response.getBody().draftId());
    assertNotEquals(activityId, response.getBody().draftId());
  }

  @Test
  void shouldForwardTheProvidedTitleToTheService() {
    BddLogger.given("an existing activity and a title for the duplicate");
    UUID activityId = UUID.randomUUID();
    ActivityDraft duplicate = mock(ActivityDraft.class);
    when(activityService.duplicateActivity(eq(activityId), eq("Nouveau titre")))
        .thenReturn(duplicate);

    BddLogger.when("duplicating that activity");
    controller.duplicateActivity(
        principal, activityId, new ActivityDuplicationRequest("Nouveau titre"));

    BddLogger.then("the title from the request body should be forwarded to the service");
    verify(activityService).duplicateActivity(activityId, "Nouveau titre");
  }

  private HttpServletRequest createMockRequest() {
    HttpServletRequest request = mock(HttpServletRequest.class);
    lenient().when(request.getScheme()).thenReturn("https");
    lenient().when(request.getServerName()).thenReturn("localhost");
    lenient().when(request.getServerPort()).thenReturn(8080);
    return request;
  }

  @Test
  void shouldPassHaveDraftTrueToMapperWhenPublishedActivityHasDraft() {
    UUID activityId = activity.getId();

    when(activityService.getActivityById(activityId)).thenReturn(activity);
    when(activityService.getMainActivityOf(activity)).thenReturn(activity);

    when(activityService.hasDraftForActivity(activityId)).thenReturn(true);
    when(activityAuthorizationService.getLoggedInStaffRights(activityId))
        .thenReturn(Set.of(EActivityRight.EDIT));
    when(activityService.resolveTargets(
            activity.getTargetInstitutionIds(), activity.getTargetGroupIds()))
        .thenReturn(ActivityTargetsData.empty());
    var request = createMockRequest();

    var response = controller.getActivityContent(request, EActivityStatus.PUBLISHED, activityId);

    assertEquals(200, response.getStatusCode().value());

    verify(activityContentDtoMapper)
        .toDTO(
            activity,
            activity.getStatus(),
            true,
            false,
            Set.of(EActivityRight.EDIT),
            List.of(),
            List.of(),
            ActivityTargetsData.empty());
  }

  @Test
  void shouldDelegateDefinitiveDeletionToTheService() {
    BddLogger.given("an activity id");
    UUID activityId = activity.getId();

    BddLogger.when("deleting the activity definitively");
    var response = controller.deleteActivityDefinitively(principal, activityId);

    BddLogger.then("it should delegate to the service and return 204");
    assertEquals(204, response.getStatusCode().value());
    verify(activityService).deleteActivityDefinitively(activityId);
  }

  @Test
  void shouldReturnTheAuthorizationsOfThePublishedActivity() {
    BddLogger.given("an activity with authorizations");
    UUID activityId = UUID.randomUUID();
    var staff = StaffFixture.create().toModel();
    var authorization =
        ActivityAuthorization.create(activityId, staff, EnumSet.of(EActivityRight.LEADER));
    var dto =
        new ActivityAuthorizationDTO(
            new StaffInfoDTO(staff.getId(), "firstName", "lastName"),
            List.of(EActivityRight.LEADER));
    when(activityAuthorizationService.getActivityAuthorizations(activityId))
        .thenReturn(List.of(authorization));
    when(activityAuthorizationDtoMapper.toDTOs(List.of(authorization))).thenReturn(List.of(dto));

    BddLogger.when("getting the authorizations");
    var response =
        controller.getActivityAuthorizations(principal, EActivityStatus.PUBLISHED, activityId);

    BddLogger.then("it should return the mapped authorizations");
    assertEquals(200, response.getStatusCode().value());
    assertEquals(List.of(dto), response.getBody());
  }

  @Test
  void shouldDefineTheAuthorizationsOfTheDraft() {
    BddLogger.given("an authorizations request on a draft");
    UUID activityId = UUID.randomUUID();
    var staff = StaffFixture.create().toModel();
    var request =
        new ActivityAuthorizationsRequest(
            List.of(
                new StaffAuthorizationRequest(
                    staff.getId(), List.of(EActivityRight.LEADER, EActivityRight.EDIT))));
    var definitions =
        List.of(
            new ActivityAuthorizationDefinition(
                staff.getId(), EnumSet.of(EActivityRight.LEADER, EActivityRight.EDIT)));
    var authorization =
        ActivityAuthorization.create(
            activityId, staff, EnumSet.of(EActivityRight.LEADER, EActivityRight.EDIT));
    var dto =
        new ActivityAuthorizationDTO(
            new StaffInfoDTO(staff.getId(), "firstName", "lastName"),
            List.of(EActivityRight.LEADER, EActivityRight.EDIT));
    when(activityAuthorizationDtoMapper.toDefinitions(request)).thenReturn(definitions);
    when(activityAuthorizationService.defineDraftAuthorizations(activityId, definitions))
        .thenReturn(List.of(authorization));
    when(activityAuthorizationDtoMapper.toDTOs(List.of(authorization))).thenReturn(List.of(dto));

    BddLogger.when("defining the authorizations");
    var response =
        controller.defineActivityAuthorizations(
            principal, EActivityStatus.DRAFT, activityId, request);

    BddLogger.then("it should delegate to the service and return the mapped authorizations");
    assertEquals(200, response.getStatusCode().value());
    assertEquals(List.of(dto), response.getBody());
    verify(activityAuthorizationService).defineDraftAuthorizations(activityId, definitions);
  }
}
