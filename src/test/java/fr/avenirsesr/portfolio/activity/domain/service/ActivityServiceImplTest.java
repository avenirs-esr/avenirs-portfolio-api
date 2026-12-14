package fr.avenirsesr.portfolio.activity.domain.service;

import static fr.avenirsesr.portfolio.common.validation.domain.constraints.FieldMaxLengths.TITLE_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatNoException;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PageInfo;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.User;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.EUserCategory;
import fr.avenirsesr.portfolio.common.error.domain.exception.FieldValidationException;
import fr.avenirsesr.portfolio.common.file.domain.exception.FileNotFoundException;
import fr.avenirsesr.portfolio.common.file.domain.exception.FileTypeNotSupportedException;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.common.file.domain.model.FileContent;
import fr.avenirsesr.portfolio.common.file.domain.model.FileDownload;
import fr.avenirsesr.portfolio.common.file.domain.model.enums.EFileType;
import fr.avenirsesr.portfolio.common.file.domain.port.input.FileResourceService;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import fr.avenirsesr.portfolio.common.group.domain.model.enums.EGroupType;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReferenceData;
import fr.avenirsesr.portfolio.common.institution.domain.model.enums.EInstitutionType;
import fr.avenirsesr.portfolio.common.security.domain.exception.UserNotAuthorizedException;
import fr.avenirsesr.portfolio.common.statistic.domain.model.enums.EStatisticEventType;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.notification.domain.model.notification.ActivityUpdatedNotification;
import fr.avenirsesr.portfolio.notification.domain.model.notification.parameters.ActivityModifiedParameters;
import fr.avenirsesr.portfolio.notification.domain.port.input.NotificationService;
import fr.avenirsesr.portfolio.shared.domain.port.input.LoggedInUserService;
import fr.avenirsesr.portfolio.shared.domain.port.input.StatisticEventEmitter;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityDashboardData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityPresentationData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffLibraryData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityTargetsData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.InactiveStudentData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.TargetResolutionData;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityAssessmentException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityDatesException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityDraftNotFoundException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityNotFoundException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityTargetNotAccessibleException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.ActivityUnpublishedException;
import fr.avenirsesr.portfolio.staff.activity.domain.exception.SubActivityOperationNotAllowedException;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityAssessment;
import fr.avenirsesr.portfolio.staff.activity.domain.model.ActivityDraft;
import fr.avenirsesr.portfolio.staff.activity.domain.model.DraftFileUpload;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityUpdatableField;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityAuthorizationService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityDraftRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityViewRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.StaffActivityOverviewRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.service.ActivityServiceImpl;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.DeclaredActivityService;
import fr.avenirsesr.portfolio.user.domain.exception.UserIsNotStaffException;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.domain.port.output.client.AccessClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.GroupClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.InstitutionClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.StudentAccessScope;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.StudentRepository;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.UserPrincipalRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class ActivityServiceImplTest {

  @Mock private ActivityRepository activityRepository;
  @Mock private ActivityDraftRepository activityDraftRepository;
  @Mock private LoggedInUserService loggedInUserService;
  @Mock private StatisticEventEmitter statisticEventEmitter;
  @Mock private DeclaredActivityService declaredActivityService;
  @Mock private StaffActivityOverviewRepository staffActivityOverviewRepository;
  @Mock private NotificationService notificationService;
  @Mock private FileResourceService fileResourceService;
  @Mock private ActivityViewRepository activityViewRepository;
  @Mock private AccessClient accessClient;
  @Mock private UserPrincipalRepository userPrincipalRepository;
  @Mock private StudentRepository studentRepository;
  @Mock private ActivityAuthorizationService activityAuthorizationService;
  @Mock private InstitutionClient institutionClient;
  @Mock private GroupClient groupClient;

  @InjectMocks private ActivityServiceImpl activityService;

  private static final String EPPN = "logged-in-user@university.com";

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    when(userPrincipalRepository.findEppnByUserId(any())).thenReturn(Optional.of(EPPN));
    when(accessClient.getStudentScope(any())).thenReturn(StudentAccessScope.empty());
  }

  @Nested
  class GivenAnActivityService {

    @BeforeEach
    void setupGiven() {
      BddLogger.given("an activity service");
    }

    @Nested
    class WhenCreatingAnActivity {

      UUID id;
      Staff author;
      List<String> links;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("creating an activity");
        id = UUID.randomUUID();
        author = mock(Staff.class);
        links = List.of("https://example.com");
      }

      @Test
      void thenItShouldReturnActivityAndSaveIt() {
        BddLogger.then("the activity should be created and saved");

        Activity createdActivity =
            activityService.create(
                id,
                author,
                "Test Activity",
                EActivityThematic.EXPERIENCES,
                "This is a test activity",
                "<h3>Objectives</h3><p>Test activity description</p>",
                "2026",
                LocalDate.parse("2026-06-01"),
                LocalDate.parse("2030-06-30"),
                true,
                -1,
                -1,
                links);

        assertNotNull(createdActivity);
        assertEquals(id, createdActivity.getId());
        assertEquals("Test Activity", createdActivity.getTitle());
        assertEquals(EActivityThematic.EXPERIENCES, createdActivity.getThematic());
        assertEquals("This is a test activity", createdActivity.getSummary());
        assertEquals(
            "<h3>Objectives</h3><p>Test activity description</p>",
            createdActivity.getDescription());
        assertEquals("2026", createdActivity.getRecommendedCompletionContexts().get());
        assertEquals(links, createdActivity.getLinks());

        ArgumentCaptor<Activity> captor = ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository).save(captor.capture());
        assertEquals(createdActivity, captor.getValue());
      }

      @Test
      void thenItShouldGrantEveryRightToTheAuthor() {
        BddLogger.then("the author should be granted every right on the activity");

        Activity createdActivity =
            activityService.create(
                id,
                author,
                "Test Activity",
                EActivityThematic.EXPERIENCES,
                "This is a test activity",
                "<h3>Objectives</h3><p>Test activity description</p>",
                "2026",
                null,
                null,
                true,
                -1,
                -1,
                links);

        verify(activityAuthorizationService).grantAllRights(createdActivity.getId(), author);
      }
    }

    @Nested
    class WhenCreatingAnActivityDraft {

      Staff staff;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("creating an activity draft");
        staff = mock(Staff.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityDraftRepository.save(any()))
            .thenAnswer(invocation -> invocation.getArgument(0));
      }

      @Test
      void thenItShouldReturnDraftAndSaveIt() {
        BddLogger.then("the draft should be created and saved");

        ActivityDraft result = activityService.createActivityDraft("Mon brouillon d'activité");

        assertNotNull(result);
        assertEquals("Mon brouillon d'activité", result.getTitle());
        assertEquals(staff, result.getAuthor());

        verify(loggedInUserService).getLoggedInStaff();
        verify(activityDraftRepository).save(result);
      }

      @Test
      void thenItShouldGrantEveryRightToTheLoggedInStaff() {
        BddLogger.then("the logged-in staff should be granted every right on the draft");

        ActivityDraft result = activityService.createActivityDraft("Mon brouillon d'activité");

        verify(activityAuthorizationService).grantAllDraftRights(result.getId(), staff);
      }

      @Test
      void thenItShouldInitializeDefaultValues() {
        BddLogger.then("the draft should be initialized with default values");

        ActivityDraft result =
            activityService.createActivityDraft("Brouillon avec valeurs par défaut");

        assertEquals(-1, result.getTraceAllowedAssociations());
        assertEquals(-1, result.getFeedbackAllowedIterations());
        assertTrue(result.isEnableReflection());
      }

      @Test
      void thenItShouldInitializeNullableFieldsAsEmptyOptionals() {
        BddLogger.then("nullable fields should be empty optionals");

        ActivityDraft result = activityService.createActivityDraft("Brouillon");

        assertTrue(result.getSummary().isEmpty());
        assertTrue(result.getDescription().isEmpty());
        assertTrue(result.getRecommendedCompletionContexts().isEmpty());
        assertTrue(result.getStartDate().isEmpty());
        assertTrue(result.getEndDate().isEmpty());
      }
    }

    @Nested
    class WhenUpdatingAnActivityDraft {

      UUID draftId;
      Staff loggedInStaff;
      ActivityDraft draft;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("updating an activity draft");
        draftId = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
      }

      @Nested
      class AndTheDraftExists {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft exists");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        }

        @Nested
        class AndTheLoggedInStaffCanEditTheDraft {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff holds the edit right");
            when(activityDraftRepository.save(draft)).thenReturn(draft);
          }

          @Test
          void thenItShouldUpdateAllFieldsAndSave() {
            BddLogger.then("all provided fields should be updated and saved");

            List<String> links = List.of("https://example.com", "https://avenirs-esr.fr");
            List<UUID> institutionIds = List.of(UUID.randomUUID());
            List<UUID> groupIds = List.of(UUID.randomUUID(), UUID.randomUUID());
            when(accessClient.staffHasAccess(any(), eq(institutionIds), eq(groupIds)))
                .thenReturn(true);
            ActivityDraft result =
                activityService.updateActivityDraft(
                    draftId,
                    "Nouveau titre",
                    EActivityThematic.EXPERIENCES,
                    "Nouveau summary",
                    "<p>Nouvelle description</p>",
                    "Avant entretien",
                    LocalDate.parse("2026-06-01"),
                    LocalDate.parse("2030-06-30"),
                    5,
                    3,
                    false,
                    links,
                    true,
                    institutionIds,
                    groupIds,
                    null,
                    null);

            verify(draft).setTitle("Nouveau titre");
            verify(draft).setThematic(EActivityThematic.EXPERIENCES);
            verify(draft).setSummary("Nouveau summary");
            verify(draft).setDescription("<p>Nouvelle description</p>");
            verify(draft).setRecommendedCompletionContexts("Avant entretien");
            verify(draft).setStartDate(LocalDate.parse("2026-06-01"));
            verify(draft).setEndDate(LocalDate.parse("2030-06-30"));
            verify(draft).setTraceAllowedAssociations(5);
            verify(draft).setFeedbackAllowedIterations(3);
            verify(draft).setEnableReflection(false);
            verify(draft).setLinks(links);
            verify(draft).setTargetInstitutionIds(institutionIds);
            verify(draft).setTargetGroupIds(groupIds);
            verify(activityDraftRepository).save(draft);
            assertEquals(draft, result);
          }

          @Test
          void thenItShouldNotUpdateFieldsWhenNullIsPassed() {
            BddLogger.then("no field should be updated when null values are passed");

            activityService.updateActivityDraft(
                draftId, null, null, null, null, null, null, null, null, null, null, null, false,
                null, null, null, null);

            verify(draft, never()).setTitle(any());
            verify(draft, never()).setThematic(any());
            verify(draft, never()).setSummary(any());
            verify(draft, never()).setDescription(any());
            verify(draft, never()).setRecommendedCompletionContexts(any());
            verify(draft, never()).setTraceAllowedAssociations(anyInt());
            verify(draft, never()).setFeedbackAllowedIterations(anyInt());
            verify(draft, never()).setEnableReflection(anyBoolean());
            verify(draft, never()).addLinks(anyList());
            verify(draft, never()).setTargetInstitutionIds(any());
            verify(draft, never()).setTargetGroupIds(any());
            verify(draft, never()).setNational(anyBoolean());
            verify(draft, never()).setAssessment(any());
            verify(activityDraftRepository).save(draft);
          }

          @Test
          void thenItShouldUpdateNationalWhenProvided() {
            BddLogger.then("national should be updated when provided");

            activityService.updateActivityDraft(
                draftId, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, true, null);

            verify(draft).setNational(true);
            verify(activityDraftRepository).save(draft);
          }

          @Test
          void thenItShouldUpdateTheAssessmentWhenProvided() {
            BddLogger.then("the assessment should be updated when provided");

            var assessment = new ActivityAssessment(true, 20, null);
            activityService.updateActivityDraft(
                draftId,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                assessment);

            verify(draft).setAssessment(assessment);
            verify(activityDraftRepository).save(draft);
          }

          @Test
          void thenItShouldClearTheAssessmentWhenNothingIsEnabled() {
            BddLogger.then("the assessment should be cleared when nothing is enabled");

            activityService.updateActivityDraft(
                draftId,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new ActivityAssessment(false, null, false));

            verify(draft).setAssessment(null);
            verify(activityDraftRepository).save(draft);
          }

          @Test
          void thenItShouldAcceptEveryAllowedAssessmentCombination() {
            BddLogger.then("comment, grade and validation combinations should be accepted");

            List<ActivityAssessment> allowed =
                List.of(
                    new ActivityAssessment(true, null, null),
                    new ActivityAssessment(true, 20, null),
                    new ActivityAssessment(true, null, true),
                    new ActivityAssessment(null, 20, null),
                    new ActivityAssessment(null, null, true));

            allowed.forEach(
                assessment -> {
                  activityService.updateActivityDraft(
                      draftId,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      assessment);
                  verify(draft).setAssessment(assessment);
                });
          }

          @Test
          void thenItShouldRejectAnAssessmentCombiningAGradeAndAValidation() {
            BddLogger.then("an assessment enabling both a grade and a validation should fail");

            assertThrows(
                ActivityAssessmentException.class,
                () ->
                    activityService.updateActivityDraft(
                        draftId,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        new ActivityAssessment(true, 20, true)));

            verify(draft, never()).setAssessment(any());
            verify(activityDraftRepository, never()).save(draft);
          }

          @Test
          void thenItShouldRejectAnAssessmentGradeOutOfRange() {
            BddLogger.then("an assessment grade outside of the allowed range should fail");

            assertThrows(
                ActivityAssessmentException.class,
                () ->
                    activityService.updateActivityDraft(
                        draftId,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        new ActivityAssessment(null, 21, null)));

            assertThrows(
                ActivityAssessmentException.class,
                () ->
                    activityService.updateActivityDraft(
                        draftId,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        new ActivityAssessment(null, 0, null)));

            verify(activityDraftRepository, never()).save(draft);
          }

          @Test
          void thenItShouldOnlyUpdateProvidedFields() {
            BddLogger.then("only provided fields should be updated");

            activityService.updateActivityDraft(
                draftId,
                "Titre seul",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                null,
                null);

            verify(draft).setTitle("Titre seul");
            verify(draft, never()).setThematic(any());
            verify(draft, never()).setSummary(any());
            verify(draft, never()).setDescription(any());
            verify(draft, never()).setRecommendedCompletionContexts(any());
            verify(draft, never()).setTraceAllowedAssociations(anyInt());
            verify(draft, never()).setFeedbackAllowedIterations(anyInt());
            verify(draft, never()).setEnableReflection(anyBoolean());
            verify(draft, never()).addLinks(anyList());
          }

          @Test
          void thenItShouldClearDatesWhenEnableCompletionPeriodIsFalse() {
            BddLogger.then("startDate and endDate should be cleared");

            activityService.updateActivityDraft(
                draftId, null, null, null, null, null, null, null, null, null, null, null, false,
                null, null, null, null);

            verify(draft).setStartDate(null);
            verify(draft).setEndDate(null);
          }

          @Test
          void thenItShouldIgnoreProvidedDatesWhenEnableCompletionPeriodIsFalse() {
            BddLogger.then("provided dates should be ignored when the period is disabled");

            activityService.updateActivityDraft(
                draftId,
                null,
                null,
                null,
                null,
                null,
                LocalDate.parse("2026-06-01"),
                LocalDate.parse("2030-06-30"),
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                null,
                null);

            verify(draft).setStartDate(null);
            verify(draft).setEndDate(null);
          }

          @Test
          void thenItShouldSetDatesWhenEnableCompletionPeriodIsTrue() {
            BddLogger.then("startDate and endDate should be set");

            activityService.updateActivityDraft(
                draftId,
                null,
                null,
                null,
                null,
                null,
                LocalDate.parse("2026-06-01"),
                LocalDate.parse("2030-06-30"),
                null,
                null,
                null,
                null,
                true,
                null,
                null,
                null,
                null);

            verify(draft).setStartDate(LocalDate.parse("2026-06-01"));
            verify(draft).setEndDate(LocalDate.parse("2030-06-30"));
          }

          @Test
          void thenItShouldLeaveDatesUnchangedWhenEnableCompletionPeriodIsNull() {
            BddLogger.then(
                "dates should be left unchanged when enableCompletionPeriod is not provided");

            activityService.updateActivityDraft(
                draftId,
                "Nouveau titre",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);

            verify(draft, never()).setStartDate(any());
            verify(draft, never()).setEndDate(any());
          }

          @Test
          void thenItShouldThrowActivityDatesExceptionWhenOnlyOneDateIsProvided() {
            BddLogger.then("providing only one of the two dates should be rejected");

            assertThrows(
                ActivityDatesException.class,
                () ->
                    activityService.updateActivityDraft(
                        draftId,
                        null,
                        null,
                        null,
                        null,
                        null,
                        LocalDate.parse("2026-06-01"),
                        null,
                        null,
                        null,
                        null,
                        null,
                        true,
                        null,
                        null,
                        null,
                        null));

            verify(activityDraftRepository, never()).save(any());
          }

          @Test
          void thenItShouldThrowActivityDatesExceptionWhenEnablingWithoutDates() {
            BddLogger.then("enabling the completion period without dates should be rejected");

            assertThrows(
                ActivityDatesException.class,
                () ->
                    activityService.updateActivityDraft(
                        draftId, null, null, null, null, null, null, null, null, null, null, null,
                        true, null, null, null, null));

            verify(activityDraftRepository, never()).save(any());
          }

          @Test
          void thenItShouldThrowFieldValidationExceptionWhenStartDateIsAfterEndDate() {
            BddLogger.then("providing a startDate after the endDate should be rejected");

            assertThrows(
                FieldValidationException.class,
                () ->
                    activityService.updateActivityDraft(
                        draftId,
                        null,
                        null,
                        null,
                        null,
                        null,
                        LocalDate.parse("2026-06-30"),
                        LocalDate.parse("2026-06-01"),
                        null,
                        null,
                        null,
                        null,
                        true,
                        null,
                        null,
                        null,
                        null));

            verify(activityDraftRepository, never()).save(any());
          }

          @Test
          void thenItShouldReturnSavedDraft() {
            BddLogger.then("the saved draft should be returned");

            ActivityDraft savedDraft = mock(ActivityDraft.class);
            when(activityDraftRepository.save(draft)).thenReturn(savedDraft);

            ActivityDraft result =
                activityService.updateActivityDraft(
                    draftId, "Titre", null, null, null, null, null, null, null, null, null, null,
                    false, null, null, null, null);

            assertEquals(savedDraft, result);
          }
        }

        @Nested
        class AndTheLoggedInStaffCannotEditTheDraft {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff does not hold the edit right");
            doThrow(new UserNotAuthorizedException())
                .when(activityAuthorizationService)
                .checkDraftRight(loggedInStaff, draftId, EActivityRight.EDIT);
          }

          @Test
          void thenItShouldThrowUserNotAuthorizedException() {
            BddLogger.then("the service should throw UserNotAuthorizedException");

            assertThrows(
                UserNotAuthorizedException.class,
                () ->
                    activityService.updateActivityDraft(
                        draftId, "Titre", null, null, null, null, null, null, null, null, null,
                        null, false, null, null, null, null));

            verify(activityDraftRepository, never()).save(any());
          }
        }
      }

      @Nested
      class AndTheDraftDoesNotExist {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft does not exist");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowActivityDraftNotFoundException() {
          BddLogger.then("the service should throw ActivityDraftNotFoundException");

          assertThrows(
              ActivityDraftNotFoundException.class,
              () ->
                  activityService.updateActivityDraft(
                      draftId, "Titre", null, null, null, null, null, null, null, null, null, null,
                      false, null, null, null, null));

          verify(activityDraftRepository, never()).save(any());
        }
      }
    }

    @Nested
    class WhenUpdatingActivityDraftTargeting {

      UUID draftId;
      Staff loggedInStaff;
      ActivityDraft draft;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("updating the targeting of an activity draft");
        draftId = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
        when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        when(activityDraftRepository.save(draft)).thenReturn(draft);
      }

      @Nested
      class AndTheTargetedIdsAreOutsideTheStaffPerimeter {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the staff has no access to the targeted institution or group");
          when(accessClient.staffHasAccess(any(), any(), any())).thenReturn(false);
          when(activityRepository.findById(draftId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowWhenTargetingAnInaccessibleInstitution() {
          BddLogger.then(
              "targeting an institution outside the staff's perimeter should be rejected");

          assertThrows(
              ActivityTargetNotAccessibleException.class,
              () ->
                  activityService.updateActivityDraft(
                      draftId,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      false,
                      List.of(UUID.randomUUID()),
                      List.of(),
                      null,
                      null));

          verify(activityDraftRepository, never()).save(any());
        }

        @Test
        void thenItShouldThrowWhenTargetingAnInaccessibleGroup() {
          BddLogger.then("targeting a group outside the staff's perimeter should be rejected");

          assertThrows(
              ActivityTargetNotAccessibleException.class,
              () ->
                  activityService.updateActivityDraft(
                      draftId,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      false,
                      List.of(),
                      List.of(UUID.randomUUID()),
                      null,
                      null));

          verify(activityDraftRepository, never()).save(any());
        }
      }

      @Nested
      class AndNoActivityIsYetPublishedForTheDraft {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("no activity has been published from this draft yet");
          when(activityRepository.findById(draftId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldFreelySetTheProvidedTargeting() {
          BddLogger.then("the provided targeting should be set without restriction");

          List<UUID> institutionIds = List.of(UUID.randomUUID());
          List<UUID> groupIds = List.of();
          when(accessClient.staffHasAccess(any(), eq(institutionIds), eq(groupIds)))
              .thenReturn(true);

          ActivityDraft result =
              activityService.updateActivityDraft(
                  draftId,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  false,
                  institutionIds,
                  groupIds,
                  null,
                  null);

          verify(draft).setTargetInstitutionIds(institutionIds);
          verify(draft).setTargetGroupIds(groupIds);
          assertEquals(draft, result);
        }
      }

      @Nested
      class AndTheActivityIsUnpublished {

        Activity activity;

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity linked to the draft is unpublished");
          activity = mock(Activity.class);
          when(activity.getStatus()).thenReturn(EActivityStatus.UNPUBLISHED);
          when(activity.getTargetInstitutionIds()).thenReturn(List.of(UUID.randomUUID()));
          when(activityRepository.findById(draftId)).thenReturn(Optional.of(activity));
        }

        @Test
        void thenItShouldAllowRemovingAlreadyTargetedIds() {
          BddLogger.then("targets can be freely removed while the activity is unpublished");

          ActivityDraft result =
              activityService.updateActivityDraft(
                  draftId, null, null, null, null, null, null, null, null, null, null, null, false,
                  List.of(), List.of(), null, null);

          verify(draft).setTargetInstitutionIds(List.of());
          assertEquals(draft, result);
        }
      }

      @Nested
      class AndTheActivityIsPublished {

        Activity activity;
        UUID alreadyTargetedInstitutionId;
        UUID alreadyTargetedGroupId;
        UUID newInstitutionId;

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity linked to the draft is published");
          alreadyTargetedInstitutionId = UUID.randomUUID();
          alreadyTargetedGroupId = UUID.randomUUID();
          newInstitutionId = UUID.randomUUID();
          activity = mock(Activity.class);
          when(activity.getStatus()).thenReturn(EActivityStatus.PUBLISHED);
          when(activity.getTargetInstitutionIds())
              .thenReturn(List.of(alreadyTargetedInstitutionId));
          when(activity.getTargetGroupIds()).thenReturn(List.of(alreadyTargetedGroupId));
          when(activityRepository.findById(draftId)).thenReturn(Optional.of(activity));
          when(accessClient.staffHasAccess(any(), any(), any())).thenReturn(true);
        }

        @Test
        void thenItShouldAllowAddingNewTargetsAlongsideExistingOnes() {
          BddLogger.then("adding new targets on top of existing ones should be allowed");

          List<UUID> updatedInstitutionIds =
              List.of(alreadyTargetedInstitutionId, newInstitutionId);

          ActivityDraft result =
              activityService.updateActivityDraft(
                  draftId,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  null,
                  false,
                  updatedInstitutionIds,
                  List.of(alreadyTargetedGroupId),
                  null,
                  null);

          verify(draft).setTargetInstitutionIds(updatedInstitutionIds);
          assertEquals(draft, result);
        }

        @Test
        void thenItShouldNotValidateFieldsLeftUnchanged() {
          BddLogger.then("leaving targeting fields null should not trigger the removal check");

          ActivityDraft result =
              activityService.updateActivityDraft(
                  draftId, null, null, null, null, null, null, null, null, null, null, null, false,
                  null, null, null, null);

          verify(draft, never()).setTargetInstitutionIds(any());
          verify(draft, never()).setTargetGroupIds(any());
          assertEquals(draft, result);
        }
      }
    }

    @Nested
    class WhenDeletingMultipleDraftFiles {
      UUID draftId;
      Staff loggedInStaff;
      ActivityDraft draft;

      UUID idA;
      UUID idB;
      UUID idC;
      File fileA, fileB, fileC;
      List<File> draftFiles;

      private File mockFile(UUID id) {
        File file = mock(File.class);
        lenient().when(file.getId()).thenReturn(id);
        return file;
      }

      private ActivityDraft mockDraft(List<File> files) {
        ActivityDraft draft = mock(ActivityDraft.class);
        lenient().when(draft.getFiles()).thenReturn(files);
        lenient().when(draft.getMainActivityId()).thenReturn(Optional.empty());
        return draft;
      }

      private void noPublishedActivity() {
        when(activityRepository.findById(draftId)).thenReturn(Optional.empty());
      }

      @BeforeEach
      void setupWhen() {
        BddLogger.when("adding a file to an activity draft");
        draftId = UUID.randomUUID();
        idA = UUID.randomUUID();
        idB = UUID.randomUUID();
        idC = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        fileA = mockFile(idA);
        fileB = mockFile(idB);
        fileC = mockFile(idC);
        draftFiles = new ArrayList<>(List.of(fileA, fileB, fileC));
        draft = mockDraft(draftFiles);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
        when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
      }

      @Test
      void shouldDeleteMultipleFilesInSingleSave() {
        noPublishedActivity();
        activityService.deleteDraftFiles(draftId, Set.of(idA, idB));

        verify(fileResourceService).delete(idA);
        verify(fileResourceService).delete(idB);
        verifyNoMoreInteractions(fileResourceService);
      }

      @Test
      void shouldIgnoreUnattachedFileWithoutError() {
        UUID unknown = UUID.randomUUID();

        assertThatNoException()
            .isThrownBy(() -> activityService.deleteDraftFiles(draftId, Set.of(unknown)));
        verifyNoInteractions(fileResourceService);
        verify(activityRepository, never()).findById(any());
      }

      @Test
      void shouldNotDeletePhysicalResourceIfStillUsedByPublishedActivity() {
        Activity published = mock(Activity.class);

        when(published.getFiles()).thenReturn(List.of(fileA));
        when(activityRepository.findById(draftId)).thenReturn(Optional.of(published));

        activityService.deleteDraftFiles(draftId, Set.of(idA, idB));

        verify(fileResourceService, never()).delete(idA);
        verify(fileResourceService).delete(idB);
      }

      @Test
      void shouldHandleMixOfAttachedAndUnattachedFiles() {
        noPublishedActivity();
        UUID unknown = UUID.randomUUID();
        activityService.deleteDraftFiles(draftId, Set.of(idA, unknown));

        verify(fileResourceService).delete(idA);
        verify(fileResourceService, never()).delete(unknown);
      }
    }

    @Nested
    class WhenAddingDraftFiles {

      UUID draftId;
      Staff loggedInStaff;
      ActivityDraft draft;
      FileContent content;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("adding files to an activity draft");
        draftId = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        content = FileContent.ofBytes(new byte[] {1, 2, 3});
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
      }

      @Nested
      class AndTheDraftExists {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft exists");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        }

        @Nested
        class AndTheLoggedInStaffCanEditTheDraft {

          @Test
          void thenItShouldUploadAndLinkAllFilesWhenTypesAreAllowed() {
            BddLogger.then("all files are uploaded and linked to the draft in one call");

            UUID idA = UUID.randomUUID();
            UUID idB = UUID.randomUUID();
            File uploadedA = mock(File.class);
            File uploadedB = mock(File.class);
            when(uploadedA.getId()).thenReturn(idA);
            when(uploadedB.getId()).thenReturn(idB);

            FileContent contentA = FileContent.ofBytes(new byte[] {1, 2, 3});
            FileContent contentB = FileContent.ofBytes(new byte[] {4, 5});
            when(fileResourceService.upload("a.pdf", "application/pdf", 3L, contentA, true))
                .thenReturn(uploadedA);
            when(fileResourceService.upload("b.pdf", "application/pdf", 2L, contentB, true))
                .thenReturn(uploadedB);

            List<File> result =
                activityService.addDraftFiles(
                    draftId,
                    List.of(
                        new DraftFileUpload("a.pdf", "application/pdf", 3L, contentA),
                        new DraftFileUpload("b.pdf", "application/pdf", 2L, contentB)));

            assertThat(result).containsExactly(uploadedA, uploadedB);
            verify(draft, never()).addFile(any());
            verify(activityDraftRepository).save(any(ActivityDraft.class));
          }

          @Test
          void thenItShouldThrowAndUploadNothingWhenAnyTypeIsNotAllowed() {
            BddLogger.then("nothing is uploaded nor linked if one type is unsupported");

            assertThrows(
                FileTypeNotSupportedException.class,
                () ->
                    activityService.addDraftFiles(
                        draftId,
                        List.of(
                            new DraftFileUpload("ok.pdf", "application/pdf", 3L, content),
                            new DraftFileUpload(
                                "video.mp4", EFileType.MP4.getMimeType(), 3L, content))));

            verifyNoInteractions(fileResourceService);
          }
        }

        @Nested
        class AndTheLoggedInStaffCannotEditTheDraft {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff does not hold the edit right");
            doThrow(new UserNotAuthorizedException())
                .when(activityAuthorizationService)
                .checkDraftRight(loggedInStaff, draftId, EActivityRight.EDIT);
          }

          @Test
          void thenItShouldThrowUserNotAuthorizedException() {
            BddLogger.then("the service should throw UserNotAuthorizedException");

            assertThrows(
                UserNotAuthorizedException.class,
                () ->
                    activityService.addDraftFiles(
                        draftId,
                        List.of(
                            new DraftFileUpload("report.pdf", "application/pdf", 3L, content))));

            verifyNoInteractions(fileResourceService);
          }
        }
      }
    }

    @Nested
    class WhenAddingADraftFile {

      UUID draftId;
      Staff loggedInStaff;
      ActivityDraft draft;
      FileContent content;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("adding a file to an activity draft");
        draftId = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        content = FileContent.ofBytes(new byte[] {1, 2, 3});
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
      }

      @Nested
      class AndTheDraftExists {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft exists");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        }

        @Nested
        class AndTheLoggedInStaffCanEditTheDraft {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff holds the edit right");
          }

          @Test
          void thenItShouldUploadAndAddFileWhenTypeIsAllowed() {
            BddLogger.then("the file should be uploaded and added to the draft");

            File uploaded = mock(File.class);
            when(fileResourceService.upload("report.pdf", "application/pdf", 3L, content, true))
                .thenReturn(uploaded);

            File result =
                activityService.addDraftFile(draftId, "report.pdf", "application/pdf", 3L, content);

            assertEquals(uploaded, result);
            verify(draft).addFile(uploaded);
            verify(activityDraftRepository).save(draft);
          }

          @Test
          void thenItShouldThrowFileTypeNotSupportedExceptionWhenTypeIsNotAllowed() {
            BddLogger.then("the service should throw FileTypeNotSupportedException");

            assertThrows(
                FileTypeNotSupportedException.class,
                () ->
                    activityService.addDraftFile(
                        draftId, "video.mp4", EFileType.MP4.getMimeType(), 3L, content));

            verifyNoInteractions(fileResourceService);
            verify(activityDraftRepository, never()).save(any());
          }
        }

        @Nested
        class AndTheLoggedInStaffCannotEditTheDraft {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff does not hold the edit right");
            doThrow(new UserNotAuthorizedException())
                .when(activityAuthorizationService)
                .checkDraftRight(loggedInStaff, draftId, EActivityRight.EDIT);
          }

          @Test
          void thenItShouldThrowUserNotAuthorizedException() {
            BddLogger.then("the service should throw UserNotAuthorizedException");

            assertThrows(
                UserNotAuthorizedException.class,
                () ->
                    activityService.addDraftFile(
                        draftId, "report.pdf", "application/pdf", 3L, content));

            verifyNoInteractions(fileResourceService);
            verify(activityDraftRepository, never()).save(any());
          }
        }
      }

      @Nested
      class AndTheDraftDoesNotExist {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft does not exist");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowActivityDraftNotFoundException() {
          BddLogger.then("the service should throw ActivityDraftNotFoundException");

          assertThrows(
              ActivityDraftNotFoundException.class,
              () ->
                  activityService.addDraftFile(
                      draftId, "report.pdf", "application/pdf", 3L, content));

          verifyNoInteractions(fileResourceService);
          verify(activityDraftRepository, never()).save(any());
        }
      }
    }

    @Nested
    class WhenPublishingAnActivityDraft {

      UUID draftId;
      Staff loggedInStaff;
      ActivityDraft draft;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("publishing an activity draft");
        draftId = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
      }

      @Nested
      class AndTheDraftExists {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft exists");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        }

        @Nested
        class AndTheLoggedInStaffCanPublish {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff holds the publish right");
          }

          @Nested
          class AndTheThematicIsPresent {

            @BeforeEach
            void setupAnd() {
              BddLogger.and("the thematic is present");
              mockPublishableDraft(
                  draft,
                  draftId,
                  loggedInStaff,
                  List.of("https://example.com"),
                  EActivityThematic.EXPERIENCES);
              when(activityRepository.save(any()))
                  .thenAnswer(invocation -> invocation.getArgument(0));
            }

            @Test
            void thenItShouldCreateActivityFromDraftAndSaveIt() {
              BddLogger.then("an activity should be created from the draft and saved");

              Activity result = activityService.publish(draftId);

              assertNotNull(result);
              assertEquals(draftId, result.getId());
              assertEquals("Mon activité", result.getTitle());
              assertEquals(EActivityThematic.EXPERIENCES, result.getThematic());
              assertEquals("Un résumé", result.getSummary());
              assertEquals(List.of("https://example.com"), result.getLinks());

              verify(activityRepository).save(any(Activity.class));
              verify(activityDraftRepository).removeFromDatabase(draft);
              verify(statisticEventEmitter)
                  .emit(
                      eq(EStatisticEventType.ACTIVITY_PUBLISHED),
                      any(),
                      eq(EUserCategory.STAFF),
                      eq("ACTIVITY"),
                      eq(draftId));
            }

            @Test
            void thenItShouldPublishTheNationalFlagOfTheDraft() {
              BddLogger.then("the published activity should keep the national flag");
              when(draft.isNational()).thenReturn(true);

              Activity result = activityService.publish(draftId);

              assertTrue(result.isNational());
            }

            @Test
            void thenItShouldApplyTheDraftAuthorizationsToTheActivity() {
              BddLogger.then("the draft authorizations should become the activity ones");

              Activity result = activityService.publish(draftId);

              verify(activityAuthorizationService)
                  .applyDraftAuthorizationsToActivity(result.getId());
            }

            @Test
            void thenItShouldRemoveDraftAfterPublishing() {
              BddLogger.then("the draft should be removed after publishing");

              activityService.publish(draftId);

              InOrder inOrder = inOrder(activityRepository, activityDraftRepository);
              inOrder.verify(activityRepository).save(any(Activity.class));
              inOrder.verify(activityDraftRepository).removeFromDatabase(draft);
            }

            @Test
            void thenItShouldMapOptionalFieldsAsEmptyOptionalsWhenNotPresent() {
              BddLogger.then("optional fields should be empty when absent from draft");

              when(draft.getRecommendedCompletionContexts()).thenReturn(Optional.empty());

              when(draft.getStartDate()).thenReturn(Optional.empty());
              when(draft.getEndDate()).thenReturn(Optional.empty());

              Activity result = activityService.publish(draftId);

              assertNotNull(result);
              assertTrue(result.getRecommendedCompletionContexts().isEmpty());
              assertTrue(result.getStartDate().isEmpty());
              assertTrue(result.getEndDate().isEmpty());
            }

            @Test
            void thenItShouldPreserveAllDraftFields() {
              BddLogger.then("all draft fields should be preserved");

              List<String> links = List.of("https://example.com", "https://avenirs-esr.fr");
              when(draft.getTitle()).thenReturn("Titre complet");
              when(draft.getThematic()).thenReturn(Optional.of(EActivityThematic.SELF_KNOWLEDGE));
              when(draft.getSummary()).thenReturn(Optional.of("Résumé complet"));
              when(draft.getDescription()).thenReturn(Optional.of("<p>Description complète</p>"));
              when(draft.getRecommendedCompletionContexts())
                  .thenReturn(Optional.of("Avant entretien"));
              when(draft.getStartDate()).thenReturn(Optional.of(LocalDate.parse("2026-06-01")));
              when(draft.getEndDate()).thenReturn(Optional.of(LocalDate.parse("2030-06-30")));
              when(draft.isEnableReflection()).thenReturn(false);
              when(draft.getTraceAllowedAssociations()).thenReturn(3);
              when(draft.getFeedbackAllowedIterations()).thenReturn(5);
              when(draft.getLinks()).thenReturn(links);

              Activity result = activityService.publish(draftId);

              assertEquals(draftId, result.getId());
              assertEquals("Titre complet", result.getTitle());
              assertEquals(EActivityThematic.SELF_KNOWLEDGE, result.getThematic());
              assertEquals("Résumé complet", result.getSummary());
              assertEquals("<p>Description complète</p>", result.getDescription());
              assertEquals("Avant entretien", result.getRecommendedCompletionContexts().get());
              assertEquals(LocalDate.parse("2026-06-01"), result.getStartDate().get());
              assertEquals(LocalDate.parse("2030-06-30"), result.getEndDate().get());
              assertFalse(result.isEnableReflection());
              assertEquals(3, result.getTraceAllowedAssociations());
              assertEquals(5, result.getFeedbackAllowedIterations());
              assertEquals(links, result.getLinks());
            }

            @Test
            void thenItShouldThrowFieldValidationExceptionWhenSummaryIsEmpty() {
              BddLogger.then("the service should throw FieldValidationException");

              when(draft.getSummary()).thenReturn(Optional.empty());

              assertThrows(FieldValidationException.class, () -> activityService.publish(draftId));

              verify(activityRepository, never()).save(any());
              verify(activityDraftRepository, never()).removeFromDatabase(any());
            }

            @Test
            void thenItShouldThrowFieldValidationExceptionWhenDescriptionIsEmpty() {
              BddLogger.then("the service should throw FieldValidationException");

              when(draft.getDescription()).thenReturn(Optional.empty());

              assertThrows(FieldValidationException.class, () -> activityService.publish(draftId));

              verify(activityRepository, never()).save(any());
              verify(activityDraftRepository, never()).removeFromDatabase(any());
            }

            @Test
            void thenItShouldThrowActivityAssessmentExceptionWhenTheAssessmentIsInvalid() {
              BddLogger.then("the service should throw ActivityAssessmentException");

              when(draft.getAssessment())
                  .thenReturn(Optional.of(new ActivityAssessment(true, 20, true)));

              assertThrows(
                  ActivityAssessmentException.class, () -> activityService.publish(draftId));

              verify(activityRepository, never()).save(any());
              verify(activityDraftRepository, never()).removeFromDatabase(any());
            }

            @Test
            void thenItShouldCarryTheDraftAssessmentToThePublishedActivity() {
              BddLogger.then("the published activity should carry the draft assessment");

              var assessment = new ActivityAssessment(true, null, true);
              when(draft.getAssessment()).thenReturn(Optional.of(assessment));

              Activity result = activityService.publish(draftId);

              assertEquals(assessment, result.getAssessment().orElseThrow());
            }
          }

          @Nested
          class AndTheThematicIsEmpty {

            @BeforeEach
            void setupAnd() {
              BddLogger.and("the thematic is empty");
              mockPublishableDraft(
                  draft, draftId, loggedInStaff, List.of("https://example.com"), null);
              when(activityRepository.save(any()))
                  .thenAnswer(invocation -> invocation.getArgument(0));
            }

            @Test
            void thenItShouldThrowFieldValidationExceptionWhenThematicIsEmpty() {
              BddLogger.then("the service should throw FieldValidationException");

              assertThrows(FieldValidationException.class, () -> activityService.publish(draftId));

              verify(activityRepository, never()).save(any());
              verify(activityDraftRepository, never()).removeFromDatabase(any());
            }
          }
        }

        @Nested
        class AndTheLoggedInStaffCannotPublish {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff does not hold the publish right");
            doThrow(new UserNotAuthorizedException())
                .when(activityAuthorizationService)
                .checkDraftRight(loggedInStaff, draftId, EActivityRight.PUBLISH);
          }

          @Test
          void thenItShouldThrowUserNotAuthorizedException() {
            BddLogger.then("the service should throw UserNotAuthorizedException");

            assertThrows(UserNotAuthorizedException.class, () -> activityService.publish(draftId));

            verify(activityRepository, never()).save(any());
            verify(activityDraftRepository, never()).removeFromDatabase(any());
          }
        }
      }

      @Nested
      class AndTheDraftDoesNotExist {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft does not exist");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowActivityDraftNotFoundException() {
          BddLogger.then("the service should throw ActivityDraftNotFoundException");

          assertThrows(
              ActivityDraftNotFoundException.class, () -> activityService.publish(draftId));

          verify(activityRepository, never()).save(any());
          verify(activityDraftRepository, never()).removeFromDatabase(any());
        }
      }
    }

    @Nested
    class WhenPublishingADraftThatSharesIdWithAnExistingActivity {

      UUID activityId;
      Staff staff;
      ActivityDraft draft;
      Activity existingActivity;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("publishing a draft that shares its id with an existing activity");

        activityId = UUID.randomUUID();
        staff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        existingActivity = mock(Activity.class);

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(draft));
        when(draft.getAuthor()).thenReturn(staff);
        when(draft.getSummary()).thenReturn(Optional.of("Nouveau résumé"));
        when(draft.getTitle()).thenReturn("Nouveau titre");
        when(draft.getThematic()).thenReturn(Optional.of(EActivityThematic.EXPERIENCES));
        when(draft.getDescription()).thenReturn(Optional.of("Nouvelle description"));
        when(draft.getRecommendedCompletionContexts()).thenReturn(Optional.of("Nouvelle période"));
        when(draft.getStartDate()).thenReturn(Optional.of(LocalDate.parse("2026-06-01")));
        when(draft.getEndDate()).thenReturn(Optional.of(LocalDate.parse("2030-06-30")));
        when(draft.getBanner()).thenReturn(Optional.empty());
        when(draft.getLinks()).thenReturn(List.of("https://example.com"));
        when(draft.isEnableReflection()).thenReturn(false);
        when(draft.getTraceAllowedAssociations()).thenReturn(3);
        when(draft.getFeedbackAllowedIterations()).thenReturn(5);

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(existingActivity));
        when(activityRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(existingActivity.getId()).thenReturn(activityId);
      }

      @Nested
      class AndTheActivityHasNoEnrolledStudents {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity has no enrolled students");
          when(declaredActivityService.getEnrolledStudents(existingActivity)).thenReturn(List.of());
        }

        @Test
        void thenItShouldNotSendAnyNotification() {
          BddLogger.then("no notification should be sent since there is no student to notify");

          activityService.publish(activityId);

          verifyNoInteractions(notificationService);
        }

        @Test
        void thenItShouldUpdateExistingActivityInsteadOfCreatingANewOne() {
          BddLogger.then("the existing activity should be reused and updated, not recreated");

          Activity result = activityService.publish(activityId);

          assertSame(existingActivity, result);
          verify(existingActivity).setTitle("Nouveau titre");
          verify(existingActivity).setThematic(EActivityThematic.EXPERIENCES);
          verify(existingActivity).setDescription("Nouvelle description");
          verify(existingActivity).setSummary("Nouveau résumé");
          verify(existingActivity).setRecommendedCompletionContexts("Nouvelle période");
          verify(existingActivity).setStartDate(LocalDate.parse("2026-06-01"));
          verify(existingActivity).setEndDate(LocalDate.parse("2030-06-30"));
          verify(existingActivity, never()).setBanner(any());
          verify(existingActivity).setLinks(List.of("https://example.com"));
          verify(existingActivity).setStatus(EActivityStatus.PUBLISHED);
          verify(activityRepository).save(existingActivity);
          verify(activityDraftRepository).removeFromDatabase(draft);
        }

        @Test
        void thenItShouldUpdateNotEditableFieldsOfExistingActivity() {
          BddLogger.then(
              "enableReflection, traceAllowedAssociations and feedbackAllowedIterations should be"
                  + " updated when no student is enrolled");

          activityService.publish(activityId);

          verify(existingActivity).setEnableReflection(false);
          verify(existingActivity).setTraceAllowedAssociations(3);
          verify(existingActivity).setFeedbackAllowedIterations(5);
        }

        @Test
        void thenItShouldRepublishAnUnpublishedActivity() {
          BddLogger.then("the existing activity should be republished through its draft");

          activityService.publish(activityId);

          verify(existingActivity).setStatus(EActivityStatus.PUBLISHED);
          verifyNoInteractions(statisticEventEmitter);
        }

        @Test
        void thenItShouldDeleteTheDeclaredActivitiesOfARemovedSubActivityBeforeIt() {
          BddLogger.and("a published sub-activity was removed from the draft");
          Activity removedSubActivity = mock(Activity.class);
          when(activityRepository.findAllSubActivitiesOf(activityId))
              .thenReturn(List.of(removedSubActivity));

          BddLogger.then("the declared activities of the sub-activity should be deleted first");

          activityService.publish(activityId);

          InOrder inOrder = inOrder(declaredActivityService, activityRepository);
          inOrder
              .verify(declaredActivityService)
              .deleteAllOfSubActivities(List.of(removedSubActivity));
          inOrder.verify(activityRepository).removeAllFromDatabase(List.of(removedSubActivity));
        }
      }

      @Nested
      class AndTheActivityHasEnrolledStudents {

        Student student1;
        Student student2;
        User user1;
        User user2;
        DeclaredActivity declaredActivity1;
        DeclaredActivity declaredActivity2;

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity has enrolled students");
          student1 = mock(Student.class);
          student2 = mock(Student.class);
          user1 = mock(User.class);
          user2 = mock(User.class);
          declaredActivity1 = mock(DeclaredActivity.class);
          declaredActivity2 = mock(DeclaredActivity.class);
          lenient().when(student1.getUser()).thenReturn(user1);
          lenient().when(student2.getUser()).thenReturn(user2);
          lenient().when(declaredActivity1.getStudent()).thenReturn(student1);
          lenient().when(declaredActivity2.getStudent()).thenReturn(student2);
          lenient().when(declaredActivity1.getActivity()).thenReturn(existingActivity);
          lenient().when(declaredActivity2.getActivity()).thenReturn(existingActivity);
          when(declaredActivityService.getEnrolledStudents(existingActivity))
              .thenReturn(List.of(declaredActivity1, declaredActivity2));
        }

        @Test
        void thenItShouldUpdateEditableFieldsOfExistingActivity() {
          BddLogger.then("only the fields editable while students are enrolled should be updated");

          Activity result = activityService.publish(activityId);

          assertSame(existingActivity, result);
          verify(existingActivity).setTitle("Nouveau titre");
          verify(existingActivity).setThematic(EActivityThematic.EXPERIENCES);
          verify(existingActivity).setDescription("Nouvelle description");
          verify(existingActivity).setSummary("Nouveau résumé");
          verify(existingActivity).setRecommendedCompletionContexts("Nouvelle période");
          verify(existingActivity).setStartDate(LocalDate.parse("2026-06-01"));
          verify(existingActivity).setEndDate(LocalDate.parse("2030-06-30"));
          verify(existingActivity, never()).setBanner(any());
          verify(existingActivity).setLinks(List.of("https://example.com"));
          verify(existingActivity).setStatus(EActivityStatus.PUBLISHED);
          verify(activityRepository).save(existingActivity);
          verify(activityDraftRepository).removeFromDatabase(draft);
        }

        @Test
        void thenItShouldNotOverwriteNotEditableFieldsOfExistingActivity() {
          BddLogger.then(
              "enableReflection, traceAllowedAssociations and feedbackAllowedIterations should not"
                  + " be touched when students are enrolled");

          activityService.publish(activityId);

          verify(existingActivity, never()).setEnableReflection(anyBoolean());
          verify(existingActivity, never()).setTraceAllowedAssociations(anyInt());
          verify(existingActivity, never()).setFeedbackAllowedIterations(anyInt());
        }

        @Test
        @SuppressWarnings("unchecked")
        void thenItShouldNotifyEachEnrolledStudentAboutTheUpdatedFields() {
          BddLogger.then("each enrolled student should be notified about the updated fields");

          activityService.publish(activityId);

          ArgumentCaptor<List<ActivityUpdatedNotification>> captor =
              ArgumentCaptor.forClass(List.class);
          verify(notificationService).notifyAll(captor.capture());
          List<ActivityUpdatedNotification> notifications = captor.getValue();

          assertEquals(2, notifications.size());
          assertEquals(user1, notifications.get(0).build().getUser());
          assertEquals(user2, notifications.get(1).build().getUser());

          List<EActivityUpdatableField> expectedUpdatedFields =
              List.of(
                  EActivityUpdatableField.ACTIVITY_TITLE,
                  EActivityUpdatableField.SUMMARY,
                  EActivityUpdatableField.DESCRIPTION,
                  EActivityUpdatableField.RECOMMENDED_COMPLETION_CONTEXTS,
                  EActivityUpdatableField.THEMATIC,
                  EActivityUpdatableField.FILES_AND_LINKS);
          ActivityModifiedParameters parameters =
              (ActivityModifiedParameters) notifications.getFirst().build().getParameters();
          assertEquals(expectedUpdatedFields, parameters.updatedFields());
        }

        @Nested
        class AndNoTrackedFieldActuallyChanged {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("none of the notifiable fields differ from the draft");
            when(existingActivity.getTitle()).thenReturn("Nouveau titre");
            when(existingActivity.getSummary()).thenReturn("Nouveau résumé");
            when(existingActivity.getDescription()).thenReturn("Nouvelle description");
            when(existingActivity.getRecommendedCompletionContexts())
                .thenReturn(Optional.of("Nouvelle période"));
            when(existingActivity.getThematic()).thenReturn(EActivityThematic.EXPERIENCES);
            when(existingActivity.getBanner()).thenReturn(Optional.empty());
            when(existingActivity.getLinks()).thenReturn(List.of("https://example.com"));
          }

          @Test
          void thenItShouldNotSendAnyNotification() {
            BddLogger.then("no notification should be sent since nothing actually changed");

            activityService.publish(activityId);

            verifyNoInteractions(notificationService);
          }
        }
      }
    }

    @Nested
    class WhenUnpublishingAnActivity {

      UUID activityId;
      Staff loggedInStaff;
      Activity activity;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("unpublishing an activity");
        activityId = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        activity = mock(Activity.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
      }

      @Nested
      class AndActivityExists {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity exists");
          when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        }

        @Nested
        class AndTheLoggedInStaffCanPublish {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff holds the publish right");
            when(activityRepository.save(activity)).thenReturn(activity);
          }

          @Test
          void thenItShouldSetStatusToUnpublished() {
            BddLogger.then("the activity status should be set to UNPUBLISHED");

            activityService.unpublish(activityId);

            verify(activity).setStatus(EActivityStatus.UNPUBLISHED);
          }

          @Test
          void thenItShouldSaveActivity() {
            BddLogger.then("the activity should be saved");

            activityService.unpublish(activityId);

            verify(activityRepository).save(activity);
          }

          @Test
          void thenItShouldReturnSavedActivity() {
            BddLogger.then("the saved activity should be returned");

            Activity result = activityService.unpublish(activityId);

            assertEquals(activity, result);
          }
        }

        @Nested
        class AndTheLoggedInStaffCannotPublish {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff does not hold the publish right");
            doThrow(new UserNotAuthorizedException())
                .when(activityAuthorizationService)
                .checkRight(loggedInStaff, activityId, EActivityRight.PUBLISH);
          }

          @Test
          void thenItShouldThrowUserNotAuthorizedException() {
            BddLogger.then("the service should throw UserNotAuthorizedException");

            assertThrows(
                UserNotAuthorizedException.class, () -> activityService.unpublish(activityId));

            verify(activity, never()).setStatus(any());
            verify(activityRepository, never()).save(any());
          }
        }

        @Nested
        class AndTheActivityIsAlreadyUnpublished {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the activity is already unpublished");
            when(activity.getStatus()).thenReturn(EActivityStatus.UNPUBLISHED);
          }

          @Test
          void thenItShouldThrowActivityUnpublishedException() {
            BddLogger.then("the service should throw ActivityUnpublishedException");

            assertThrows(
                ActivityUnpublishedException.class, () -> activityService.unpublish(activityId));

            verify(activity, never()).setStatus(any());
            verify(activityRepository, never()).save(any());
          }
        }
      }

      @Nested
      class AndActivityDoesNotExist {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity does not exist");
          when(activityRepository.findById(activityId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowActivityNotFoundException() {
          BddLogger.then("the service should throw ActivityNotFoundException");

          assertThrows(
              ActivityNotFoundException.class, () -> activityService.unpublish(activityId));

          verify(activityRepository, never()).save(any());
        }
      }
    }

    @Nested
    class WhenDeletingAnActivityDraft {

      UUID draftId;
      ActivityDraft draft;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("deleting an activity draft");
        draftId = UUID.randomUUID();
        draft = mock(ActivityDraft.class);
      }

      @Nested
      class AndTheDraftExists {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft exists");
          when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        }

        @Nested
        class AndTheLoggedInStaffCanEditTheDraft {

          Staff staff;

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff holds the edit right on the draft");
            staff = mock(Staff.class);
            when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
          }

          @Test
          void thenItShouldBeDeleted() {
            BddLogger.then("the draft should be deleted");

            activityService.deleteDraft(draftId);

            verify(activityDraftRepository).removeFromDatabase(draft);
          }

          @Test
          void thenItShouldDeleteOnlyTheDraftAuthorizations() {
            BddLogger.then("the draft authorizations should go, the activity ones should stay");

            activityService.deleteDraft(draftId);

            verify(activityAuthorizationService).deleteAllOfDraft(draftId);
            verify(activityAuthorizationService, never()).deleteAllOfActivity(any());
          }
        }

        @Nested
        class AndTheLoggedInStaffCannotEditTheDraft {

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the logged-in staff does not hold the edit right on the draft");
            Staff staff = mock(Staff.class);
            when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
            doThrow(new UserNotAuthorizedException())
                .when(activityAuthorizationService)
                .checkDraftRight(staff, draftId, EActivityRight.EDIT);
          }

          @Test
          void thenItShouldThrowUserNotAuthorizedException() {
            BddLogger.then("the service should throw UserNotAuthorizedException");

            assertThrows(
                UserNotAuthorizedException.class, () -> activityService.deleteDraft(draftId));

            verify(activityDraftRepository, never()).removeFromDatabase(any());
          }
        }
      }

      @Nested
      class AndTheDraftDoesNotExist {

        UUID unknownId;

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the draft does not exist");
          unknownId = UUID.randomUUID();
          when(activityDraftRepository.findById(unknownId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowActivityDraftNotFoundException() {
          BddLogger.then("the service should throw ActivityDraftNotFoundException");

          assertThrows(
              ActivityDraftNotFoundException.class, () -> activityService.deleteDraft(unknownId));

          verify(activityDraftRepository, never()).removeFromDatabase(any());
        }
      }
    }

    @Nested
    class WhenDeletingAnActivityDefinitively {

      UUID activityId;
      Activity activity;
      File banner;
      File activityFile;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("deleting an activity definitively");
        activityId = UUID.randomUUID();
        banner = mock(File.class);
        activityFile = mock(File.class);
        activity = mock(Activity.class);
        when(banner.getId()).thenReturn(UUID.randomUUID());
        when(activityFile.getId()).thenReturn(UUID.randomUUID());
        when(activity.getBanner()).thenReturn(Optional.of(banner));
        when(activity.getFiles()).thenReturn(List.of(activityFile));
      }

      @Nested
      class AndTheActivityExists {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity exists");
          when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        }

        @Test
        void thenItShouldCascadeOnEveryLinkedElement() {
          BddLogger.and("the activity has no draft");
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.empty());

          BddLogger.then(
              "the declared activities, the views, the activity and its files should be deleted");

          activityService.deleteActivityDefinitively(activityId);

          InOrder inOrder =
              inOrder(
                  declaredActivityService,
                  activityViewRepository,
                  activityRepository,
                  fileResourceService);
          inOrder.verify(declaredActivityService).deleteAllOfActivity(activity);
          inOrder.verify(activityViewRepository).deleteAllByActivityId(activityId);
          inOrder.verify(activityRepository).removeFromDatabase(activity);
          inOrder.verify(fileResourceService).delete(banner.getId());

          verify(fileResourceService).delete(activityFile.getId());
          verify(activityDraftRepository, never()).removeFromDatabase(any());
          verify(activityAuthorizationService).deleteAllOfActivity(activityId);
          verify(activityAuthorizationService).deleteAllOfDraft(activityId);
        }

        @Test
        void thenItShouldAlsoDeleteTheDraftAndEachSharedFileOnlyOnce() {
          BddLogger.and("the activity has a draft sharing its banner and one of its files");
          File draftFile = mock(File.class);
          when(draftFile.getId()).thenReturn(UUID.randomUUID());
          ActivityDraft draft = mock(ActivityDraft.class);
          when(draft.getBanner()).thenReturn(Optional.of(banner));
          when(draft.getFiles()).thenReturn(List.of(activityFile, draftFile));
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(draft));

          BddLogger.then("the draft should be deleted and each file deleted once");

          activityService.deleteActivityDefinitively(activityId);

          verify(activityDraftRepository).removeFromDatabase(draft);
          verify(fileResourceService).delete(banner.getId());
          verify(fileResourceService).delete(activityFile.getId());
          verify(fileResourceService).delete(draftFile.getId());
        }

        @Test
        void thenItShouldDeleteTheDeclaredActivitiesOfItsSubActivitiesBeforeThem() {
          BddLogger.and("the activity has a sub-activity and no draft");
          Activity subActivity = mock(Activity.class);
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.empty());
          when(activityRepository.findAllSubActivitiesOf(activityId))
              .thenReturn(List.of(subActivity));

          BddLogger.then("the declared activities of the sub-activity should be deleted first");

          activityService.deleteActivityDefinitively(activityId);

          InOrder inOrder = inOrder(declaredActivityService, activityRepository);
          inOrder.verify(declaredActivityService).deleteAllOfSubActivities(List.of(subActivity));
          inOrder.verify(activityRepository).removeAllFromDatabase(List.of(subActivity));
        }
      }

      @Nested
      class AndTheActivityDoesNotExist {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity does not exist");
          when(activityRepository.findById(activityId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowActivityNotFoundException() {
          BddLogger.then("the service should throw ActivityNotFoundException");

          assertThrows(
              ActivityNotFoundException.class,
              () -> activityService.deleteActivityDefinitively(activityId));

          verify(declaredActivityService, never()).deleteAllOfActivity(any());
          verify(declaredActivityService, never()).deleteAllOfSubActivities(any());
          verify(activityRepository, never()).removeFromDatabase(any());
        }
      }
    }

    @Nested
    class WhenGettingActivityNavigation {

      Staff author;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting activity navigation");
        author = mock(Staff.class);
      }

      @Test
      void thenItShouldGroupPublishedActivitiesByThematic() {
        BddLogger.then("published activities should be grouped by thematic");

        Activity a1 = createPublishedActivity("A1", EActivityThematic.EXPERIENCES);
        Activity a2 = createPublishedActivity("A2", EActivityThematic.EXPERIENCES);
        Activity a3 = createPublishedActivity("A3", EActivityThematic.RESUMES);

        when(activityRepository.findAll()).thenReturn(List.of(a1, a2, a3));

        Map<EActivityThematic, List<Activity>> result = activityService.getActivityNavigation();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(2, result.get(EActivityThematic.EXPERIENCES).size());
        assertEquals(a3, result.get(EActivityThematic.RESUMES).getFirst());

        verify(activityRepository).findAll();
        verifyNoMoreInteractions(activityRepository);
      }

      @Test
      void thenItShouldExcludeUnpublishedActivities() {
        BddLogger.then("unpublished activities should be excluded");

        Activity published = createPublishedActivity("Published", EActivityThematic.EXPERIENCES);
        Activity unpublished =
            Activity.toDomain(
                UUID.randomUUID(),
                author,
                "Unpublished",
                EActivityThematic.EXPERIENCES,
                "Summary",
                EActivityStatus.UNPUBLISHED,
                "Description",
                "2026",
                null,
                null,
                true,
                -1,
                -1,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                false,
                null,
                Instant.now(),
                Instant.now());

        when(activityRepository.findAll()).thenReturn(List.of(published, unpublished));

        Map<EActivityThematic, List<Activity>> result = activityService.getActivityNavigation();

        assertEquals(1, result.get(EActivityThematic.EXPERIENCES).size());
        assertTrue(result.get(EActivityThematic.EXPERIENCES).contains(published));
        assertFalse(result.get(EActivityThematic.EXPERIENCES).contains(unpublished));
      }

      @Test
      void thenItShouldNotIncludeThematicsThatAreNotPresent() {
        BddLogger.then("the result should not include absent thematics");

        Activity activity = createPublishedActivity("A1", EActivityThematic.RESUMES);
        when(activityRepository.findAll()).thenReturn(List.of(activity));

        Map<EActivityThematic, List<Activity>> result = activityService.getActivityNavigation();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertTrue(result.containsKey(EActivityThematic.RESUMES));
        assertFalse(result.containsKey(EActivityThematic.EXPERIENCES));
        assertFalse(result.containsKey(EActivityThematic.SELF_KNOWLEDGE));
      }

      @Test
      void thenItShouldReturnEmptyMapWhenNoActivitiesExist() {
        BddLogger.then("an empty map should be returned");

        when(activityRepository.findAll()).thenReturn(List.of());

        Map<EActivityThematic, List<Activity>> result = activityService.getActivityNavigation();

        assertNotNull(result);
        assertTrue(result.isEmpty());
      }

      private Activity createPublishedActivity(String title, EActivityThematic thematic) {
        return Activity.create(
            UUID.randomUUID(),
            author,
            title,
            thematic,
            "Summary",
            "Description",
            "2026",
            null,
            null,
            true,
            -1,
            -1,
            null,
            List.of(),
            List.of(),
            List.of(),
            List.of());
      }
    }

    @Nested
    class WhenGettingActivitiesWithFeedbacks {

      PageCriteria pageCriteria;
      Staff staff;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting activities with feedbacks");
        pageCriteria = mock(PageCriteria.class);
        staff = mock(Staff.class);

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(staff.getId()).thenReturn(UUID.randomUUID());
      }

      @Test
      void thenItShouldReturnActivitiesWithFeedbacks() {
        BddLogger.then("activities with feedbacks should be returned");

        Activity activity = mock(Activity.class);
        PageInfo pageInfo = new PageInfo(0, 10, 1);
        PagedResult<Activity> expected = new PagedResult<>(List.of(activity), pageInfo);

        when(activityRepository.findWithFeedbacks(
                eq(staff.getId()), eq(pageCriteria), any(EFeedbackStatus[].class)))
            .thenReturn(expected);

        var result = activityService.getActivitiesWithFeedbacks(List.of(), pageCriteria);

        assertEquals(expected, result);
        assertEquals(1, result.content().size());
        assertEquals(activity, result.content().getFirst());

        verify(loggedInUserService).getLoggedInStaff();
        verify(activityRepository)
            .findWithFeedbacks(eq(staff.getId()), eq(pageCriteria), any(EFeedbackStatus[].class));
      }

      @Test
      void thenItShouldForwardStatusesToRepository() {
        BddLogger.then("feedback statuses should be forwarded to the repository");

        EFeedbackStatus status = EFeedbackStatus.values()[0];
        PageInfo pageInfo = new PageInfo(0, 10, 0);

        when(activityRepository.findWithFeedbacks(
                eq(staff.getId()), eq(pageCriteria), any(EFeedbackStatus[].class)))
            .thenReturn(new PagedResult<>(List.of(), pageInfo));

        activityService.getActivitiesWithFeedbacks(List.of(status), pageCriteria);

        ArgumentCaptor<EFeedbackStatus[]> captor = ArgumentCaptor.forClass(EFeedbackStatus[].class);

        verify(activityRepository)
            .findWithFeedbacks(eq(staff.getId()), eq(pageCriteria), captor.capture());

        assertArrayEquals(new EFeedbackStatus[] {status}, captor.getValue());
      }

      @Test
      void thenItShouldUseEmptyStatusesWhenStatusesAreEmpty() {
        BddLogger.then("no status filter should be forwarded when statuses are empty");

        PageInfo pageInfo = new PageInfo(0, 10, 0);

        when(activityRepository.findWithFeedbacks(staff.getId(), pageCriteria))
            .thenReturn(new PagedResult<>(List.of(), pageInfo));

        activityService.getActivitiesWithFeedbacks(null, pageCriteria);

        verify(activityRepository).findWithFeedbacks(staff.getId(), pageCriteria);
      }
    }

    @Nested
    class WhenGettingDeclaredActivitiesToAssess {

      PageCriteria pageCriteria;
      Staff staff;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting the declared activities to assess");
        pageCriteria = mock(PageCriteria.class);
        staff = mock(Staff.class);
      }

      @Test
      void thenItShouldReturnTheSubmittedDeclaredActivitiesWithTheirStatus() {
        BddLogger.then("the submitted declared activities should be returned with their status");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityAuthorizationService.hasLoggedInStaffAuthorizationOnAnyActivity(
                EActivityRight.EVALUATION))
            .thenReturn(true);

        DeclaredActivity declaredActivity = mock(DeclaredActivity.class);
        PageInfo pageInfo = new PageInfo(0, 10, 1);
        when(declaredActivityService.getDeclaredActivitiesToAssessBy(
                staff,
                List.of(EActivityAssessmentStatus.NEW),
                List.of(EActivityAssessmentType.GRADE),
                pageCriteria))
            .thenReturn(new PagedResult<>(List.of(declaredActivity), pageInfo));
        when(declaredActivityService.getDeclaredActivityStatus(List.of(declaredActivity)))
            .thenReturn(Map.of(declaredActivity, EDeclaredActivityStatus.SUBMITTED_FOR_ASSESSMENT));

        var result =
            activityService.getDeclaredActivitiesToAssess(
                List.of(EActivityAssessmentStatus.NEW),
                List.of(EActivityAssessmentType.GRADE),
                pageCriteria);

        assertEquals(pageInfo, result.pageInfo());
        assertEquals(1, result.content().size());
        assertEquals(declaredActivity, result.content().getFirst().declaredActivity());
        assertEquals(
            EDeclaredActivityStatus.SUBMITTED_FOR_ASSESSMENT,
            result.content().getFirst().declaredActivityStatus());
      }

      @Test
      void thenItShouldReturnAnEmptyPageWhenTheStaffHasNoEvaluationRight() {
        BddLogger.then("a staff without any evaluation right should get an empty page");

        when(activityAuthorizationService.hasLoggedInStaffAuthorizationOnAnyActivity(
                EActivityRight.EVALUATION))
            .thenReturn(false);

        var result = activityService.getDeclaredActivitiesToAssess(null, null, pageCriteria);

        assertTrue(result.content().isEmpty());
        assertEquals(0, result.pageInfo().totalElements());

        verifyNoInteractions(declaredActivityService);
      }
    }

    @Nested
    class WhenGettingActivitiesView {

      PageCriteria pageCriteria;
      PageInfo pageInfo;
      Student student;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting activities view");
        pageCriteria = mock(PageCriteria.class);
        pageInfo = new PageInfo(0, 10, 1);
        student = mock(Student.class);
        when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
      }

      @Test
      void thenItShouldReturnActivitiesWithNullStatusWhenNotDeclared() {
        BddLogger.then("activities should have null status when not declared");

        Activity activity = mock(Activity.class);
        when(activity.getCreatedAt()).thenReturn(Instant.now().minus(Duration.ofDays(10)));
        when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
        UUID studentId = student.getId();
        when(activityRepository.findAll(
                eq(EActivityThematic.EXPERIENCES), eq(pageCriteria), any(), any(), eq(studentId)))
            .thenReturn(new PagedResult<>(List.of(activity), pageInfo));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        var result = activityService.activitiesView(EActivityThematic.EXPERIENCES, pageCriteria);

        assertEquals(1, result.content().size());
        assertEquals(pageInfo, result.pageInfo());
        assertEquals(activity, result.content().getFirst().activity());
        assertNull(result.content().getFirst().status());
      }

      @Test
      void thenItShouldReturnActivitiesWithStudentStatus() {
        BddLogger.then("activities should include student status");

        Activity activity = mock(Activity.class);
        DeclaredActivity declaredActivity = mock(DeclaredActivity.class);
        when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
        UUID studentId = student.getId();
        when(activity.getCreatedAt()).thenReturn(Instant.now().minus(Duration.ofDays(10)));
        when(activityRepository.findAll(eq(null), eq(pageCriteria), any(), any(), eq(studentId)))
            .thenReturn(new PagedResult<>(List.of(activity), pageInfo));
        when(declaredActivity.getActivity()).thenReturn(activity);
        when(declaredActivityService.getAllDeclaredActivitiesOf(student))
            .thenReturn(List.of(declaredActivity));
        when(declaredActivityService.getDeclaredActivityStatus(List.of(declaredActivity)))
            .thenReturn(Map.of(declaredActivity, EDeclaredActivityStatus.SUBSCRIBED));

        var result = activityService.activitiesView(null, pageCriteria);

        assertEquals(1, result.content().size());
        assertEquals(activity, result.content().getFirst().activity());
        assertEquals(EDeclaredActivityStatus.SUBSCRIBED, result.content().getFirst().status());
      }

      @Test
      void thenItShouldMarkActivityAsNewWhenCreatedWithinLastThreeMonths() {
        BddLogger.then("the activity should be marked as new");

        Activity activity = mock(Activity.class);
        when(activity.getCreatedAt()).thenReturn(Instant.now().minus(Duration.ofDays(10)));
        when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
        UUID studentId = student.getId();
        when(activityRepository.findAll(eq(null), eq(pageCriteria), any(), any(), eq(studentId)))
            .thenReturn(new PagedResult<>(List.of(activity), pageInfo));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        var result = activityService.activitiesView(null, pageCriteria);

        assertTrue(result.content().getFirst().isNew());
      }

      @Test
      void thenItShouldMarkActivityAsNotNewWhenOlderThanThreeMonths() {
        BddLogger.then("the activity should not be marked as new");

        Activity activity = mock(Activity.class);
        when(activity.getCreatedAt()).thenReturn(Instant.now().minus(Duration.ofDays(120)));
        when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
        UUID studentId = student.getId();
        when(activityRepository.findAll(eq(null), eq(pageCriteria), any(), any(), eq(studentId)))
            .thenReturn(new PagedResult<>(List.of(activity), pageInfo));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        var result = activityService.activitiesView(null, pageCriteria);

        assertFalse(result.content().getFirst().isNew());
      }

      @Test
      void thenItShouldQueryTheRepositoryWithStudentAffiliationsExpandedWithAncestors() {
        BddLogger.then(
            "the repository should be queried with the student institutions and groups expanded"
                + " with their ancestors");

        UUID institutionId = UUID.randomUUID();
        UUID institutionAncestorId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        UUID groupAncestorId = UUID.randomUUID();
        List<UUID> institutionIdsWithAncestors = List.of(institutionId, institutionAncestorId);
        List<UUID> groupIdsWithAncestors = List.of(groupId, groupAncestorId);

        when(accessClient.getStudentScope(EPPN))
            .thenReturn(new StudentAccessScope(institutionIdsWithAncestors, groupIdsWithAncestors));
        when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
        UUID studentId = student.getId();
        when(activityRepository.findAll(
                null, pageCriteria, institutionIdsWithAncestors, groupIdsWithAncestors, studentId))
            .thenReturn(new PagedResult<>(List.of(), pageInfo));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        activityService.activitiesView(null, pageCriteria);

        verify(activityRepository)
            .findAll(
                null, pageCriteria, institutionIdsWithAncestors, groupIdsWithAncestors, studentId);
      }
    }

    @Nested
    class WhenGettingLatestActivitiesView {

      PageCriteria pageCriteria;
      PageInfo pageInfo;
      Student student;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting latest activities view");
        pageCriteria = mock(PageCriteria.class);
        pageInfo = new PageInfo(0, 10, 0);
        student = mock(Student.class);
        when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
      }

      @Test
      void thenItShouldReturnEmptyWhenNoActivitiesExist() {
        BddLogger.then("an empty paged result should be returned");

        when(activityRepository.findLatest(
                eq(Duration.ofDays(90)), anyList(), eq(pageCriteria), any(), any()))
            .thenReturn(new PagedResult<>(List.of(), pageInfo));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        var result = activityService.latestActivitiesView(pageCriteria);

        assertNotNull(result);
        assertTrue(result.content().isEmpty());
        assertEquals(pageInfo, result.pageInfo());
      }

      @Test
      void thenItShouldReturnSingleActivity() {
        BddLogger.then("a single latest activity should be returned");

        Activity activity = mock(Activity.class);
        when(activityRepository.findLatest(
                eq(Duration.ofDays(90)), anyList(), eq(pageCriteria), any(), any()))
            .thenReturn(new PagedResult<>(List.of(activity), new PageInfo(0, 10, 1)));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        var result = activityService.latestActivitiesView(pageCriteria);

        assertEquals(1, result.content().size());
        assertEquals(activity, result.content().getFirst().activity());
        assertTrue(result.content().getFirst().isNew());
        assertNull(result.content().getFirst().status());
      }

      @Test
      void thenItShouldReturnMultipleActivities() {
        BddLogger.then("multiple latest activities should be returned");

        Activity activity1 = mock(Activity.class);
        Activity activity2 = mock(Activity.class);

        when(activityRepository.findLatest(
                eq(Duration.ofDays(90)), anyList(), eq(pageCriteria), any(), any()))
            .thenReturn(new PagedResult<>(List.of(activity1, activity2), new PageInfo(0, 10, 2)));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        var result = activityService.latestActivitiesView(pageCriteria);

        assertEquals(2, result.content().size());
        var activities = result.content().stream().map(a -> a.activity()).toList();
        assertTrue(activities.contains(activity1));
        assertTrue(activities.contains(activity2));
      }

      @Test
      void thenItShouldForwardDeclaredActivitiesToRepositoryForExclusion() {
        BddLogger.then("declared activities should be forwarded to the repository for exclusion");

        Activity activity1 = mock(Activity.class);
        Activity activity2 = mock(Activity.class);
        DeclaredActivity declaredActivity = mock(DeclaredActivity.class);

        when(declaredActivity.getActivity()).thenReturn(activity2);
        when(activityRepository.findLatest(
                eq(Duration.ofDays(90)), anyList(), eq(pageCriteria), any(), any()))
            .thenReturn(new PagedResult<>(List.of(activity1, activity2), new PageInfo(0, 10, 2)));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student))
            .thenReturn(List.of(declaredActivity));

        var result = activityService.latestActivitiesView(pageCriteria);

        assertEquals(2, result.content().size());
        assertTrue(result.content().stream().anyMatch(a -> a.activity() == activity1));
        assertTrue(result.content().stream().anyMatch(a -> a.activity() == activity2));
      }

      @Test
      void thenItShouldQueryTheRepositoryWithStudentAffiliationsExpandedWithAncestors() {
        BddLogger.then(
            "the repository should be queried with the student institutions and groups expanded"
                + " with their ancestors");

        UUID institutionId = UUID.randomUUID();
        UUID institutionAncestorId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        UUID groupAncestorId = UUID.randomUUID();
        List<UUID> institutionIdsWithAncestors = List.of(institutionId, institutionAncestorId);
        List<UUID> groupIdsWithAncestors = List.of(groupId, groupAncestorId);

        when(accessClient.getStudentScope(EPPN))
            .thenReturn(new StudentAccessScope(institutionIdsWithAncestors, groupIdsWithAncestors));
        when(activityRepository.findLatest(
                eq(Duration.ofDays(90)),
                anyList(),
                eq(pageCriteria),
                eq(institutionIdsWithAncestors),
                eq(groupIdsWithAncestors)))
            .thenReturn(new PagedResult<>(List.of(), pageInfo));
        when(declaredActivityService.getAllDeclaredActivitiesOf(student)).thenReturn(List.of());

        activityService.latestActivitiesView(pageCriteria);

        verify(activityRepository)
            .findLatest(
                Duration.ofDays(90),
                List.of(),
                pageCriteria,
                institutionIdsWithAncestors,
                groupIdsWithAncestors);
      }
    }

    @Nested
    class WhenGettingActivityPresentation {

      UUID activityId;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting activity presentation");
        activityId = UUID.randomUUID();
      }

      @Nested
      class AndTheActivityIsPublished {

        @Test
        void thenItShouldReturnActivityPresentationWhenActivityExists() {
          BddLogger.then("the activity presentation should be returned");

          UUID bannerId = UUID.randomUUID();
          Activity activity = mock(Activity.class);
          File banner = mock(File.class);
          Student student = mock(Student.class);

          when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
          when(activity.getBanner()).thenReturn(Optional.of(banner));
          when(declaredActivityService.getByActivity(activity)).thenReturn(Optional.empty());
          when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
          when(activity.getId()).thenReturn(activityId);
          when(activity.getTitle()).thenReturn("Activity");
          when(activity.getThematic()).thenReturn(EActivityThematic.EXPERIENCES);
          when(activity.getSummary()).thenReturn("is a test activity");
          when(activity.getDescription())
              .thenReturn("<h3>Objectives</h3><p>Test activity description</p>");
          when(activity.getRecommendedCompletionContexts()).thenReturn(Optional.of("2026"));
          when(activity.getCreatedAt()).thenReturn(Instant.now());
          when(activity.getUpdatedAt()).thenReturn(Instant.now());
          when(banner.getId()).thenReturn(bannerId);
          when(banner.getFileName()).thenReturn("filename.png");

          ActivityPresentationData result =
              activityService.getActivityPresentation(EActivityStatus.PUBLISHED, activityId);

          assertNotNull(result);
          assertEquals(activityId, result.id());
          assertEquals("Activity", result.title());
          assertEquals(EActivityThematic.EXPERIENCES, result.thematic());
          assertEquals("is a test activity", result.summary());
          assertEquals("<h3>Objectives</h3><p>Test activity description</p>", result.description());
          assertEquals("2026", result.recommendedCompletionContexts());
          assertTrue(result.banner().id().isPresent());
          assertEquals(bannerId, result.banner().id().get());
          assertEquals("filename.png", result.banner().name().get());
          assertTrue(result.subscribedDeclaredActivity().isEmpty());
          assertTrue(result.subscribedDeclaredActivityStatus().isEmpty());
        }

        @Test
        void thenItShouldIncludeTheDeclaredActivityAndItsStatusWhenStudentHasOne() {
          BddLogger.then(
              "the declared activity id and its status should be returned when the student has a"
                  + " declared activity");

          UUID declaredActivityId = UUID.randomUUID();
          Activity activity = mock(Activity.class);
          File banner = mock(File.class);
          Student student = mock(Student.class);
          DeclaredActivity declaredActivity = mock(DeclaredActivity.class);

          when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
          when(activity.getBanner()).thenReturn(Optional.of(banner));
          when(declaredActivityService.getByActivity(activity))
              .thenReturn(Optional.of(declaredActivity));
          when(declaredActivity.getId()).thenReturn(declaredActivityId);
          when(declaredActivityService.getDeclaredActivityStatus(declaredActivity))
              .thenReturn(EDeclaredActivityStatus.UNSUBSCRIBED);
          when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
          when(activity.getId()).thenReturn(activityId);
          when(activity.getRecommendedCompletionContexts()).thenReturn(Optional.empty());

          ActivityPresentationData result =
              activityService.getActivityPresentation(EActivityStatus.PUBLISHED, activityId);

          assertTrue(result.subscribedDeclaredActivity().isPresent());
          assertEquals(declaredActivityId, result.subscribedDeclaredActivity().get());
          assertTrue(result.subscribedDeclaredActivityStatus().isPresent());
          assertEquals(
              EDeclaredActivityStatus.UNSUBSCRIBED,
              result.subscribedDeclaredActivityStatus().get());
        }

        @Test
        void thenItShouldRecordTheConsultationOfTheLoggedInStudent() {
          BddLogger.then("the consultation should be recorded once for the logged-in student");

          UUID studentId = UUID.randomUUID();
          Activity activity = mock(Activity.class);
          Student student = mock(Student.class);

          when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
          when(activity.getId()).thenReturn(activityId);
          when(activity.getBanner()).thenReturn(Optional.empty());
          when(activity.getRecommendedCompletionContexts()).thenReturn(Optional.empty());
          when(declaredActivityService.getByActivity(activity)).thenReturn(Optional.empty());
          when(loggedInUserService.getLoggedInStudent()).thenReturn(student);
          when(student.getId()).thenReturn(studentId);

          activityService.getActivityPresentation(EActivityStatus.PUBLISHED, activityId);

          verify(activityViewRepository).recordView(activityId, studentId);
        }

        @Test
        void thenItShouldThrowActivityNotFoundExceptionWhenActivityDoesNotExist() {
          BddLogger.then("the service should throw ActivityNotFoundException");

          when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

          assertThrows(
              ActivityNotFoundException.class,
              () -> activityService.getActivityPresentation(EActivityStatus.PUBLISHED, activityId));

          verify(activityRepository).findById(activityId);
          verify(activityViewRepository, never()).recordView(any(), any());
        }
      }
    }

    @Nested
    class WhenGettingActivityDashboard {

      UUID activityId;
      Staff staff;
      Activity activity;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting the activity dashboard");
        activityId = UUID.randomUUID();
        staff = mock(Staff.class);
        activity = mock(Activity.class);
      }

      @Test
      void thenItShouldReturnTheFourKeyFigures() {
        BddLogger.then("the key figures of the activity should be returned");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(activityViewRepository.countUniqueViews(activityId)).thenReturn(128);
        when(declaredActivityService.countEnrolledStudents(activity)).thenReturn(42);
        when(declaredActivityService.countUnsubscriptionsSince(eq(activity), any())).thenReturn(3);
        when(declaredActivityService.getEnrolledStudentIds(activity))
            .thenReturn(List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));
        when(activityViewRepository.countViewersSince(eq(activityId), anyCollection(), any()))
            .thenReturn(1);

        ActivityDashboardData result = activityService.getActivityDashboard(activityId);

        assertEquals(128, result.uniqueStudentViews());
        assertEquals(42, result.enrolledStudents());
        assertEquals(3, result.unsubscriptionsLast30Days());
        assertEquals(2, result.inactiveStudentsLast30Days());
      }

      @Test
      void thenItShouldCountTheEnrolledStudentsWithoutRecentConsultation() {
        BddLogger.then("the enrolled students having not consulted the activity should be counted");

        List<UUID> enrolledStudentIds =
            List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(declaredActivityService.getEnrolledStudentIds(activity))
            .thenReturn(enrolledStudentIds);
        when(activityViewRepository.countViewersSince(eq(activityId), anyCollection(), any()))
            .thenReturn(3);

        Instant beforeCall = Instant.now();
        ActivityDashboardData result = activityService.getActivityDashboard(activityId);

        assertEquals(1, result.inactiveStudentsLast30Days());

        ArgumentCaptor<Instant> sinceCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(activityViewRepository)
            .countViewersSince(eq(activityId), eq(enrolledStudentIds), sinceCaptor.capture());

        Instant expectedSince = beforeCall.minus(Duration.ofDays(30));
        assertFalse(sinceCaptor.getValue().isBefore(expectedSince));
        assertTrue(sinceCaptor.getValue().isBefore(expectedSince.plusSeconds(60)));
      }

      @Test
      void thenItShouldNotCountAnyInactiveStudentWhenNobodyIsEnrolled() {
        BddLogger.then("no inactive student should be counted and no view should be looked up");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(declaredActivityService.getEnrolledStudentIds(activity)).thenReturn(List.of());

        ActivityDashboardData result = activityService.getActivityDashboard(activityId);

        assertEquals(0, result.inactiveStudentsLast30Days());
        verify(activityViewRepository, never()).countViewersSince(any(), any(), any());
      }

      @Test
      void thenItShouldCountUnsubscriptionsOverTheLastThirtyDays() {
        BddLogger.then("only the unsubscriptions of the last 30 days should be counted");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));

        Instant beforeCall = Instant.now();
        activityService.getActivityDashboard(activityId);

        ArgumentCaptor<Instant> sinceCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(declaredActivityService)
            .countUnsubscriptionsSince(eq(activity), sinceCaptor.capture());

        Instant expectedSince = beforeCall.minus(Duration.ofDays(30));
        assertFalse(sinceCaptor.getValue().isBefore(expectedSince));
        assertTrue(sinceCaptor.getValue().isBefore(expectedSince.plusSeconds(60)));
      }

      @Test
      void thenItShouldReturnTheKeyFiguresWhenTheStaffIsNotTheAuthor() {
        BddLogger.then("the key figures should be returned to any logged in staff");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(activity.getAuthor()).thenReturn(mock(Staff.class));
        when(activityViewRepository.countUniqueViews(activityId)).thenReturn(7);

        ActivityDashboardData result = activityService.getActivityDashboard(activityId);

        assertEquals(7, result.uniqueStudentViews());
      }

      @Test
      void thenItShouldThrowActivityNotFoundExceptionWhenTheActivityDoesNotExist() {
        BddLogger.then("the service should throw ActivityNotFoundException");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThrows(
            ActivityNotFoundException.class,
            () -> activityService.getActivityDashboard(activityId));
      }
    }

    @Nested
    class WhenCheckingTheEnrolledStudentsOfAnActivity {

      UUID activityId;
      Activity activity;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("checking whether an activity has enrolled students");
        activityId = UUID.randomUUID();
        activity = mock(Activity.class);
      }

      @Test
      void thenItShouldBeTrueWhenAtLeastOneStudentIsEnrolled() {
        BddLogger.then("it should return true");
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(declaredActivityService.countEnrolledStudents(activity)).thenReturn(1);

        assertTrue(activityService.hasEnrolledStudents(activityId));
      }

      @Test
      void thenItShouldBeFalseWhenNobodyIsEnrolled() {
        BddLogger.then("it should return false");
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(declaredActivityService.countEnrolledStudents(activity)).thenReturn(0);

        assertFalse(activityService.hasEnrolledStudents(activityId));
      }

      @Test
      void thenItShouldBeFalseWhenTheActivityDoesNotExist() {
        BddLogger.then("it should return false without counting anything");
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertFalse(activityService.hasEnrolledStudents(activityId));
        verifyNoInteractions(declaredActivityService);
      }
    }

    @Nested
    class WhenRequiringAMainActivity {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("requiring a main activity");
      }

      @Test
      void thenItShouldAcceptAMainActivity() {
        BddLogger.then("a main activity should be accepted");

        assertDoesNotThrow(() -> activityService.requireMainActivity(mock(Activity.class)));
      }

      @Test
      void thenItShouldRejectASubActivity() {
        BddLogger.then("a sub-activity should be rejected");
        Activity subActivity = mock(Activity.class);
        when(subActivity.isSubActivity()).thenReturn(true);

        assertThrows(
            SubActivityOperationNotAllowedException.class,
            () -> activityService.requireMainActivity(subActivity));
      }
    }

    @Nested
    class WhenResolvingTheTargets {

      UUID institutionId;
      UUID groupId;
      InstitutionReadModel institution;
      GroupReadModel group;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("resolving the targets of an activity");
        institutionId = UUID.randomUUID();
        groupId = UUID.randomUUID();
        institution =
            new InstitutionReadModel(
                institutionId, "IUT de Rennes", EInstitutionType.SECONDARY, null);
        group =
            new GroupReadModel(
                groupId,
                "BUT Informatique",
                EGroupType.PROGRAM,
                new InstitutionReferenceData(institutionId, "IUT de Rennes"),
                null,
                42);
      }

      @Test
      void thenItShouldReturnTheTargetsKnownByTheBackOffice() {
        BddLogger.then("every target known by the back-office should be resolved");
        when(institutionClient.getById(institutionId)).thenReturn(Optional.of(institution));
        when(groupClient.getById(groupId)).thenReturn(Optional.of(group));

        ActivityTargetsData result =
            activityService.resolveTargets(List.of(institutionId), List.of(groupId));

        assertEquals(
            new TargetResolutionData<>(List.of(institution), List.of()), result.institutions());
        assertEquals(new TargetResolutionData<>(List.of(group), List.of()), result.groups());
      }

      @Test
      void thenAnUnknownTargetShouldBeListedApartByItsId() {
        BddLogger.then("an unknown target should be listed apart by its id");
        UUID unknownInstitutionId = UUID.randomUUID();
        UUID unknownGroupId = UUID.randomUUID();
        List<UUID> institutionIds = List.of(unknownInstitutionId, institutionId);
        List<UUID> groupIds = List.of(groupId, unknownGroupId);
        when(institutionClient.getById(unknownInstitutionId)).thenReturn(Optional.empty());
        when(institutionClient.getById(institutionId)).thenReturn(Optional.of(institution));
        when(groupClient.getById(groupId)).thenReturn(Optional.of(group));
        when(groupClient.getById(unknownGroupId)).thenReturn(Optional.empty());

        ActivityTargetsData result = activityService.resolveTargets(institutionIds, groupIds);

        assertEquals(
            new TargetResolutionData<>(List.of(institution), List.of(unknownInstitutionId)),
            result.institutions());
        assertEquals(
            new TargetResolutionData<>(List.of(group), List.of(unknownGroupId)), result.groups());
      }

      @Test
      void thenItShouldNotCallTheBackOfficeWithoutAnyTarget() {
        BddLogger.then("no target should give empty lists without calling the back-office");

        ActivityTargetsData result = activityService.resolveTargets(List.of(), List.of());

        assertEquals(ActivityTargetsData.empty(), result);
        verifyNoInteractions(institutionClient, groupClient);
      }
    }

    @Nested
    class WhenGettingTheInactiveStudents {

      UUID activityId;
      Staff staff;
      Activity activity;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting the inactive students of the activity");
        activityId = UUID.randomUUID();
        staff = mock(Staff.class);
        activity = mock(Activity.class);
      }

      private DeclaredActivity enrolledStudent(UUID studentId, Instant enrolledAt) {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        DeclaredActivity declaredActivity = mock(DeclaredActivity.class);
        when(declaredActivity.getStudent()).thenReturn(student);
        when(declaredActivity.getCreatedAt()).thenReturn(enrolledAt);
        return declaredActivity;
      }

      @Test
      void thenItShouldReturnTheInactiveStudentsWithTheirLastConsultation() {
        BddLogger.then(
            "the students returned by the query should be exposed with their last consultation");

        UUID neverConsultedId = UUID.randomUUID();
        UUID lastConsultedLongAgoId = UUID.randomUUID();
        Instant enrolledAt = Instant.now().minus(Duration.ofDays(60));
        Instant oldConsultation = Instant.now().minus(Duration.ofDays(45));

        List<DeclaredActivity> inactiveStudents =
            List.of(
                enrolledStudent(neverConsultedId, enrolledAt),
                enrolledStudent(lastConsultedLongAgoId, enrolledAt));

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(declaredActivityService.getEnrolledStudentsNotViewedSince(eq(activity), any()))
            .thenReturn(inactiveStudents);
        when(activityViewRepository.findLastViewedAtByStudents(eq(activityId), anyCollection()))
            .thenReturn(Map.of(lastConsultedLongAgoId, oldConsultation));

        List<InactiveStudentData> result = activityService.getInactiveStudents(activityId);

        assertEquals(2, result.size());
        assertEquals(neverConsultedId, result.get(0).student().getId());
        assertEquals(enrolledAt, result.get(0).enrolledAt());
        assertNull(result.get(0).lastViewedAt());
        assertEquals(lastConsultedLongAgoId, result.get(1).student().getId());
        assertEquals(oldConsultation, result.get(1).lastViewedAt());
      }

      @Test
      void thenItShouldQueryTheStudentsWithoutConsultationOverTheLastThirtyDays() {
        BddLogger.then("the inactivity should be evaluated by the query over the last 30 days");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(declaredActivityService.getEnrolledStudentsNotViewedSince(eq(activity), any()))
            .thenReturn(List.of());

        Instant beforeCall = Instant.now();
        activityService.getInactiveStudents(activityId);

        ArgumentCaptor<Instant> sinceCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(declaredActivityService)
            .getEnrolledStudentsNotViewedSince(eq(activity), sinceCaptor.capture());

        Instant expectedSince = beforeCall.minus(Duration.ofDays(30));
        assertFalse(sinceCaptor.getValue().isBefore(expectedSince));
        assertTrue(sinceCaptor.getValue().isBefore(expectedSince.plusSeconds(60)));
      }

      @Test
      void thenItShouldReturnNoStudentWhenNobodyIsInactive() {
        BddLogger.then("an empty list should be returned and no view should be looked up");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(declaredActivityService.getEnrolledStudentsNotViewedSince(eq(activity), any()))
            .thenReturn(List.of());

        assertTrue(activityService.getInactiveStudents(activityId).isEmpty());
        verify(activityViewRepository, never()).findLastViewedAtByStudents(any(), any());
      }

      @Test
      void thenItShouldThrowActivityNotFoundExceptionWhenTheActivityDoesNotExist() {
        BddLogger.then("the service should throw ActivityNotFoundException");

        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThrows(
            ActivityNotFoundException.class, () -> activityService.getInactiveStudents(activityId));
      }

      @Test
      void thenItShouldThrowWhenTheUserIsNotAStaff() {
        BddLogger.then("the service should not expose the students to a non staff user");

        when(loggedInUserService.getLoggedInStaff()).thenThrow(new UserIsNotStaffException());

        assertThrows(
            UserIsNotStaffException.class, () -> activityService.getInactiveStudents(activityId));
        verifyNoInteractions(activityViewRepository);
      }
    }

    @Nested
    class WhenGettingStaffActivityWorkingSpace {

      PageCriteria pageCriteria;
      PageInfo pageInfo;
      Staff staff;

      private static ActivityStaffOverviewData group(ActivityStaffLibraryData state) {
        return new ActivityStaffOverviewData(state.activityId(), List.of(), List.of(state));
      }

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting staff activity working space");
        pageCriteria = mock(PageCriteria.class);
        pageInfo = new PageInfo(0, 8, 1);
        staff = mock(Staff.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
      }

      @Test
      void thenItShouldReturnPagedResult() {
        BddLogger.then("a paged result should be returned");

        ActivityStaffLibraryData overviewData =
            new ActivityStaffLibraryData(
                UUID.randomUUID(),
                "Mon activité",
                EActivityThematic.EXPERIENCES,
                List.of(),
                EActivityStatus.PUBLISHED,
                Instant.now());

        when(staffActivityOverviewRepository.findAllAccessibleByStaffAndStatus(
                staff, null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(group(overviewData)), pageInfo));

        var result = activityService.staffActivityWorkingSpace(pageCriteria, null);

        assertNotNull(result);
        assertEquals(1, result.content().size());
        assertEquals(pageInfo, result.pageInfo());
        assertEquals(overviewData.activityId(), result.content().getFirst().activityId());
      }

      @Test
      void thenItShouldReturnEmptyWhenNoActivitiesExist() {
        BddLogger.then("an empty paged result should be returned");

        when(staffActivityOverviewRepository.findAllAccessibleByStaffAndStatus(
                staff, null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(), new PageInfo(0, 8, 0)));

        var result = activityService.staffActivityWorkingSpace(pageCriteria, null);

        assertNotNull(result);
        assertTrue(result.content().isEmpty());
      }

      @Test
      void thenItShouldReturnMultipleActivities() {
        BddLogger.then("multiple activities should be returned");

        ActivityStaffOverviewData draft =
            group(
                new ActivityStaffLibraryData(
                    UUID.randomUUID(),
                    "Brouillon",
                    EActivityThematic.RESUMES,
                    List.of(),
                    EActivityStatus.DRAFT,
                    Instant.now()));
        ActivityStaffOverviewData published =
            group(
                new ActivityStaffLibraryData(
                    UUID.randomUUID(),
                    "Publiée",
                    EActivityThematic.EXPERIENCES,
                    List.of(),
                    EActivityStatus.PUBLISHED,
                    Instant.now().minusSeconds(3600)));
        ActivityStaffOverviewData unpublished =
            group(
                new ActivityStaffLibraryData(
                    UUID.randomUUID(),
                    "Dépubliée",
                    EActivityThematic.SELF_KNOWLEDGE,
                    List.of(),
                    EActivityStatus.UNPUBLISHED,
                    Instant.now().minusSeconds(7200)));

        when(staffActivityOverviewRepository.findAllAccessibleByStaffAndStatus(
                staff, null, pageCriteria))
            .thenReturn(
                new PagedResult<>(List.of(draft, published, unpublished), new PageInfo(0, 8, 3)));

        var result = activityService.staffActivityWorkingSpace(pageCriteria, null);

        assertEquals(3, result.content().size());
        var statuses =
            result.content().stream().map(g -> g.states().getFirst().activityStatus()).toList();
        assertTrue(statuses.contains(EActivityStatus.DRAFT));
        assertTrue(statuses.contains(EActivityStatus.PUBLISHED));
        assertTrue(statuses.contains(EActivityStatus.UNPUBLISHED));
      }

      @Test
      void thenItShouldUseLoggedInStaffAsFilter() {
        BddLogger.then("the logged-in staff should be used as repository filter");

        Staff otherStaff = mock(Staff.class);
        when(staffActivityOverviewRepository.findAllAccessibleByStaffAndStatus(
                staff, null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(), new PageInfo(0, 8, 0)));

        activityService.staffActivityWorkingSpace(pageCriteria, null);

        verify(staffActivityOverviewRepository)
            .findAllAccessibleByStaffAndStatus(staff, null, pageCriteria);
        verify(staffActivityOverviewRepository, never())
            .findAllAccessibleByStaffAndStatus(eq(otherStaff), eq(null), any());
      }

      @Test
      void thenItShouldMapAllFieldsAndAttachTheLeaders() {
        BddLogger.then("all fields should be mapped and the leaders attached");

        UUID expectedId = UUID.randomUUID();
        Instant expectedUpdatedAt = Instant.parse("2024-01-15T10:00:00Z");
        Staff leader = mock(Staff.class);

        ActivityStaffLibraryData overviewData =
            new ActivityStaffLibraryData(
                expectedId,
                "Titre précis",
                EActivityThematic.SELF_KNOWLEDGE,
                List.of(),
                EActivityStatus.DRAFT,
                expectedUpdatedAt);

        when(staffActivityOverviewRepository.findAllAccessibleByStaffAndStatus(
                staff, null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(group(overviewData)), pageInfo));
        when(activityAuthorizationService.getLeadersByDraftIds(List.of(expectedId)))
            .thenReturn(Map.of(expectedId, List.of(leader)));

        var result = activityService.staffActivityWorkingSpace(pageCriteria, null);
        var data = result.content().getFirst();

        assertEquals(expectedId, data.activityId());
        assertEquals(List.of(leader), data.leaders());

        var firstState = data.states().getFirst();
        assertEquals("Titre précis", firstState.title());
        assertEquals(EActivityThematic.SELF_KNOWLEDGE, firstState.thematic());
        assertEquals(EActivityStatus.DRAFT, firstState.activityStatus());
        assertEquals(expectedUpdatedAt, firstState.updatedAt());
      }

      @Test
      void thenItShouldLeaveTheLeadersEmptyWhenNobodyIsLeader() {
        BddLogger.then("an activity without leader should carry an empty list");

        ActivityStaffLibraryData overviewData =
            new ActivityStaffLibraryData(
                UUID.randomUUID(),
                "Sans responsable",
                EActivityThematic.EXPERIENCES,
                List.of(),
                EActivityStatus.PUBLISHED,
                Instant.now());

        when(staffActivityOverviewRepository.findAllAccessibleByStaffAndStatus(
                staff, null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(group(overviewData)), pageInfo));
        when(activityAuthorizationService.getLeadersByActivityIds(anyCollection()))
            .thenReturn(Map.of());
        when(activityAuthorizationService.getLeadersByDraftIds(anyCollection()))
            .thenReturn(Map.of());

        var result = activityService.staffActivityWorkingSpace(pageCriteria, null);

        assertTrue(result.content().getFirst().leaders().isEmpty());
      }
    }

    @Nested
    class WhenGettingStaffActivityLibrary {

      PageCriteria pageCriteria;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting staff activity library");
        pageCriteria = mock(PageCriteria.class);
      }

      @Test
      void thenItShouldReturnPagedResult() {
        BddLogger.then("a paged result should be returned");

        Staff staff = mock(Staff.class);
        PageInfo pageInfo = new PageInfo(0, 8, 1);
        ActivityStaffLibraryData overviewData =
            new ActivityStaffLibraryData(
                UUID.randomUUID(),
                "Mon activité",
                EActivityThematic.EXPERIENCES,
                List.of(),
                EActivityStatus.PUBLISHED,
                Instant.now());

        when(activityRepository.findAllStaffOverview(null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(overviewData), pageInfo));

        var result = activityService.staffActivityLibrary(null, pageCriteria);

        assertNotNull(result);
        assertEquals(1, result.content().size());
        assertEquals(pageInfo, result.pageInfo());
        assertEquals(overviewData.activityId(), result.content().getFirst().activityId());

        verify(loggedInUserService).getLoggedInStaff();
        verify(activityRepository).findAllStaffOverview(null, pageCriteria);
      }

      @Test
      void thenItShouldReturnEmptyWhenNoActivitiesExist() {
        BddLogger.then("an empty paged result should be returned");

        PageInfo pageInfo = new PageInfo(0, 8, 0);
        when(activityRepository.findAllStaffOverview(null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(), pageInfo));

        var result = activityService.staffActivityLibrary(null, pageCriteria);

        assertNotNull(result);
        assertTrue(result.content().isEmpty());
        assertEquals(pageInfo, result.pageInfo());

        verify(loggedInUserService).getLoggedInStaff();
        verify(activityRepository).findAllStaffOverview(null, pageCriteria);
      }

      @Test
      void thenItShouldAttachTheLeadersOfEachActivity() {
        BddLogger.then("the leaders of each listed activity should be attached");

        UUID activityId = UUID.randomUUID();
        Staff leader = mock(Staff.class);
        ActivityStaffLibraryData overviewData =
            new ActivityStaffLibraryData(
                activityId,
                "Activité de la bibliothèque",
                EActivityThematic.EXPERIENCES,
                List.of(),
                EActivityStatus.PUBLISHED,
                Instant.now());

        when(activityRepository.findAllStaffOverview(null, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(overviewData), new PageInfo(0, 8, 1)));
        when(activityAuthorizationService.getLeadersByActivityIds(List.of(activityId)))
            .thenReturn(Map.of(activityId, List.of(leader)));

        var result = activityService.staffActivityLibrary(null, pageCriteria);

        assertEquals(List.of(leader), result.content().getFirst().leaders());
      }

      @Test
      void thenItShouldForwardThematicToRepository() {
        BddLogger.then("the thematic should be forwarded to the repository");

        when(activityRepository.findAllStaffOverview(EActivityThematic.EXPERIENCES, pageCriteria))
            .thenReturn(new PagedResult<>(List.of(), new PageInfo(0, 8, 0)));

        activityService.staffActivityLibrary(EActivityThematic.EXPERIENCES, pageCriteria);

        verify(loggedInUserService).getLoggedInStaff();
        verify(activityRepository)
            .findAllStaffOverview(EActivityThematic.EXPERIENCES, pageCriteria);
      }
    }

    @Nested
    class WhenDuplicatingAnActivity {

      UUID activityId;
      Staff loggedInStaff;
      Staff originalAuthor;
      String newTitle;
      UUID sourceInstitutionId;
      UUID sourceGroupId;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("duplicating an activity");
        activityId = UUID.randomUUID();
        loggedInStaff = mock(Staff.class);
        originalAuthor = mock(Staff.class);
        newTitle = "Copie de l'activité";
        sourceInstitutionId = UUID.randomUUID();
        sourceGroupId = UUID.randomUUID();
        when(loggedInUserService.getLoggedInStaff()).thenReturn(loggedInStaff);
      }

      @Nested
      class AndTheActivityExists {

        Activity activity;

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity exists and belongs to another staff");
          activity = anActivity(null, List.of());
          when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
          when(activityDraftRepository.save(any()))
              .thenAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        void thenItShouldSaveANewDraftWithANewIdAndTheLoggedInStaffAsAuthor() {
          BddLogger.then("a brand new draft owned by the logged-in staff should be saved");

          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertNotEquals(activityId, result.getId());
          assertEquals(loggedInStaff, result.getAuthor());
          verify(activityDraftRepository).save(result);
          verify(activityAuthorizationService).grantAllDraftRights(result.getId(), loggedInStaff);
        }

        @Test
        void thenItShouldUseTheProvidedTitleInsteadOfTheSourceOne() {
          BddLogger.then("the draft should be titled with the caller-provided title");

          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertEquals(newTitle, result.getTitle());
          assertNotEquals(activity.getTitle(), result.getTitle());
        }

        @Test
        void thenItShouldCopyEveryFieldExceptTheTitle() {
          BddLogger.then("the draft should hold the same content as the source activity");

          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertEquals(EActivityThematic.EXPERIENCES, result.getThematic().orElseThrow());
          assertEquals("Un résumé", result.getSummary().orElseThrow());
          assertEquals("<p>Une description</p>", result.getDescription().orElseThrow());
          assertEquals("2026", result.getRecommendedCompletionContexts().orElseThrow());
          assertEquals(LocalDate.parse("2026-06-01"), result.getStartDate().orElseThrow());
          assertEquals(LocalDate.parse("2026-06-30"), result.getEndDate().orElseThrow());
          assertEquals(3, result.getTraceAllowedAssociations());
          assertEquals(2, result.getFeedbackAllowedIterations());
          assertTrue(result.isEnableReflection());
          assertEquals(List.of("https://example.com"), result.getLinks());
          assertEquals(List.of(sourceInstitutionId), result.getTargetInstitutionIds());
          assertEquals(List.of(sourceGroupId), result.getTargetGroupIds());
        }

        @Test
        void thenItShouldResetCreationAndUpdateDates() {
          BddLogger.then("the draft dates should be refreshed instead of copied");

          Instant beforeDuplication = Instant.now();
          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertFalse(result.getCreatedAt().isBefore(beforeDuplication));
          assertFalse(result.getUpdatedAt().isBefore(beforeDuplication));
        }

        @Test
        void thenItShouldLeaveTheSourceActivityUntouched() {
          BddLogger.then("the source activity should stay published and never be saved");

          activityService.duplicateActivity(activityId, newTitle);

          assertEquals(EActivityStatus.PUBLISHED, activity.getStatus());
          verify(activityRepository, never()).save(any());
          verifyNoInteractions(declaredActivityService);
        }

        @Test
        void thenItShouldNotRequireTheLoggedInStaffToBeTheAuthor() {
          BddLogger.then("any staff should be allowed to duplicate the activity");

          assertDoesNotThrow(() -> activityService.duplicateActivity(activityId, newTitle));
        }
      }

      @Nested
      class AndTheActivityHasABannerAndFiles {

        File banner;
        File attachment;
        File copiedBanner;
        File copiedAttachment;

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity has a banner and an attached file");
          banner = aFile();
          attachment = aFile();
          copiedBanner = mock(File.class);
          copiedAttachment = mock(File.class);

          when(activityRepository.findById(activityId))
              .thenReturn(Optional.of(anActivity(banner, List.of(attachment))));
          when(activityDraftRepository.save(any()))
              .thenAnswer(invocation -> invocation.getArgument(0));
          when(fileResourceService.copy(banner.getId())).thenReturn(copiedBanner);
          when(fileResourceService.copy(attachment.getId())).thenReturn(copiedAttachment);
        }

        @Test
        void thenItShouldCopyThemInsteadOfSharingTheSourceOnes() {
          BddLogger.then("the draft should reference copies instead of the source files");

          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertEquals(copiedBanner, result.getBanner().orElseThrow());
          assertEquals(List.of(copiedAttachment), result.getFiles());
          verify(fileResourceService).copy(banner.getId());
          verify(fileResourceService).copy(attachment.getId());
        }
      }

      @Nested
      class AndTheActivityDoesNotExist {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the activity does not exist");
          when(activityRepository.findById(activityId)).thenReturn(Optional.empty());
        }

        @Test
        void thenItShouldThrowActivityNotFoundException() {
          BddLogger.then("the service should throw ActivityNotFoundException");

          assertThrows(
              ActivityNotFoundException.class,
              () -> activityService.duplicateActivity(activityId, newTitle));

          verify(activityDraftRepository, never()).save(any());
          verifyNoInteractions(fileResourceService);
        }
      }

      @Nested
      class AndTheTitleIsInvalid {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the provided title is invalid");
        }

        @Test
        void thenItShouldThrowFieldValidationExceptionWhenTitleIsBlank() {
          BddLogger.then("the service should throw FieldValidationException");

          assertThrows(
              FieldValidationException.class,
              () -> activityService.duplicateActivity(activityId, " "));

          verifyNoInteractions(activityRepository, activityDraftRepository, fileResourceService);
        }

        @Test
        void thenItShouldThrowFieldValidationExceptionWhenTitleExceedsMaxLength() {
          BddLogger.then("the service should throw FieldValidationException");

          String tooLong = "a".repeat(TITLE_LENGTH + 1);

          assertThrows(
              FieldValidationException.class,
              () -> activityService.duplicateActivity(activityId, tooLong));

          verifyNoInteractions(activityRepository, activityDraftRepository, fileResourceService);
        }
      }

      @Nested
      class AndTheSourceIsAnUnpublishedDraft {

        ActivityDraft sourceDraft;

        @BeforeEach
        void setupAnd() {
          BddLogger.and("the source is an unpublished draft, not a published activity");
          when(activityRepository.findById(activityId)).thenReturn(Optional.empty());
          sourceDraft = aDraft(null, List.of());
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(sourceDraft));
          when(activityDraftRepository.save(any()))
              .thenAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        void thenItShouldSaveANewDraftWithANewIdAndTheLoggedInStaffAsAuthor() {
          BddLogger.then("a brand new draft owned by the logged-in staff should be saved");

          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertNotEquals(activityId, result.getId());
          assertEquals(loggedInStaff, result.getAuthor());
          verify(activityDraftRepository).save(result);
          verify(activityAuthorizationService).grantAllDraftRights(result.getId(), loggedInStaff);
        }

        @Test
        void thenItShouldUseTheProvidedTitleInsteadOfTheSourceOne() {
          BddLogger.then("the new draft should be titled with the caller-provided title");

          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertEquals(newTitle, result.getTitle());
          assertNotEquals(sourceDraft.getTitle(), result.getTitle());
        }

        @Test
        void thenItShouldCopyEveryFieldExceptTheTitle() {
          BddLogger.then("the new draft should hold the same content as the source draft");

          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertEquals("Copie de l'activité", result.getTitle());
          assertEquals(EActivityThematic.EXPERIENCES, result.getThematic().orElseThrow());
          assertEquals("Un résumé", result.getSummary().orElseThrow());
          assertEquals("<p>Une description</p>", result.getDescription().orElseThrow());
          assertEquals("2026", result.getRecommendedCompletionContexts().orElseThrow());
          assertEquals(LocalDate.parse("2026-06-01"), result.getStartDate().orElseThrow());
          assertEquals(LocalDate.parse("2026-06-30"), result.getEndDate().orElseThrow());
          assertEquals(3, result.getTraceAllowedAssociations());
          assertEquals(2, result.getFeedbackAllowedIterations());
          assertTrue(result.isEnableReflection());
          assertEquals(List.of("https://example.com"), result.getLinks());
          assertEquals(List.of(sourceInstitutionId), result.getTargetInstitutionIds());
          assertEquals(List.of(sourceGroupId), result.getTargetGroupIds());
        }

        @Test
        void thenItShouldResetCreationAndUpdateDates() {
          BddLogger.then("the draft dates should be refreshed instead of copied");

          Instant beforeDuplication = Instant.now();
          ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

          assertFalse(result.getCreatedAt().isBefore(beforeDuplication));
          assertFalse(result.getUpdatedAt().isBefore(beforeDuplication));
        }

        @Test
        void thenItShouldLeaveTheSourceDraftUntouched() {
          BddLogger.then("the source draft should never be modified or saved again");

          activityService.duplicateActivity(activityId, newTitle);

          verify(activityDraftRepository, never()).save(sourceDraft);
          verify(activityDraftRepository, never()).removeFromDatabase(any());
        }

        @Test
        void thenItShouldNotRequireTheLoggedInStaffToBeTheAuthor() {
          BddLogger.then("any staff should be allowed to duplicate the draft");

          assertDoesNotThrow(() -> activityService.duplicateActivity(activityId, newTitle));
        }

        @Nested
        class AndTheDraftHasABannerAndFiles {

          File banner;
          File attachment;
          File copiedBanner;
          File copiedAttachment;

          @BeforeEach
          void setupAnd() {
            BddLogger.and("the draft has a banner and an attached file");
            banner = aFile();
            attachment = aFile();
            copiedBanner = mock(File.class);
            copiedAttachment = mock(File.class);

            when(activityDraftRepository.findById(activityId))
                .thenReturn(Optional.of(aDraft(banner, List.of(attachment))));
            when(fileResourceService.copy(banner.getId())).thenReturn(copiedBanner);
            when(fileResourceService.copy(attachment.getId())).thenReturn(copiedAttachment);
          }

          @Test
          void thenItShouldCopyThemInsteadOfSharingTheSourceOnes() {
            BddLogger.then("the new draft should reference copies instead of the source files");

            ActivityDraft result = activityService.duplicateActivity(activityId, newTitle);

            assertEquals(copiedBanner, result.getBanner().orElseThrow());
            assertEquals(List.of(copiedAttachment), result.getFiles());
            verify(fileResourceService).copy(banner.getId());
            verify(fileResourceService).copy(attachment.getId());
          }
        }

        @Test
        void thenItShouldDetachThenDeleteFile_whenNotSharedWithPublishedActivity() {
          var banner = aFile();
          var draft = aDraft(banner, List.of());
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(draft));
          when(activityDraftRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
          when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

          activityService.deleteDraftBanner(activityId);

          InOrder inOrder = inOrder(activityDraftRepository, fileResourceService);
          inOrder.verify(activityDraftRepository).save(argThat(d -> d.getBanner().isEmpty()));
          inOrder.verify(fileResourceService).delete(banner.getId());
        }

        @Test
        void thenItShouldKeepFile_whenStillUsedByPublishedActivity() {
          var banner = aFile();
          var draft = aDraft(banner, List.of());
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(draft));
          when(activityDraftRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
          when(activityRepository.findById(activityId))
              .thenReturn(Optional.of(anActivity(banner, List.of())));

          activityService.deleteDraftBanner(activityId);

          verify(activityDraftRepository).save(argThat(d -> d.getBanner().isEmpty()));
          verify(fileResourceService, never()).delete(any());
        }

        @Test
        void thenItShouldDeleteFile_whenPublishedActivityHasNoBanner() {
          var banner = aFile();
          var draft = aDraft(banner, List.of());
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(draft));
          when(activityDraftRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

          when(activityRepository.findById(activityId))
              .thenReturn(Optional.of(anActivity(null, List.of())));

          activityService.deleteDraftBanner(activityId);

          verify(fileResourceService).delete(banner.getId());
        }

        @Test
        void thenItShouldDoNothingOnFile_whenDraftHasNoBanner() {
          var draft = aDraft(null, List.of());
          when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(draft));
          when(activityDraftRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

          activityService.deleteDraftBanner(activityId);

          verify(activityDraftRepository).save(argThat(d -> d.getBanner().isEmpty()));
          verify(fileResourceService, never()).delete(any());
        }

        private ActivityDraft aDraft(File banner, List<File> files) {
          ActivityDraft d =
              ActivityDraft.toDomain(
                  activityId,
                  Instant.parse("2020-01-01T00:00:00Z"),
                  Instant.parse("2021-01-01T00:00:00Z"),
                  "Brouillon à dupliquer",
                  originalAuthor,
                  EActivityThematic.EXPERIENCES,
                  "Un résumé",
                  "<p>Une description</p>",
                  "2026",
                  LocalDate.parse("2026-06-01"),
                  LocalDate.parse("2026-06-30"),
                  3,
                  2,
                  true,
                  banner,
                  List.of("https://example.com"),
                  files,
                  List.of(sourceInstitutionId),
                  List.of(sourceGroupId),
                  false,
                  null);
          return d;
        }
      }

      private Activity anActivity(File banner, List<File> files) {
        return Activity.toDomain(
            activityId,
            originalAuthor,
            "Activité à dupliquer",
            EActivityThematic.EXPERIENCES,
            "Un résumé",
            EActivityStatus.PUBLISHED,
            "<p>Une description</p>",
            "2026",
            LocalDate.parse("2026-06-01"),
            LocalDate.parse("2026-06-30"),
            true,
            3,
            2,
            banner,
            List.of("https://example.com"),
            files,
            List.of(sourceInstitutionId),
            List.of(sourceGroupId),
            false,
            null,
            Instant.parse("2020-01-01T00:00:00Z"),
            Instant.parse("2021-01-01T00:00:00Z"));
      }

      private File aFile() {
        File file = mock(File.class);
        when(file.getId()).thenReturn(UUID.randomUUID());
        return file;
      }
    }
  }

  private void mockPublishableDraft(
      ActivityDraft draft,
      UUID draftId,
      Staff staff,
      List<String> links,
      EActivityThematic thematic) {
    when(draft.getAuthor()).thenReturn(staff);
    when(draft.getId()).thenReturn(draftId);
    when(draft.getTitle()).thenReturn("Mon activité");
    when(draft.getThematic()).thenReturn(Optional.ofNullable(thematic));
    when(draft.getSummary()).thenReturn(Optional.of("Un résumé"));
    when(draft.getDescription()).thenReturn(Optional.of("<p>Description</p>"));
    when(draft.getRecommendedCompletionContexts()).thenReturn(Optional.of("2026"));
    when(draft.getStartDate()).thenReturn(Optional.empty());
    when(draft.getEndDate()).thenReturn(Optional.empty());
    when(draft.isEnableReflection()).thenReturn(true);
    when(draft.getTraceAllowedAssociations()).thenReturn(-1);
    when(draft.getFeedbackAllowedIterations()).thenReturn(-1);
    when(draft.getBanner()).thenReturn(Optional.empty());
    when(draft.getLinks()).thenReturn(links);
  }

  @Nested
  class WhenCreatingAnDraftActivity {

    UUID activityId;
    Staff staff;
    List<String> links;

    @BeforeEach
    void setupWhen() {
      BddLogger.when("creating a draft activity");
      activityId = UUID.randomUUID();
      staff = mock(Staff.class);
      links = List.of("https://example.com");
      when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
    }

    private Activity givenAnActivity() {
      return activityService.create(
          activityId,
          staff,
          "Test Activity",
          EActivityThematic.EXPERIENCES,
          "This is a test activity",
          "<h3>Objectives</h3><p>Test activity description</p>",
          "2026",
          LocalDate.parse("2026-06-01"),
          LocalDate.parse("2030-06-30"),
          true,
          -1,
          -1,
          links);
    }

    @Test
    void deletesActivityAndCreatesDraft_whenNoEnrolledStudents() {
      Activity activity = givenAnActivity();

      when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));

      when(activityDraftRepository.save(any(ActivityDraft.class)))
          .thenAnswer(invocation -> invocation.getArgument(0));

      var result = activityService.createDraftFromActivity(activityId);

      assertThat(result).isNotNull();
      assertThat(result.getId()).isEqualTo(activity.getId());

      verify(activityDraftRepository).save(any(ActivityDraft.class));

      verify(activityAuthorizationService).copyActivityAuthorizationsToDraft(activityId);

      verify(activityRepository).removeFromDatabase(activity);
    }

    @Test
    void doesNotCopyTheAuthorizationsAgain_whenTheDraftAlreadyExists() {
      Activity activity = givenAnActivity();
      ActivityDraft existingDraft = mock(ActivityDraft.class);
      when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
      when(activityDraftRepository.findById(activityId)).thenReturn(Optional.of(existingDraft));

      assertThat(activityService.createDraftFromActivity(activityId)).isEqualTo(existingDraft);

      verify(activityDraftRepository, never()).save(any());
      verify(activityAuthorizationService, never()).copyActivityAuthorizationsToDraft(any());
    }

    @Test
    void throwsNotFound_whenActivityDoesNotExist() {
      when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

      assertThatThrownBy(() -> activityService.createDraftFromActivity(activityId))
          .isInstanceOf(ActivityNotFoundException.class);

      verify(activityDraftRepository, never()).findById(any(UUID.class));
      verify(activityDraftRepository, never()).save(any());
    }

    @Test
    void throwsNotAuthorized_whenUserCannotEditTheActivity() {
      var activity = mock(Activity.class);
      when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
      doThrow(new UserNotAuthorizedException())
          .when(activityAuthorizationService)
          .checkRight(any(), eq(activityId), eq(EActivityRight.EDIT));

      assertThatThrownBy(() -> activityService.createDraftFromActivity(activityId))
          .isInstanceOf(UserNotAuthorizedException.class);
      verify(activityDraftRepository, never()).findById(any(UUID.class));
      verify(activityDraftRepository, never()).save(any());
    }

    @Nested
    class WhenDownloadingAnActivityFile {

      UUID activityId;
      UUID fileId;
      User loggedInUser;
      Activity activity;
      FileDownload expected;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("downloading an activity file");
        activityId = UUID.randomUUID();
        fileId = UUID.randomUUID();
        loggedInUser = mock(User.class);
        when(loggedInUser.getId()).thenReturn(UUID.randomUUID());
        when(loggedInUserService.getLoggedInUser()).thenReturn(loggedInUser);
        var file = mock(File.class);
        when(file.getId()).thenReturn(fileId);
        activity = mock(Activity.class);
        when(activity.getFiles()).thenReturn(List.of(file));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        expected = new FileDownload("doc.pdf", 1L, FileContent.ofBytes(new byte[] {1}));
        when(fileResourceService.download(fileId)).thenReturn(expected);
      }

      @Test
      void thenAnyStaffShouldBeAbleToDownloadTheFile() {
        BddLogger.then("a staff who is not the author can download the file");
        when(loggedInUserService.getLoggedInStaff()).thenReturn(mock(Staff.class));

        assertThat(activityService.downloadActivityFile(activityId, fileId)).isEqualTo(expected);
      }

      @Test
      void thenAnEnrolledStudentShouldBeAbleToDownloadTheFile() {
        BddLogger.then("an enrolled student can download the file");
        var student = mock(Student.class);
        when(loggedInUserService.getLoggedInStaff()).thenThrow(new UserIsNotStaffException());
        when(studentRepository.findById(loggedInUser.getId())).thenReturn(Optional.of(student));
        when(declaredActivityService.isEnrolled(activity, student)).thenReturn(true);

        assertThat(activityService.downloadActivityFile(activityId, fileId)).isEqualTo(expected);
      }

      @Test
      void thenANotEnrolledStudentShouldBeRejected() {
        BddLogger.then("a not enrolled student is rejected");
        var student = mock(Student.class);
        when(loggedInUserService.getLoggedInStaff()).thenThrow(new UserIsNotStaffException());
        when(studentRepository.findById(loggedInUser.getId())).thenReturn(Optional.of(student));
        when(declaredActivityService.isEnrolled(activity, student)).thenReturn(false);

        assertThatThrownBy(() -> activityService.downloadActivityFile(activityId, fileId))
            .isInstanceOf(UserNotAuthorizedException.class);
        verify(fileResourceService, never()).download(any());
      }

      @Test
      void thenAFileOutsideTheActivityShouldBeNotFound() {
        BddLogger.then("a file not attached to the activity is not found");
        when(loggedInUserService.getLoggedInStaff()).thenReturn(mock(Staff.class));

        assertThatThrownBy(
                () -> activityService.downloadActivityFile(activityId, UUID.randomUUID()))
            .isInstanceOf(FileNotFoundException.class);
        verify(fileResourceService, never()).download(any());
      }
    }

    @Nested
    class WhenGettingAnActivityDraftById {

      UUID draftId;
      Staff staff;
      ActivityDraft draft;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("getting an activity draft by id");
        draftId = UUID.randomUUID();
        staff = mock(Staff.class);
        draft = mock(ActivityDraft.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
      }

      @Test
      void thenAStaffHoldingAManagementRightShouldGetTheDraft() {
        BddLogger.then("the draft is returned after checking a management right");
        when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));

        assertThat(activityService.getActivityDraftById(draftId)).isEqualTo(draft);
        verify(activityAuthorizationService)
            .checkAnyDraftRight(staff, draftId, EActivityRight.MANAGEMENT_RIGHTS);
      }

      @Test
      void thenAStaffWithoutManagementRightShouldBeRejected() {
        BddLogger.then("a UserNotAuthorizedException is thrown");
        when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        doThrow(new UserNotAuthorizedException())
            .when(activityAuthorizationService)
            .checkAnyDraftRight(staff, draftId, EActivityRight.MANAGEMENT_RIGHTS);

        assertThatThrownBy(() -> activityService.getActivityDraftById(draftId))
            .isInstanceOf(UserNotAuthorizedException.class);
      }

      @Test
      void thenAnUnknownDraftShouldBeNotFound() {
        BddLogger.then("an ActivityDraftNotFoundException is thrown");
        when(activityDraftRepository.findById(draftId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activityService.getActivityDraftById(draftId))
            .isInstanceOf(ActivityDraftNotFoundException.class);
        verify(activityAuthorizationService, never()).checkAnyDraftRight(any(), any(), any());
      }
    }

    @Nested
    class WhenDownloadingADraftFile {

      UUID draftId;
      UUID fileId;
      Staff staff;
      ActivityDraft draft;
      FileDownload expected;

      @BeforeEach
      void setupWhen() {
        BddLogger.when("downloading a draft file");
        draftId = UUID.randomUUID();
        fileId = UUID.randomUUID();
        staff = mock(Staff.class);
        when(loggedInUserService.getLoggedInStaff()).thenReturn(staff);
        var file = mock(File.class);
        when(file.getId()).thenReturn(fileId);
        draft = mock(ActivityDraft.class);
        when(draft.getFiles()).thenReturn(List.of(file));
        when(activityDraftRepository.findById(draftId)).thenReturn(Optional.of(draft));
        expected = new FileDownload("doc.pdf", 1L, FileContent.ofBytes(new byte[] {1}));
        when(fileResourceService.download(fileId)).thenReturn(expected);
      }

      @Test
      void thenAStaffManagingTheDraftShouldBeAbleToDownloadTheFile() {
        BddLogger.then("a staff holding a management right can download the draft file");

        assertThat(activityService.downloadDraftFile(draftId, fileId)).isEqualTo(expected);
        verify(activityAuthorizationService)
            .checkAnyDraftRight(staff, draftId, EActivityRight.MANAGEMENT_RIGHTS);
      }

      @Test
      void thenAStaffWithoutManagementRightShouldBeRejected() {
        BddLogger.then("a staff without any management right gets UserNotAuthorizedException");
        doThrow(new UserNotAuthorizedException())
            .when(activityAuthorizationService)
            .checkAnyDraftRight(staff, draftId, EActivityRight.MANAGEMENT_RIGHTS);

        assertThatThrownBy(() -> activityService.downloadDraftFile(draftId, fileId))
            .isInstanceOf(UserNotAuthorizedException.class);
        verify(fileResourceService, never()).download(any());
      }

      @Test
      void thenAFileOutsideTheDraftShouldBeNotFound() {
        BddLogger.then("a file not attached to the draft is not found");

        assertThatThrownBy(() -> activityService.downloadDraftFile(draftId, UUID.randomUUID()))
            .isInstanceOf(FileNotFoundException.class);
        verify(fileResourceService, never()).download(any());
      }
    }
  }
}
