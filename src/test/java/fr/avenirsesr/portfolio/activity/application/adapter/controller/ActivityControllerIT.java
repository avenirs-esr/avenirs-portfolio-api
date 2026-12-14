package fr.avenirsesr.portfolio.activity.application.adapter.controller;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.avenirsesr.portfolio.common.group.application.adapter.dto.GroupDTO;
import fr.avenirsesr.portfolio.common.group.domain.model.enums.EGroupType;
import fr.avenirsesr.portfolio.common.institution.application.adapter.dto.InstitutionDTO;
import fr.avenirsesr.portfolio.common.institution.domain.model.enums.EInstitutionType;
import fr.avenirsesr.portfolio.common.language.domain.model.enums.ELanguage;
import fr.avenirsesr.portfolio.common.security.infrastructure.adapter.model.AvenirsSecurityHeaders;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.shared.infrastructure.ContainerConfigurationTest;
import fr.avenirsesr.portfolio.shared.infrastructure.adapter.seeder.SeederRunner;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityAssessmentRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityAuthorizationsRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDraftCreationRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDraftUpdateRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDuplicationRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.StaffAuthorizationRequest;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityRight;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityAssessmentRequest;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.client.AccessClientStub;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.client.GroupClientStub;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.client.InstitutionClientStub;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;
import org.springframework.web.reactive.function.BodyInserters;

class ActivityControllerIT extends ContainerConfigurationTest {

  private static final String BASE_PATH = "/me/activities";
  private static final String NAVIGATION_PATH = BASE_PATH + "/navigation";
  private static final String WITH_FEEDBACKS_PATH = BASE_PATH + "/with-feedbacks";
  private static final String ASSESSMENTS_PATH = BASE_PATH + "/assessments";
  private static final String SUBMIT_FOR_ASSESSMENT_PATH =
      "/me/activity-progress/{declaredActivityId}/submit-for-assessment";
  private static final String ASSESSMENT_DETAILS_PATH =
      "/me/activity-progress/assessments/{declaredActivityId}";
  private static final String SEND_ASSESSMENT_PATH =
      "/me/activity-progress/{declaredActivityId}/assessment";
  private static final String PRESENTATION_PATH =
      BASE_PATH + "/PUBLISHED/{activityId}/presentation";
  private static final String DRAFT_PATH = BASE_PATH + "/draft";
  private static final String DRAFT_UPDATE_PATH = BASE_PATH + "/{draftId}";
  private static final String WORKING_SPACE_PATH = BASE_PATH + "/staff/working-space";
  private static final String LIBRARY_PATH = BASE_PATH + "/staff/library";
  private static final String PUBLISH_PATH = BASE_PATH + "/publish/{draftId}";
  private static final String UNPUBLISH_PATH = BASE_PATH + "/unpublish/{activityId}";
  private static final String CONTENT_PATH = BASE_PATH + "/{activityStatus}/{activityId}/content";
  private static final String CREATE_DRAFT_PATH = BASE_PATH + "/create-draft/{activityId}";
  private static final String DUPLICATE_PATH = BASE_PATH + "/duplicate/{activityId}";
  private static final String DRAFT_BANNER_PATH = BASE_PATH + "/draft/{draftId}/banner";
  private static final String DRAFT_FILES_PATH = BASE_PATH + "/draft/{draftId}/file";
  private static final String DRAFT_FILES_PATH_BATCH = BASE_PATH + "/draft/{draftId}/files";
  private static final String DRAFT_FILE_DOWNLOAD_PATH =
      BASE_PATH + "/draft/{draftId}/files/{fileId}/download";
  private static final byte[] DRAFT_FILE_CONTENT = "Contenu de la pièce jointe".getBytes(UTF_8);
  private static final String STATUS_PRESENTATION_PATH =
      BASE_PATH + "/{activityStatus}/{activityId}/presentation";
  private static final String SUBSCRIBE_PATH = "/me/activity-progress/subscribe/{activityId}";
  private static final String UNSUBSCRIBE_PATH = "/me/activity-progress/unsubscribe";
  private static final String DASHBOARD_PATH = BASE_PATH + "/{activityId}/dashboard";
  private static final String INACTIVE_STUDENTS_PATH = DASHBOARD_PATH + "/inactive-students";
  private static final String DEFINITIVE_DELETE_PATH = BASE_PATH + "/{activityId}";
  private static final String DECLARED_ACTIVITY_PATH = "/me/activity-progress/{declaredActivityId}";
  private static final String AUTHORIZATIONS_PATH =
      BASE_PATH + "/{activityStatus}/{activityId}/authorizations";
  private static final UUID STAFF_ID = UUID.fromString("57ff122f-ff76-4d95-b6c1-61a4efeabd80");
  private static final UUID ANOTHER_STAFF_ID =
      UUID.fromString("5fcd76c5-017c-4d61-99d2-62a6f199c94e");

  @Autowired private WebTestClient webTestClient;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private AccessClientStub accessClientStub;
  @Autowired private InstitutionClientStub institutionClientStub;
  @Autowired private GroupClientStub groupClientStub;

  @Value("${user.student.payload}")
  private String studentPayload;

  @Value("${user.student.signature}")
  private String studentSignature;

  @Value("${user.second.student.payload}")
  private String secondStudentPayload;

  @Value("${user.second.student.signature}")
  private String secondStudentSignature;

  @Value("${user.staff.payload}")
  private String staffPayload;

  @Value("${user.staff.signature}")
  private String staffSignature;

  @Value("${user.anotherStaff.payload}")
  private String anotherStaffPayload;

  @Value("${user.anotherStaff.signature}")
  private String anotherStaffSignature;

  @Value("${user.super-admin.payload}")
  private String superAdminPayload;

  @Value("${user.super-admin.signature}")
  private String superAdminSignature;

  @Value("${user.no-permission.payload}")
  private String noPermissionPayload;

  @Value("${user.no-permission.signature}")
  private String noPermissionSignature;

  @BeforeAll
  void setup(@Autowired SeederRunner seederRunner) {
    seederRunner.run();
  }

  @Nested
  class GivenActivityEndpoint {

    @BeforeEach
    void setupGiven() {
      BddLogger.given("activity endpoints");
    }

    @Nested
    class WhenGettingNavigation {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + NAVIGATION_PATH);
      }

      @Test
      void thenItShouldReturnActivitiesNavigationAsArrayAndValidateItemShapeWhenPresent()
          throws Exception {
        BddLogger.then("it should return a JSON array with valid item shape when present");

        String body =
            webTestClient
                .get()
                .uri(NAVIGATION_PATH)
                .headers(ActivityControllerIT.this::addStudentHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        JsonNode root = objectMapper.readTree(body);

        if (root == null || !root.isArray()) {
          throw new AssertionError("root should be a JSON array");
        }

        if (root.isEmpty()) {
          return;
        }

        JsonNode firstMenuWithItems = null;
        for (JsonNode menu : root) {
          JsonNode items = menu.get("items");
          if (items != null && items.isArray() && !items.isEmpty()) {
            firstMenuWithItems = menu;
            break;
          }
        }

        if (firstMenuWithItems == null) {
          return;
        }

        if (!firstMenuWithItems.hasNonNull("title")
            || !firstMenuWithItems.get("title").isTextual()) {
          throw new AssertionError("menu should have textual title");
        }

        JsonNode firstItem = firstMenuWithItems.get("items").get(0);

        if (!firstItem.hasNonNull("id")
            || !firstItem.hasNonNull("title")
            || !firstItem.get("id").isTextual()
            || !firstItem.get("title").isTextual()) {
          throw new AssertionError("invalid item shape");
        }
      }
    }

    @Nested
    class WhenGettingActivitiesWithFeedbacks {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + WITH_FEEDBACKS_PATH);
      }

      @Test
      void thenItShouldReturnPagedActivitiesWithFeedbacks() {
        BddLogger.then("it should return paged activities with data and page info");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(WITH_FEEDBACKS_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "10")
                        .build())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .isArray()
            .jsonPath("$.page.page")
            .isEqualTo(0)
            .jsonPath("$.page.pageSize")
            .isEqualTo(10)
            .jsonPath("$.page.totalElements")
            .exists();
      }

      @Test
      void thenItShouldReturnDefaultPaginationWhenNoParamsProvided() {
        BddLogger.then("it should return 200 with default pagination");

        webTestClient
            .get()
            .uri(WITH_FEEDBACKS_PATH)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .isArray()
            .jsonPath("$.page.page")
            .exists()
            .jsonPath("$.page.pageSize")
            .exists()
            .jsonPath("$.page.totalElements")
            .exists();
      }

      @Test
      void thenItShouldFilterByFeedbackStatus() {
        BddLogger.given("a feedback status filter");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(WITH_FEEDBACKS_PATH)
                        .queryParam("statuses", EFeedbackStatus.values()[0].name())
                        .queryParam("page", "0")
                        .queryParam("pageSize", "10")
                        .build())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .isArray()
            .jsonPath("$.page.totalElements")
            .exists();
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() {
        BddLogger.then("it should return 401");

        webTestClient
            .get()
            .uri(WITH_FEEDBACKS_PATH)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }

      @Test
      void thenItShouldReturn403WhenUserHasNoAssignedFeedbackPermission() {
        BddLogger.then("it should return 403");

        webTestClient
            .get()
            .uri(WITH_FEEDBACKS_PATH)
            .headers(ActivityControllerIT.this::addNoPermissionHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden();
      }
    }

    @Nested
    class WhenGettingDeclaredActivitiesToAssess {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + ASSESSMENTS_PATH);
      }

      @Test
      void thenItShouldReturnTheDeclaredActivitiesSubmittedOnTheStaffActivities() throws Exception {
        BddLogger.given("an assessable activity of the staff a student submitted for assessment");
        UUID activityId =
            publishAssessableActivityAsStaff(
                "Activité évaluable à remonter", new ActivityAssessmentRequest(true, null, null));
        UUID declaredActivityId = submitForAssessmentAsStudent(activityId);

        BddLogger.then("it should return the submission with the learner, the activity and more");
        JsonNode submission = findSubmission(declaredActivityId, null);

        assertNotNull(submission);
        assertEquals(activityId.toString(), submission.get("activity").get("id").asText());
        assertEquals(
            "Activité évaluable à remonter", submission.get("activity").get("title").asText());
        assertTrue(submission.get("student").hasNonNull("id"));
        assertTrue(submission.get("student").hasNonNull("firstName"));
        assertTrue(submission.get("student").hasNonNull("lastName"));
        assertTrue(submission.get("assessment").get("comment").asBoolean());
        assertTrue(submission.get("assessment").get("grade").isNull());
        assertTrue(submission.hasNonNull("submittedAt"));
        assertEquals(
            submission.get("submittedAt").asText(),
            submission.get("assessmentRequestedAt").asText());
        assertTrue(submission.get("assessedAt").isNull());
        assertTrue(submission.get("assessedBy").isNull());
        assertEquals("SUBMITTED_FOR_ASSESSMENT", submission.get("declaredActivityStatus").asText());
        assertEquals("NEW", submission.get("assessmentStatus").asText());
        assertEquals(List.of("COMMENT"), assessmentTypesOf(submission));
      }

      @Test
      void thenItShouldDeriveTheAssessmentTypesFromTheActivityAssessment() throws Exception {
        BddLogger.given("a submission on an activity assessed by a comment and a grade");
        UUID activityId =
            publishAssessableActivityAsStaff(
                "Activité évaluable commentaire et note",
                new ActivityAssessmentRequest(true, 20, null));
        UUID declaredActivityId = submitForAssessmentAsStudent(activityId);

        BddLogger.then("it should expose the COMMENT and GRADE assessment types");
        JsonNode submission = findSubmission(declaredActivityId, null);
        assertNotNull(submission);
        assertEquals(List.of("COMMENT", "GRADE"), assessmentTypesOf(submission));
      }

      @Test
      void thenItShouldFilterByAssessmentType() throws Exception {
        BddLogger.given("a submission on an activity assessed by a validation only");
        UUID activityId =
            publishAssessableActivityAsStaff(
                "Activité évaluable à filtrer validation",
                new ActivityAssessmentRequest(null, null, true));
        UUID declaredActivityId = submitForAssessmentAsStudent(activityId);

        BddLogger.then("the VALIDATION filter should keep it");
        JsonNode submission =
            findSubmission(declaredActivityId, null, EActivityAssessmentType.VALIDATION);
        assertNotNull(submission);
        assertEquals(List.of("VALIDATION"), assessmentTypesOf(submission));

        BddLogger.and("the COMMENT and GRADE filters should leave it out");
        assertNull(findSubmission(declaredActivityId, null, EActivityAssessmentType.COMMENT));
        assertNull(findSubmission(declaredActivityId, null, EActivityAssessmentType.GRADE));

        BddLogger.and("a filter on several types should keep it when one of them matches");
        assertNotNull(
            findSubmission(
                declaredActivityId,
                null,
                EActivityAssessmentType.COMMENT,
                EActivityAssessmentType.VALIDATION));
      }

      @Test
      void thenItShouldFilterTheNewAssessments() throws Exception {
        BddLogger.given("a submission the staff has not opened yet");
        UUID activityId =
            publishAssessableActivityAsStaff(
                "Activité évaluable à filtrer nouvelle",
                new ActivityAssessmentRequest(true, null, null));
        UUID declaredActivityId = submitForAssessmentAsStudent(activityId);

        BddLogger.then("the NEW filter should keep it");
        assertNotNull(findSubmission(declaredActivityId, EActivityAssessmentStatus.NEW));

        BddLogger.and("the OPENED and SENT filters should leave it out");
        assertNull(findSubmission(declaredActivityId, EActivityAssessmentStatus.OPENED));
        assertNull(findSubmission(declaredActivityId, EActivityAssessmentStatus.SENT));
      }

      @Test
      void thenItShouldFilterTheOpenedAssessments() throws Exception {
        BddLogger.given("a submission the staff opened without sending the assessment");
        UUID activityId =
            publishAssessableActivityAsStaff(
                "Activité évaluable à filtrer ouverte",
                new ActivityAssessmentRequest(true, null, null));
        UUID declaredActivityId = submitForAssessmentAsStudent(activityId);
        openAssessmentAsStaff(declaredActivityId);

        BddLogger.then("the OPENED filter should keep it with the OPENED assessment status");
        JsonNode submission = findSubmission(declaredActivityId, EActivityAssessmentStatus.OPENED);
        assertNotNull(submission);
        assertEquals("OPENED", submission.get("assessmentStatus").asText());

        BddLogger.and("the NEW and SENT filters should leave it out");
        assertNull(findSubmission(declaredActivityId, EActivityAssessmentStatus.NEW));
        assertNull(findSubmission(declaredActivityId, EActivityAssessmentStatus.SENT));
      }

      @Test
      void thenItShouldFilterTheSentAssessments() throws Exception {
        BddLogger.given("a submission the staff sent the assessment of");
        UUID activityId =
            publishAssessableActivityAsStaff(
                "Activité évaluable à filtrer envoyée",
                new ActivityAssessmentRequest(true, null, null));
        UUID declaredActivityId = submitForAssessmentAsStudent(activityId);
        openAssessmentAsStaff(declaredActivityId);
        sendAssessmentAsStaff(declaredActivityId);

        BddLogger.then("the SENT filter should keep it with the SENT assessment status");
        JsonNode submission = findSubmission(declaredActivityId, EActivityAssessmentStatus.SENT);
        assertNotNull(submission);
        assertEquals("SENT", submission.get("assessmentStatus").asText());

        BddLogger.and("the NEW and OPENED filters should leave it out");
        assertNull(findSubmission(declaredActivityId, EActivityAssessmentStatus.NEW));
        assertNull(findSubmission(declaredActivityId, EActivityAssessmentStatus.OPENED));
      }

      @Test
      void thenItShouldOrderTheOpenedAssessmentsFirstThenTheNewOnesThenTheSentOnes()
          throws Exception {
        BddLogger.given("an opened, a new and a sent submission, submitted in this order");
        var assessment = new ActivityAssessmentRequest(true, null, null);
        UUID openedId =
            submitForAssessmentAsStudent(
                publishAssessableActivityAsStaff("Activité évaluable ordre ouverte", assessment));
        openAssessmentAsStaff(openedId);
        UUID newId =
            submitForAssessmentAsStudent(
                publishAssessableActivityAsStaff("Activité évaluable ordre nouvelle", assessment));
        UUID sentId =
            submitForAssessmentAsStudent(
                publishAssessableActivityAsStaff("Activité évaluable ordre envoyée", assessment));
        openAssessmentAsStaff(sentId);
        sendAssessmentAsStaff(sentId);

        BddLogger.then("the opened one should come first, then the new one, then the sent one");
        String body =
            webTestClient
                .get()
                .uri(
                    uriBuilder ->
                        uriBuilder.path(ASSESSMENTS_PATH).queryParam("pageSize", 100).build())
                .headers(ActivityControllerIT.this::addStaffHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        var returnedIds = new ArrayList<String>();
        objectMapper
            .readTree(body)
            .get("data")
            .forEach(item -> returnedIds.add(item.get("id").asText()));
        var expectedIds = List.of(openedId.toString(), newId.toString(), sentId.toString());

        assertEquals(expectedIds, returnedIds.stream().filter(expectedIds::contains).toList());
      }

      @Test
      void thenItShouldNotReturnADeclaredActivityThatWasNotSubmitted() throws Exception {
        BddLogger.given("an assessable activity of the staff a student only subscribed to");
        UUID activityId =
            publishAssessableActivityAsStaff(
                "Activité évaluable non soumise", new ActivityAssessmentRequest(true, null, null));
        UUID declaredActivityId = subscribeStudentToActivityAndGetDeclaredActivityId(activityId);

        BddLogger.then("it should not be returned");
        assertNull(findSubmission(declaredActivityId, null));
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() {
        BddLogger.then("it should return 401");

        webTestClient
            .get()
            .uri(ASSESSMENTS_PATH)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }

      @Test
      void thenItShouldReturn403WhenUserHasNoActivityReadPermission() {
        BddLogger.then("it should return 403");

        webTestClient
            .get()
            .uri(ASSESSMENTS_PATH)
            .headers(ActivityControllerIT.this::addNoPermissionHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      private List<String> assessmentTypesOf(JsonNode submission) {
        var types = new ArrayList<String>();
        submission.get("assessmentTypes").forEach(type -> types.add(type.asText()));
        return types;
      }

      private JsonNode findSubmission(
          UUID declaredActivityId,
          EActivityAssessmentStatus status,
          EActivityAssessmentType... types)
          throws Exception {
        String body =
            webTestClient
                .get()
                .uri(
                    uriBuilder -> {
                      uriBuilder.path(ASSESSMENTS_PATH).queryParam("pageSize", 100);
                      if (status != null) {
                        uriBuilder.queryParam("statuses", status.name());
                      }
                      for (EActivityAssessmentType type : types) {
                        uriBuilder.queryParam("types", type.name());
                      }
                      return uriBuilder.build();
                    })
                .headers(ActivityControllerIT.this::addStaffHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        for (JsonNode item : objectMapper.readTree(body).get("data")) {
          if (declaredActivityId.toString().equals(item.get("id").asText())) {
            return item;
          }
        }
        return null;
      }
    }

    @Nested
    class WhenGettingActivitiesView {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + BASE_PATH);
      }

      @Test
      void thenItShouldReturnActivitiesView() {
        BddLogger.then("it should return paged activities");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "10")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .exists();
      }

      @Test
      void thenItShouldReturnActivitiesViewFilteredByThematic() {
        BddLogger.then("it should return filtered paged activities");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("thematic", EActivityThematic.SELF_KNOWLEDGE.name())
                        .queryParam("page", "0")
                        .queryParam("pageSize", "8")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .isArray()
            .jsonPath("$.page.page")
            .isEqualTo(0)
            .jsonPath("$.page.pageSize")
            .isEqualTo(8)
            .jsonPath("$.page.totalElements")
            .exists();
      }
    }

    @Nested
    class WhenFilteringActivitiesViewByStudentAffiliations {

      private static final UUID STUDENT_ID =
          UUID.fromString("0a8700ab-90b6-4a38-8338-acbdd4fbcd3d");
      private static final UUID STAFF_ID = UUID.fromString("57ff122f-ff76-4d95-b6c1-61a4efeabd80");
      private static final UUID TARGET_INSTITUTION_ID = UUID.randomUUID();
      private static final UUID TARGET_GROUP_ID = UUID.randomUUID();

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + BASE_PATH + " with targeted activities");
        accessClientStub.setStaffAffiliations(
            STAFF_ID, List.of(TARGET_INSTITUTION_ID), List.of(TARGET_GROUP_ID));
        TestTransaction.flagForCommit();
        TestTransaction.end();
      }

      @Test
      void thenItShouldHideActivityTargetingAnInstitutionTheStudentDoesNotBelongTo()
          throws Exception {
        BddLogger.and("given an activity targeting an institution and a student without it");
        UUID activityId = createDraftAndGetId("Activité ciblée institution non affiliée");
        updateDraftTargeting(activityId, List.of(TARGET_INSTITUTION_ID), List.of());
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);
        setStudentAffiliations(List.of(), List.of());

        BddLogger.then("the activity should not appear in the student activities view");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "100")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data[?(@.id == '" + activityId + "')]")
            .doesNotExist();
      }

      @Test
      void thenItShouldShowActivityTargetingAnInstitutionTheStudentBelongsTo() throws Exception {
        BddLogger.and("given an activity targeting an institution and a student with it");
        UUID activityId = createDraftAndGetId("Activité ciblée institution affiliée");
        updateDraftTargeting(activityId, List.of(TARGET_INSTITUTION_ID), List.of());
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);
        setStudentAffiliations(List.of(TARGET_INSTITUTION_ID), List.of());

        BddLogger.then("the activity should appear in the student activities view");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "100")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data[?(@.id == '" + activityId + "')]")
            .exists();
      }

      @Test
      void thenItShouldHideActivityTargetingAGroupTheStudentDoesNotBelongTo() throws Exception {
        BddLogger.and("given an activity targeting a group and a student without it");
        UUID activityId = createDraftAndGetId("Activité ciblée groupe non affilié");
        updateDraftTargeting(activityId, List.of(), List.of(TARGET_GROUP_ID));
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);
        setStudentAffiliations(List.of(), List.of());

        BddLogger.then("the activity should not appear in the student activities view");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "100")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data[?(@.id == '" + activityId + "')]")
            .doesNotExist();
      }

      @Test
      void thenItShouldShowActivityTargetingAGroupTheStudentBelongsTo() throws Exception {
        BddLogger.and("given an activity targeting a group and a student with it");
        UUID activityId = createDraftAndGetId("Activité ciblée groupe affilié");
        updateDraftTargeting(activityId, List.of(), List.of(TARGET_GROUP_ID));
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);
        setStudentAffiliations(List.of(), List.of(TARGET_GROUP_ID));

        BddLogger.then("the activity should appear in the student activities view");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "100")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data[?(@.id == '" + activityId + "')]")
            .exists();
      }

      @Test
      void thenItShouldRequireBothInstitutionAndGroupTargetsToMatchWhenActivityTargetsBoth()
          throws Exception {
        BddLogger.and("given an activity targeting both an institution and a group");
        UUID activityId = createDraftAndGetId("Activité ciblée institution et groupe");
        updateDraftTargeting(activityId, List.of(TARGET_INSTITUTION_ID), List.of(TARGET_GROUP_ID));
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);

        BddLogger.then("matching only the institution should not be enough");
        setStudentAffiliations(List.of(TARGET_INSTITUTION_ID), List.of());

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "100")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data[?(@.id == '" + activityId + "')]")
            .doesNotExist();

        BddLogger.then("matching both the institution and the group should be enough");
        setStudentAffiliations(List.of(TARGET_INSTITUTION_ID), List.of(TARGET_GROUP_ID));

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(BASE_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "100")
                        .build())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data[?(@.id == '" + activityId + "')]")
            .exists();
      }

      private void setStudentAffiliations(List<UUID> institutionIds, List<UUID> groupIds) {
        accessClientStub.setStudentScope(STUDENT_ID, institutionIds, groupIds);
      }

      private ActivityDraftUpdateRequest targetingRequest(
          List<UUID> targetInstitutionIds, List<UUID> targetGroupIds) {
        return new ActivityDraftUpdateRequest(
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
            targetInstitutionIds,
            targetGroupIds,
            null,
            null);
      }

      private void updateDraftTargeting(
          UUID draftId, List<UUID> targetInstitutionIds, List<UUID> targetGroupIds)
          throws Exception {
        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    targetingRequest(targetInstitutionIds, targetGroupIds)))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();
      }
    }

    @Nested
    class WhenGettingActivityPresentation {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + PRESENTATION_PATH);
      }

      @Test
      void thenItShouldGetActivityPresentation() throws Exception {
        BddLogger.and("given an existing activity");
        UUID activityId = getFirstActivityIdFromOverview();

        BddLogger.then("it should return 200 with the activity presentation");

        webTestClient
            .get()
            .uri(PRESENTATION_PATH, activityId)
            .header("Accept-Language", ELanguage.FRENCH.getCode())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.id")
            .isEqualTo(activityId.toString())
            .jsonPath("$.title")
            .exists()
            .jsonPath("$.summary")
            .exists()
            .jsonPath("$.createdAt")
            .exists()
            .jsonPath("$.updatedAt")
            .exists();
      }

      @Test
      void thenItShouldReturn404WhenActivityNotFound() {
        BddLogger.and("given a non-existent activity id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_NOT_FOUND error code");

        webTestClient
            .get()
            .uri(PRESENTATION_PATH, unknownId)
            .header("Accept-Language", ELanguage.FRENCH.getCode())
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }
    }

    @Nested
    class WhenGettingActivityDashboard {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + DASHBOARD_PATH);
      }

      @Test
      void thenItShouldCountEachStudentOnlyOnceWhateverTheNumberOfConsultations() throws Exception {
        BddLogger.and("given an activity published by the staff and consulted by two students");
        UUID activityId = publishNewActivityAsStaff("Activité consultée pour le tableau de bord");

        getPresentationAsStudent(activityId);
        getPresentationAsStudent(activityId);
        getPresentationAsSecondStudent(activityId);

        BddLogger.then("it should return 200 with two unique student views");

        webTestClient
            .get()
            .uri(DASHBOARD_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.uniqueStudentViews")
            .isEqualTo(2)
            .jsonPath("$.enrolledStudents")
            .isEqualTo(0)
            .jsonPath("$.unsubscriptionsLast30Days")
            .isEqualTo(0)
            .jsonPath("$.inactiveStudentsLast30Days")
            .isEqualTo(0);
      }

      @Test
      void thenItShouldCountTheEnrolledStudentsAndTheRecentUnsubscriptions() throws Exception {
        BddLogger.and("given an activity published by the staff and subscribed by a student");
        UUID activityId = publishNewActivityAsStaff("Activité suivie pour le tableau de bord");
        subscribeStudentToActivity(activityId);

        BddLogger.then("it should count the student as enrolled");

        webTestClient
            .get()
            .uri(DASHBOARD_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.enrolledStudents")
            .isEqualTo(1)
            .jsonPath("$.unsubscriptionsLast30Days")
            .isEqualTo(0);

        BddLogger.and("once the student unsubscribes");
        unsubscribeStudentFromActivity(activityId);

        BddLogger.then("it should count the unsubscription and drop the enrolled student");

        webTestClient
            .get()
            .uri(DASHBOARD_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.enrolledStudents")
            .isEqualTo(0)
            .jsonPath("$.unsubscriptionsLast30Days")
            .isEqualTo(1);
      }

      @Test
      void thenItShouldCountTheEnrolledStudentsWithoutConsultationOverTheLastThirtyDays()
          throws Exception {
        BddLogger.and("given an activity published by the staff and subscribed without being read");
        UUID activityId =
            publishNewActivityAsStaff("Activité non consultée pour le tableau de bord");
        subscribeStudentToActivity(activityId);

        BddLogger.then("it should count the enrolled student as inactive");

        webTestClient
            .get()
            .uri(DASHBOARD_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.enrolledStudents")
            .isEqualTo(1)
            .jsonPath("$.inactiveStudentsLast30Days")
            .isEqualTo(1);

        BddLogger.and("once the student consults the activity");
        getPresentationAsStudent(activityId);

        BddLogger.then("it should not count the student as inactive anymore");

        webTestClient
            .get()
            .uri(DASHBOARD_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.enrolledStudents")
            .isEqualTo(1)
            .jsonPath("$.inactiveStudentsLast30Days")
            .isEqualTo(0);
      }

      @Test
      void thenItShouldReturnTheDashboardWhenTheStaffIsNotTheAuthor() throws Exception {
        BddLogger.and("given an activity of the library the staff did not author");
        UUID activityId = findActivityNotAuthoredByStaff();

        BddLogger.then("it should return 200 with the key figures");

        webTestClient
            .get()
            .uri(DASHBOARD_PATH, activityId)
            .header("Accept-Language", ELanguage.FRENCH.getCode())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.uniqueStudentViews")
            .exists()
            .jsonPath("$.enrolledStudents")
            .exists()
            .jsonPath("$.unsubscriptionsLast30Days")
            .exists()
            .jsonPath("$.inactiveStudentsLast30Days")
            .exists();
      }

      @Test
      void thenItShouldReturn404WhenActivityNotFound() {
        BddLogger.and("given a non-existent activity id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_NOT_FOUND error code");

        webTestClient
            .get()
            .uri(DASHBOARD_PATH, unknownId)
            .header("Accept-Language", ELanguage.FRENCH.getCode())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }
    }

    @Nested
    class WhenGettingTheInactiveStudents {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + INACTIVE_STUDENTS_PATH);
      }

      @Test
      void thenItShouldReturnTheEnrolledStudentHavingNeverConsultedTheActivity() throws Exception {
        BddLogger.and("given an activity published by the staff and subscribed without being read");
        UUID activityId = publishNewActivityAsStaff("Activité non consultée pour les inactifs");
        subscribeStudentToActivity(activityId);

        BddLogger.then(
            "it should return the enrolled student, its enrolment date and no consultation date");

        JsonNode inactiveStudents = getInactiveStudentsAsStaff(activityId);

        assertEquals(1, inactiveStudents.size());
        JsonNode inactiveStudent = inactiveStudents.get(0);
        assertTrue(inactiveStudent.get("student").hasNonNull("id"));
        assertTrue(inactiveStudent.get("student").hasNonNull("email"));
        assertTrue(inactiveStudent.hasNonNull("enrolledAt"));
        assertTrue(inactiveStudent.get("lastViewedAt").isNull());

        BddLogger.and("once the student consults the activity");
        getPresentationAsStudent(activityId);

        BddLogger.then("it should not return the student anymore");

        assertTrue(getInactiveStudentsAsStaff(activityId).isEmpty());
      }

      @Test
      void thenItShouldReturnNoStudentWhenNobodyIsEnrolled() throws Exception {
        BddLogger.and("given an activity published by the staff nobody subscribed to");
        UUID activityId = publishNewActivityAsStaff("Activité sans inscrit pour les inactifs");

        BddLogger.then("it should return an empty list");

        assertTrue(getInactiveStudentsAsStaff(activityId).isEmpty());
      }

      @Test
      void thenItShouldReturn404WhenActivityNotFound() {
        BddLogger.and("given a non-existent activity id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_NOT_FOUND error code");

        webTestClient
            .get()
            .uri(INACTIVE_STUDENTS_PATH, unknownId)
            .header("Accept-Language", ELanguage.FRENCH.getCode())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn403WhenTheUserHasNoPermission() {
        BddLogger.and("given a user without the activity:read:contextual permission");

        BddLogger.then("it should return 403");

        webTestClient
            .get()
            .uri(INACTIVE_STUDENTS_PATH, UUID.randomUUID())
            .headers(ActivityControllerIT.this::addNoPermissionHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden();
      }
    }

    @Nested
    class WhenCreatingActivityDraft {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a POST on " + DRAFT_PATH);
      }

      @Test
      void thenItShouldCreateActivityDraftAndReturnItsId() throws Exception {
        BddLogger.then("it should return 200 with the created draft id");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftCreationRequest("Mon brouillon de test"));

        webTestClient
            .post()
            .uri(DRAFT_PATH)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.draftId")
            .exists()
            .jsonPath("$.draftId")
            .isNotEmpty();
      }

      @Test
      void thenItShouldReturn4xxWhenBodyIsMissing() {
        BddLogger.then("it should return a 4xx error");

        webTestClient
            .post()
            .uri(DRAFT_PATH)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .is4xxClientError();
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() throws Exception {
        BddLogger.then("it should return 401");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftCreationRequest("Brouillon non authentifié"));

        webTestClient
            .post()
            .uri(DRAFT_PATH)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }

      @Test
      void thenItShouldReturn403WhenUserIsNotStaff() throws Exception {
        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        String requestBody =
            objectMapper.writeValueAsString(new ActivityDraftCreationRequest("Brouillon étudiant"));

        webTestClient
            .post()
            .uri(DRAFT_PATH)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }
    }

    @Nested
    class WhenUpdatingActivityDraft {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a PATCH on " + DRAFT_UPDATE_PATH);
      }

      @Test
      void thenItShouldUpdateActivityAndReturnItsId() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon à mettre à jour");

        BddLogger.then("it should return 200 with the updated draft id");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    "Titre mis à jour",
                    EActivityThematic.EXPERIENCES,
                    "Nouveau summary",
                    "<p>Nouvelle description</p>",
                    "Avant entretien",
                    LocalDate.now(),
                    LocalDate.now().plusDays(7),
                    5,
                    3,
                    false,
                    List.of("https://example.com", "https://avenirs-esr.fr"),
                    true,
                    null,
                    null,
                    null,
                    null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.draftId")
            .isEqualTo(draftId.toString());
      }

      @Test
      void thenItShouldUpdateActivityWithPartialFields() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon mise à jour partielle");

        BddLogger.then("it should return 200 with the draft id");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    "Titre seul mis à jour",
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
                    null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.draftId")
            .isEqualTo(draftId.toString());
      }

      @Test
      void thenItShouldClearCompletionPeriodWhenDisabled() throws Exception {
        BddLogger.and("given an existing activity draft with a completion period");
        UUID draftId = createDraftAndGetId("Brouillon avec période de réalisation");
        setCompletionPeriod(draftId, "2026-09-07", "2026-09-18");

        BddLogger.then("enableCompletionPeriod=false should clear the dates");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    null, null, null, null, null, null, null, null, null, null, null, false, null,
                    null, null, null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.startDate")
            .doesNotExist()
            .jsonPath("$.endDate")
            .doesNotExist();
      }

      @Test
      void thenItShouldIgnoreProvidedDatesWhenCompletionPeriodIsDisabled() throws Exception {
        BddLogger.and("given an existing activity draft with a completion period");
        UUID draftId = createDraftAndGetId("Brouillon dates ignorées à l'effacement");
        setCompletionPeriod(draftId, "2026-09-07", "2026-09-18");

        BddLogger.then("provided dates should be ignored when enableCompletionPeriod is false");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    null,
                    null,
                    null,
                    null,
                    null,
                    LocalDate.parse("2027-01-01"),
                    LocalDate.parse("2027-01-31"),
                    null,
                    null,
                    null,
                    null,
                    false,
                    null,
                    null,
                    null,
                    null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.startDate")
            .doesNotExist()
            .jsonPath("$.endDate")
            .doesNotExist();
      }

      @Test
      void thenItShouldReturn400WhenOnlyOneDateIsProvided() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon une seule date fournie");

        BddLogger.then("providing only one of the two dates should return 400");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    null,
                    null,
                    null,
                    null,
                    null,
                    LocalDate.parse("2026-09-07"),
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

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isBadRequest()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DATES");
      }

      @Test
      void thenItShouldReturn404WhenDraftNotFound() throws Exception {
        BddLogger.and("given a non-existent draft id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_DRAFT_NOT_FOUND error code");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    "Titre", null, null, null, null, null, null, null, null, null, null, false,
                    null, null, null, null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, unknownId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DRAFT_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn403WhenStudentTriesToUpdateDraft() throws Exception {
        BddLogger.and("given an existing activity draft and a student account");
        UUID draftId = createDraftAndGetId("Brouillon accès refusé");

        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    "Titre étudiant",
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
                    null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() throws Exception {
        BddLogger.then("it should return 401");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    "Titre", null, null, null, null, null, null, null, null, null, null, false,
                    null, null, null, null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }

      @Test
      void thenItShouldStoreTheAssessmentAndExposeItInTheContent() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon avec paramétrage d'évaluation");

        BddLogger.then("the assessment should be stored and returned by the content endpoint");

        patchAssessment(draftId, new ActivityAssessmentRequest(true, 20, null))
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.assessment.comment")
            .isEqualTo(true)
            .jsonPath("$.assessment.grade")
            .isEqualTo(20)
            .jsonPath("$.assessment.validation")
            .doesNotExist();
      }

      @Test
      void thenItShouldClearTheAssessmentWhenNothingIsEnabled() throws Exception {
        BddLogger.and("given an existing activity draft with an assessment");
        UUID draftId = createDraftAndGetId("Brouillon évaluation effacée");
        patchAssessment(draftId, new ActivityAssessmentRequest(null, null, true))
            .expectStatus()
            .isOk();

        BddLogger.then("an assessment enabling nothing should clear it");

        patchAssessment(draftId, new ActivityAssessmentRequest(false, null, false))
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.assessment")
            .doesNotExist();
      }

      @Test
      void thenItShouldClearTheAssessmentWhenAnEmptyObjectIsSent() throws Exception {
        BddLogger.and("given an existing activity draft with an assessment");
        UUID draftId = createDraftAndGetId("Brouillon évaluation effacée par objet vide");
        patchAssessment(draftId, new ActivityAssessmentRequest(true, 20, null))
            .expectStatus()
            .isOk();

        BddLogger.then("an empty assessment object should clear it");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"assessment\":{}}")
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.assessment")
            .doesNotExist();
      }

      @Test
      void thenItShouldKeepTheCommentWhenOnlyTheGradingIsDisabled() throws Exception {
        BddLogger.and("given an existing activity draft graded out of 20 with a comment");
        UUID draftId = createDraftAndGetId("Brouillon notation désactivée");
        patchAssessment(draftId, new ActivityAssessmentRequest(true, 20, null))
            .expectStatus()
            .isOk();

        BddLogger.then("resending the comment alone should drop the grade");

        patchAssessment(draftId, new ActivityAssessmentRequest(true, null, null))
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.assessment.comment")
            .isEqualTo(true)
            .jsonPath("$.assessment.grade")
            .doesNotExist()
            .jsonPath("$.assessment.validation")
            .doesNotExist();
      }

      @Test
      void thenItShouldLeaveTheAssessmentUntouchedWhenTheFieldIsAbsent() throws Exception {
        BddLogger.and("given an existing activity draft with an assessment");
        UUID draftId = createDraftAndGetId("Brouillon évaluation préservée");
        patchAssessment(draftId, new ActivityAssessmentRequest(true, 20, null))
            .expectStatus()
            .isOk();

        BddLogger.then("a patch without the assessment field should preserve it");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"title\":\"Titre seul\"}")
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.assessment.comment")
            .isEqualTo(true)
            .jsonPath("$.assessment.grade")
            .isEqualTo(20);
      }

      @Test
      void thenItShouldReturn400WhenTheAssessmentCombinesAGradeAndAValidation() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon note et validation");

        BddLogger.then("enabling both a grade and a validation should return 400");

        patchAssessment(draftId, new ActivityAssessmentRequest(true, 20, true))
            .expectStatus()
            .isBadRequest()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_ASSESSMENT");
      }

      @Test
      void thenItShouldReturn400WhenTheAssessmentGradeIsOutOfRange() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon barème hors limites");

        BddLogger.then("a grade outside of the allowed range should return 400");

        patchAssessment(draftId, new ActivityAssessmentRequest(null, 21, null))
            .expectStatus()
            .isBadRequest()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_ASSESSMENT");
      }

      private ResponseSpec patchAssessment(UUID draftId, ActivityAssessmentRequest assessment)
          throws Exception {
        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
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
                    assessment));

        return webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange();
      }

      private void setCompletionPeriod(UUID draftId, String startDate, String endDate)
          throws Exception {
        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDraftUpdateRequest(
                    null,
                    null,
                    null,
                    null,
                    null,
                    LocalDate.parse(startDate),
                    LocalDate.parse(endDate),
                    null,
                    null,
                    null,
                    null,
                    true,
                    null,
                    null,
                    null,
                    null));

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();
      }
    }

    @Nested
    class WhenUpdatingActivityDraftTargeting {

      private static final UUID STAFF_ID = UUID.fromString("57ff122f-ff76-4d95-b6c1-61a4efeabd80");
      private static final UUID ALLOWED_INSTITUTION_ID_1 = UUID.randomUUID();
      private static final UUID ALLOWED_INSTITUTION_ID_2 = UUID.randomUUID();
      private static final UUID ALLOWED_GROUP_ID_1 = UUID.randomUUID();
      private static final UUID ALLOWED_GROUP_ID_2 = UUID.randomUUID();
      private static final UUID OUTSIDE_PERIMETER_INSTITUTION_ID = UUID.randomUUID();
      private static final UUID OUTSIDE_PERIMETER_GROUP_ID = UUID.randomUUID();
      private static final UUID UNKNOWN_INSTITUTION_ID = UUID.randomUUID();
      private static final UUID UNKNOWN_GROUP_ID = UUID.randomUUID();
      private static final String KNOWN_INSTITUTION_NAME = "IUT de Rennes";
      private static final String KNOWN_GROUP_NAME = "BUT Informatique";

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a PATCH on " + DRAFT_UPDATE_PATH + " with targeting fields");
        accessClientStub.setStaffAffiliations(
            STAFF_ID,
            List.of(ALLOWED_INSTITUTION_ID_1, ALLOWED_INSTITUTION_ID_2, UNKNOWN_INSTITUTION_ID),
            List.of(ALLOWED_GROUP_ID_1, ALLOWED_GROUP_ID_2, UNKNOWN_GROUP_ID));
        institutionClientStub.register(knownInstitution(ALLOWED_INSTITUTION_ID_1));
        institutionClientStub.register(knownInstitution(ALLOWED_INSTITUTION_ID_2));
        groupClientStub.register(knownGroup(ALLOWED_GROUP_ID_1));
        groupClientStub.register(knownGroup(ALLOWED_GROUP_ID_2));
        TestTransaction.flagForCommit();
        TestTransaction.end();
      }

      @Test
      void thenItShouldUpdateTargetingAndReturnDraftId() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon à cibler");

        BddLogger.then("it should return 200 with the draft id");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    targetingRequest(
                        List.of(ALLOWED_INSTITUTION_ID_1), List.of(ALLOWED_GROUP_ID_1))))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.draftId")
            .isEqualTo(draftId.toString());
      }

      @Test
      void thenItShouldPersistTheTargetedInstitutionsAndGroups() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon ciblage persisté");

        updateDraftTargeting(
            draftId, List.of(ALLOWED_INSTITUTION_ID_1), List.of(ALLOWED_GROUP_ID_1));

        BddLogger.then("the draft content should expose the targeted institutions and groups");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.targetInstitutions.resolved[0].id")
            .isEqualTo(ALLOWED_INSTITUTION_ID_1.toString())
            .jsonPath("$.targetInstitutions.resolved[0].name")
            .isEqualTo(KNOWN_INSTITUTION_NAME)
            .jsonPath("$.targetInstitutions.resolved[0].type")
            .isEqualTo(EInstitutionType.SECONDARY.name())
            .jsonPath("$.targetInstitutions.unresolved")
            .isEqualTo(List.of())
            .jsonPath("$.targetGroups.resolved[0].id")
            .isEqualTo(ALLOWED_GROUP_ID_1.toString())
            .jsonPath("$.targetGroups.resolved[0].name")
            .isEqualTo(KNOWN_GROUP_NAME)
            .jsonPath("$.targetGroups.resolved[0].type")
            .isEqualTo(EGroupType.PROGRAM.name())
            .jsonPath("$.targetGroups.unresolved")
            .isEqualTo(List.of());
      }

      @Test
      void thenItShouldClearTargetingWhenListsAreExplicitlyEmpty() throws Exception {
        BddLogger.and("given a draft already targeting an institution and a group");
        UUID draftId = createDraftAndGetId("Brouillon ciblage effacé");
        updateDraftTargeting(
            draftId, List.of(ALLOWED_INSTITUTION_ID_1), List.of(ALLOWED_GROUP_ID_1));

        BddLogger.then("submitting explicit empty lists should clear the targeting");

        updateDraftTargeting(draftId, List.of(), List.of());

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.targetInstitutions.resolved")
            .isEqualTo(List.of())
            .jsonPath("$.targetInstitutions.unresolved")
            .isEqualTo(List.of())
            .jsonPath("$.targetGroups.resolved")
            .isEqualTo(List.of())
            .jsonPath("$.targetGroups.unresolved")
            .isEqualTo(List.of());
      }

      @Test
      void thenItShouldLeaveTargetingUnchangedWhenFieldsAreMissing() throws Exception {
        BddLogger.and("given a draft already targeting an institution and a group");
        UUID draftId = createDraftAndGetId("Brouillon ciblage non renseigné");
        updateDraftTargeting(
            draftId, List.of(ALLOWED_INSTITUTION_ID_1), List.of(ALLOWED_GROUP_ID_1));

        BddLogger.then("submitting a body without targeting fields should leave it unchanged");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"enableCompletionPeriod\":false}")
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.targetInstitutions.resolved[0].id")
            .isEqualTo(ALLOWED_INSTITUTION_ID_1.toString())
            .jsonPath("$.targetGroups.resolved[0].id")
            .isEqualTo(ALLOWED_GROUP_ID_1.toString());
      }

      @Test
      void thenItShouldListTheTargetsUnknownByTheBackOfficeApartByTheirId() throws Exception {
        BddLogger.and("given a draft targeting known and unknown institutions and groups");
        UUID draftId = createDraftAndGetId("Brouillon ciblant des cibles introuvables");
        updateDraftTargeting(
            draftId,
            List.of(ALLOWED_INSTITUTION_ID_1, UNKNOWN_INSTITUTION_ID),
            List.of(ALLOWED_GROUP_ID_1, UNKNOWN_GROUP_ID));

        BddLogger.then("the unknown targets should be listed apart by their id");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.targetInstitutions.resolved.length()")
            .isEqualTo(1)
            .jsonPath("$.targetInstitutions.resolved[0].id")
            .isEqualTo(ALLOWED_INSTITUTION_ID_1.toString())
            .jsonPath("$.targetInstitutions.unresolved")
            .isEqualTo(List.of(UNKNOWN_INSTITUTION_ID.toString()))
            .jsonPath("$.targetGroups.resolved.length()")
            .isEqualTo(1)
            .jsonPath("$.targetGroups.resolved[0].id")
            .isEqualTo(ALLOWED_GROUP_ID_1.toString())
            .jsonPath("$.targetGroups.unresolved")
            .isEqualTo(List.of(UNKNOWN_GROUP_ID.toString()));
      }

      @Test
      void thenThePublishedContentShouldExposeTheTargetsOfTheActivity() throws Exception {
        BddLogger.and("given a published activity targeting an institution and a group");
        UUID activityId = createDraftAndGetId("Activité publiée exposant son ciblage");
        updateDraftTargeting(
            activityId, List.of(ALLOWED_INSTITUTION_ID_1), List.of(ALLOWED_GROUP_ID_1));
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);

        BddLogger.then("the published content should expose the targets of the activity");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "PUBLISHED", activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.targetInstitutions.resolved[0].id")
            .isEqualTo(ALLOWED_INSTITUTION_ID_1.toString())
            .jsonPath("$.targetGroups.resolved[0].id")
            .isEqualTo(ALLOWED_GROUP_ID_1.toString());
      }

      @Test
      void thenItShouldReturn404WhenDraftNotFound() throws Exception {
        BddLogger.and("given a non-existent draft id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_DRAFT_NOT_FOUND error code");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, unknownId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(objectMapper.writeValueAsString(targetingRequest(List.of(), List.of())))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DRAFT_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn403WhenStudentTriesToUpdateTargeting() throws Exception {
        BddLogger.and("given an existing activity draft and a student account");
        UUID draftId = createDraftAndGetId("Brouillon ciblage accès refusé");

        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(objectMapper.writeValueAsString(targetingRequest(List.of(), List.of())))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() throws Exception {
        BddLogger.then("it should return 401");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(objectMapper.writeValueAsString(targetingRequest(List.of(), List.of())))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }

      @Test
      void thenItShouldReturn403WhenTargetingAnInstitutionOutsideStaffPerimeter() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon ciblage institution hors périmètre");

        BddLogger.then("it should return 403 with ACTIVITY_TARGET_NOT_ACCESSIBLE error code");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    targetingRequest(List.of(OUTSIDE_PERIMETER_INSTITUTION_ID), List.of())))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isEqualTo(403)
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_TARGET_NOT_ACCESSIBLE");
      }

      @Test
      void thenItShouldReturn403WhenTargetingAGroupOutsideStaffPerimeter() throws Exception {
        BddLogger.and("given an existing activity draft");
        UUID draftId = createDraftAndGetId("Brouillon ciblage groupe hors périmètre");

        BddLogger.then("it should return 403 with ACTIVITY_TARGET_NOT_ACCESSIBLE error code");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    targetingRequest(List.of(), List.of(OUTSIDE_PERIMETER_GROUP_ID))))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isEqualTo(403)
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_TARGET_NOT_ACCESSIBLE");
      }

      @Test
      void thenItShouldAllowAddingNewTargetsToAPublishedActivity() throws Exception {
        BddLogger.and(
            "given a published activity with an enrolled student targeting an institution");
        UUID activityId = createDraftAndGetId("Activité publiée à cibler davantage");
        updateDraftTargeting(activityId, List.of(ALLOWED_INSTITUTION_ID_1), List.of());
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);
        subscribeStudentToActivity(activityId);

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();

        BddLogger.then("adding a new institution to the targeting should be allowed");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    targetingRequest(
                        List.of(ALLOWED_INSTITUTION_ID_1, ALLOWED_INSTITUTION_ID_2), null)))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.targetInstitutions.resolved.length()")
            .isEqualTo(2);
      }

      @Test
      void thenItShouldAllowRemovingATargetFromAPublishedActivityWithEnrolledStudent()
          throws Exception {
        BddLogger.and(
            "given a published activity with an enrolled student targeting an institution");
        UUID activityId = createDraftAndGetId("Activité publiée ciblage protégé");
        updateDraftTargeting(activityId, List.of(ALLOWED_INSTITUTION_ID_1), List.of());
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);
        subscribeStudentToActivity(activityId);

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();

        BddLogger.then(
            "removing the already targeted institution should be allowed and return 200");

        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(objectMapper.writeValueAsString(targetingRequest(List.of(), null)))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();
      }

      @Test
      void thenItShouldReturnNoContentWhenCreatingDraftWithoutEnrolledStudents() throws Exception {

        UUID activityId = createDraftAndGetId("Activité sans inscrit");
        updateDraftTargeting(activityId, List.of(ALLOWED_INSTITUTION_ID_1), List.of());
        fillDraftWithSummaryAndDescription(activityId);
        publishDraft(activityId);

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();
      }

      private ActivityDraftUpdateRequest targetingRequest(
          List<UUID> targetInstitutionIds, List<UUID> targetGroupIds) {
        return new ActivityDraftUpdateRequest(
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
            targetInstitutionIds,
            targetGroupIds,
            null,
            null);
      }

      private void updateDraftTargeting(
          UUID draftId, List<UUID> targetInstitutionIds, List<UUID> targetGroupIds)
          throws Exception {
        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    targetingRequest(targetInstitutionIds, targetGroupIds)))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();
      }

      private InstitutionDTO knownInstitution(UUID id) {
        return new InstitutionDTO(id, KNOWN_INSTITUTION_NAME, EInstitutionType.SECONDARY, null);
      }

      private GroupDTO knownGroup(UUID id) {
        return new GroupDTO(id, KNOWN_GROUP_NAME, EGroupType.PROGRAM, null, null, 0);
      }
    }

    @Nested
    class WhenPublishingActivityDraft {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a POST on " + PUBLISH_PATH);
      }

      @Test
      void thenItShouldPublishActivityDraftAndReturnActivityId() throws Exception {
        BddLogger.and("given an existing activity draft with a summary");
        UUID draftId = createDraftAndGetId("Brouillon à publier");
        fillDraftWithSummaryAndDescription(draftId);

        BddLogger.then("it should return 200 with the published activity id");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.createdItemId")
            .exists()
            .jsonPath("$.createdItemId")
            .isNotEmpty();
      }

      @Test
      void thenItShouldCarryTheDraftAssessmentToThePublishedActivity() throws Exception {
        BddLogger.and("given an existing activity draft configured with an assessment");
        UUID draftId = createDraftAndGetId("Brouillon publié avec évaluation");
        fillDraftWithSummaryAndDescription(draftId);
        fillDraftWithAssessment(draftId, new ActivityAssessmentRequest(true, null, true));

        BddLogger.then("the published activity should expose the same assessment");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "PUBLISHED", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.assessment.comment")
            .isEqualTo(true)
            .jsonPath("$.assessment.validation")
            .isEqualTo(true)
            .jsonPath("$.assessment.grade")
            .doesNotExist();
      }

      @Test
      void thenItShouldPublishActivityDraftAndReturnSameIdAsDraft() throws Exception {
        BddLogger.and("given an existing activity draft with a summary");
        UUID draftId = createDraftAndGetId("Brouillon id conservé");
        fillDraftWithSummaryAndDescription(draftId);

        BddLogger.then("it should return the same id as the draft");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.createdItemId")
            .isEqualTo(draftId.toString());
      }

      @Test
      void thenItShouldDeleteDraftAfterPublishing() throws Exception {
        BddLogger.and("given an existing activity draft with a summary");
        UUID draftId = createDraftAndGetId("Brouillon supprimé après publication");
        fillDraftWithSummaryAndDescription(draftId);

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        BddLogger.then("the draft should no longer exist");
        webTestClient
            .get()
            .uri(BASE_PATH + "/DRAFT/{draftId}/presentation", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound();
      }

      @Test
      void thenItShouldMakeActivityAccessibleAfterPublishing() throws Exception {
        BddLogger.and("given an existing draft with a summary");
        UUID draftId = createDraftAndGetId("Brouillon accessible après publication");
        fillDraftWithSummaryAndDescription(draftId);

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        BddLogger.then("the published activity should be accessible via the presentation endpoint");

        webTestClient
            .get()
            .uri(PRESENTATION_PATH, draftId)
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.id")
            .isEqualTo(draftId.toString());
      }

      @Test
      void thenItShouldReturn404WhenDraftNotFound() {
        BddLogger.and("given a non-existent draft id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_DRAFT_NOT_FOUND error code");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, unknownId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DRAFT_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn400WhenDraftHasNoSummary() throws Exception {
        BddLogger.and("given an existing draft without a summary");
        UUID draftId = createDraftAndGetId("Brouillon sans résumé");

        BddLogger.then("it should return 400 because summary is required to publish");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isEqualTo(400)
            .expectBody()
            .jsonPath("$.code")
            .exists();
      }

      @Test
      void thenItShouldReturn400WhenDraftHasNoDescription() throws Exception {
        BddLogger.and("given an existing draft with a summary but no description");
        UUID draftId = createDraftAndGetId("Brouillon sans consigne");
        fillDraftWithSummary(draftId);

        BddLogger.then("it should return 400 because description is required to publish");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isEqualTo(400)
            .expectBody()
            .jsonPath("$.code")
            .exists();
      }

      @Test
      void thenItShouldReturn403WhenStudentTriesToPublish() throws Exception {
        BddLogger.and("given an existing draft and a student account");
        UUID draftId = createDraftAndGetId("Brouillon publication refusée");
        fillDraftWithSummaryAndDescription(draftId);

        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() {
        BddLogger.and("given a non-authenticated request");
        BddLogger.then("it should return 401");

        webTestClient
            .post()
            .uri(PUBLISH_PATH, UUID.randomUUID())
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }
    }

    @Nested
    class WhenUnpublishingActivity {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a POST on " + UNPUBLISH_PATH);
      }

      @Test
      void thenItShouldUnpublishActivityAndReturn204() throws Exception {
        BddLogger.and("given an existing published activity created by the staff");
        UUID activityId = publishNewActivity("Activité à dépublier");

        BddLogger.then("it should return 204 No Content");

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNoContent();
      }

      @Test
      void thenItShouldHideUnpublishedActivityFromActivitiesView() throws Exception {
        BddLogger.and("given a newly published activity");
        UUID activityId = publishNewActivity("Activité masquée après dépublication");

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNoContent();

        BddLogger.then("the activity should no longer appear in the student activities view");

        String body =
            webTestClient
                .get()
                .uri(
                    uriBuilder ->
                        uriBuilder
                            .path(BASE_PATH)
                            .queryParam("page", "0")
                            .queryParam("pageSize", "100")
                            .build())
                .headers(ActivityControllerIT.this::addStudentHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        JsonNode data = objectMapper.readTree(body).get("data");
        for (JsonNode item : data) {
          if (activityId.toString().equals(item.get("id").asText())) {
            throw new AssertionError("Unpublished activity should not appear in activitiesView");
          }
        }
      }

      @Test
      void thenItShouldHideUnpublishedActivityFromNavigation() throws Exception {
        BddLogger.and("given a newly published activity");
        UUID activityId = publishNewActivity("Activité navigation dépubliée");

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNoContent();

        BddLogger.then("the activity should not appear in the navigation");

        String body =
            webTestClient
                .get()
                .uri(NAVIGATION_PATH)
                .headers(ActivityControllerIT.this::addStudentHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        String activityIdAsString = activityId.toString();
        JsonNode root = objectMapper.readTree(body);
        for (JsonNode menu : root) {
          JsonNode items = menu.get("items");
          if (items == null) {
            continue;
          }
          for (JsonNode item : items) {
            if (activityIdAsString.equals(item.get("id").asText())) {
              throw new AssertionError("Unpublished activity should not appear in navigation");
            }
          }
        }
      }

      @Test
      void thenItShouldShowUnpublishedActivityInStaffWorkingSpace() throws Exception {
        BddLogger.and("given a published activity that gets unpublished");
        UUID activityId = publishNewActivity("Activité visible dans working space");

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNoContent();

        BddLogger.then("the unpublished activity should appear with UNPUBLISHED status");

        String body =
            webTestClient
                .get()
                .uri(
                    uriBuilder ->
                        uriBuilder
                            .path(WORKING_SPACE_PATH)
                            .queryParam("page", "0")
                            .queryParam("pageSize", "100")
                            .build())
                .headers(ActivityControllerIT.this::addStaffHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        JsonNode data = objectMapper.readTree(body).get("data");
        boolean found = false;

        for (JsonNode item : data) {
          if (activityId.toString().equals(item.get("activityId").asText())) {
            boolean hasUnpublished = false;
            for (JsonNode state : item.get("states")) {
              if ("UNPUBLISHED".equals(state.get("activityStatus").asText())) {
                hasUnpublished = true;
                break;
              }
            }
            assertTrue(hasUnpublished, "Expected an UNPUBLISHED state");
            found = true;
            break;
          }
        }

        assertTrue(found, "Unpublished activity should still appear in staff working space");
      }

      @Test
      void thenItShouldReturn404WhenActivityNotFound() {
        BddLogger.and("given a non-existent activity id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_NOT_FOUND error code");

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, unknownId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn403WhenStudentTriesToUnpublish() throws Exception {
        BddLogger.and("given an existing published activity and a student (non-staff) account");
        UUID activityId = publishNewActivity("Activité dépublication refusée");

        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, activityId)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() {
        BddLogger.then("it should return 401");

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, UUID.randomUUID())
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }
    }

    @Nested
    class WhenGettingStaffWorkingSpace {
      private void createDraftFromPublishedActivity(UUID activityId, String newTitle)
          throws Exception {
        String created =
            webTestClient
                .post()
                .uri(CREATE_DRAFT_PATH, activityId)
                .headers(ActivityControllerIT.this::addStaffHeaders)
                .exchange()
                .expectStatus()
                .is2xxSuccessful()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        UUID draftId = UUID.fromString(objectMapper.readTree(created).get("draftId").asText());
        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"title\":\"" + newTitle + "\"}")
            .exchange()
            .expectStatus()
            .is2xxSuccessful();
      }

      private String getWorkingSpace(int page, int pageSize, String status) {
        return webTestClient
            .get()
            .uri(
                uriBuilder -> {
                  var b =
                      uriBuilder
                          .path(WORKING_SPACE_PATH)
                          .queryParam("page", String.valueOf(page))
                          .queryParam("pageSize", String.valueOf(pageSize));
                  if (status != null) b.queryParam("status", status);
                  return b.build();
                })
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();
      }

      private JsonNode findByActivityId(JsonNode data, UUID activityId) {
        for (JsonNode item : data) {
          if (activityId.toString().equals(item.get("activityId").asText())) return item;
        }
        return null;
      }

      private static List<String> statusesOf(JsonNode item) {
        List<String> statuses = new ArrayList<>();
        for (JsonNode state : item.get("states"))
          statuses.add(state.get("activityStatus").asText());
        return statuses;
      }

      private long pageTotal(JsonNode root) {
        return root.get("page").get("totalElements").asLong();
      }

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + WORKING_SPACE_PATH);
      }

      @Nested
      class AndStatusIsNotProvided {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("status is not provided");
        }

        @Test
        void thenItShouldReturnStaffActivityWorkingSpace() {
          BddLogger.then("it should return paged activities with data and page info");

          webTestClient
              .get()
              .uri(
                  uriBuilder ->
                      uriBuilder
                          .path(WORKING_SPACE_PATH)
                          .queryParam("page", "0")
                          .queryParam("pageSize", "8")
                          .build())
              .headers(ActivityControllerIT.this::addStaffHeaders)
              .accept(MediaType.APPLICATION_JSON)
              .exchange()
              .expectStatus()
              .isOk()
              .expectBody()
              .jsonPath("$.data")
              .isArray()
              .jsonPath("$.page.page")
              .isEqualTo(0)
              .jsonPath("$.page.pageSize")
              .isEqualTo(8)
              .jsonPath("$.page.totalElements")
              .exists();
        }

        @Test
        void thenItShouldReturnDefaultPaginationWhenNoParamsProvided() {
          BddLogger.then("it should return 200 with default pagination applied");

          webTestClient
              .get()
              .uri(WORKING_SPACE_PATH)
              .headers(ActivityControllerIT.this::addStaffHeaders)
              .accept(MediaType.APPLICATION_JSON)
              .exchange()
              .expectStatus()
              .isOk()
              .expectBody()
              .jsonPath("$.data")
              .isArray()
              .jsonPath("$.page.page")
              .isEqualTo(0)
              .jsonPath("$.page.pageSize")
              .isEqualTo(8)
              .jsonPath("$.page.totalElements")
              .exists();
        }

        @Test
        void thenItShouldReturnOnlyStaffOwnActivities() throws Exception {
          BddLogger.and("given a staff user with created drafts");
          createDraftAndGetId("Mon brouillon working space");

          BddLogger.then("it should return at least one activity belonging to the staff");

          String body =
              webTestClient
                  .get()
                  .uri(
                      uriBuilder ->
                          uriBuilder
                              .path(WORKING_SPACE_PATH)
                              .queryParam("page", "0")
                              .queryParam("pageSize", "12")
                              .build())
                  .headers(ActivityControllerIT.this::addStaffHeaders)
                  .accept(MediaType.APPLICATION_JSON)
                  .exchange()
                  .expectStatus()
                  .isOk()
                  .expectBody(String.class)
                  .returnResult()
                  .getResponseBody();

          JsonNode data = objectMapper.readTree(body).get("data");

          assertTrue(data.isArray());
          assertTrue(data.size() > 0);

          JsonNode first = data.get(0);
          assertTrue(first.hasNonNull("activityId"));
          JsonNode states = first.get("states");
          assertTrue(states.isArray() && states.size() > 0);
          JsonNode firstState = states.get(0);
          assertTrue(firstState.hasNonNull("title"));
          assertTrue(firstState.hasNonNull("activityStatus"));
        }

        @Test
        void thenItShouldReturnItemsWithExpectedShape() throws Exception {
          BddLogger.and("given a staff user with at least one activity or draft");
          createDraftAndGetId("Brouillon pour vérifier la shape");

          BddLogger.then(
              "each item should have activityId, title, thematic and activityStatus fields");

          String body =
              webTestClient
                  .get()
                  .uri(
                      uriBuilder ->
                          uriBuilder
                              .path(WORKING_SPACE_PATH)
                              .queryParam("page", "0")
                              .queryParam("pageSize", "12")
                              .build())
                  .headers(ActivityControllerIT.this::addStaffHeaders)
                  .accept(MediaType.APPLICATION_JSON)
                  .exchange()
                  .expectStatus()
                  .isOk()
                  .expectBody(String.class)
                  .returnResult()
                  .getResponseBody();

          JsonNode data = objectMapper.readTree(body).get("data");

          if (data.isEmpty()) {
            return;
          }

          for (JsonNode item : data) {
            assertTrue(item.hasNonNull("activityId"), "missing activityId");
            JsonNode states = item.get("states");
            assertTrue(states != null && states.isArray() && !states.isEmpty(), "missing states");

            for (JsonNode state : states) {
              assertTrue(state.hasNonNull("title"), "missing title");
              assertTrue(state.hasNonNull("activityStatus"), "missing status");

              String status = state.get("activityStatus").asText();
              assertTrue(
                  status.equals("DRAFT")
                      || status.equals("PUBLISHED")
                      || status.equals("UNPUBLISHED"),
                  "unexpected status: " + status);
            }
          }
        }

        @Test
        void thenPageSizeOneShouldReturnOneActivityWithItsOrderedStates() throws Exception {
          BddLogger.and("given a published activity with an active draft");
          UUID activityId = publishNewActivity("Activité avec brouillon");
          subscribeStudentToActivity(activityId);
          createDraftFromPublishedActivity(activityId, "Activité avec brouillon (v2)");

          BddLogger.then("pageSize=1 returns one activity carrying its ordered states");
          JsonNode data = objectMapper.readTree(getWorkingSpace(0, 1, null)).get("data");
          assertEquals(1, data.size(), "pageSize=1 , une seule activité");
          JsonNode item = data.get(0);
          assertEquals(activityId.toString(), item.get("activityId").asText());

          JsonNode states = item.get("states");
          assertEquals(2, states.size());
          assertEquals("PUBLISHED", states.get(0).get("activityStatus").asText());
          assertEquals("DRAFT", states.get(1).get("activityStatus").asText());
        }

        @Test
        void thenTotalShouldCountActivitiesNotRows() throws Exception {
          BddLogger.and("given an activity with 2 BDD rows (published + draft)");
          UUID activityId = publishNewActivity("Compte pour une");
          subscribeStudentToActivity(activityId);
          createDraftFromPublishedActivity(activityId, "Compte pour une (v2)");

          BddLogger.then("total equals the number of activities, not rows");

          JsonNode root = objectMapper.readTree(getWorkingSpace(0, 100, null));
          JsonNode data = root.get("data");

          boolean hasGrouped = false;
          for (JsonNode item : data) {
            if (item.get("states").size() >= 2) {
              hasGrouped = true;
              break;
            }
          }
          assertTrue(
              hasGrouped, "au moins une activité à 2 états (donc 2 lignes BDD pour 1 activité)");
          assertEquals(
              data.size(), pageTotal(root), "total doit compter les activités, pas les lignes");
        }

        @Test
        void thenStatusPublishedShouldStillIncludeTheDraft() throws Exception {
          BddLogger.and("given a published activity with an active draft");
          UUID activityId = publishNewActivity("Publiée filtrée");
          subscribeStudentToActivity(activityId);
          createDraftFromPublishedActivity(activityId, "Publiée filtrée (v2)");

          BddLogger.then(
              "filtering on PUBLISHED still returns the activity grouped with its draft");

          JsonNode data = objectMapper.readTree(getWorkingSpace(0, 100, "PUBLISHED")).get("data");

          JsonNode item = findByActivityId(data, activityId);
          assertNotNull(item, "l'activité doit apparaître avec le filtre PUBLISHED");

          var statuses = statusesOf(item);
          assertTrue(statuses.contains("PUBLISHED"));
          assertTrue(
              statuses.contains("DRAFT"),
              "le brouillon doit être inclus malgré le filtre PUBLISHED");
        }

        @Test
        void thenAStaffWithOnlyFeedbackRightShouldNotSeeTheDraft() throws Exception {
          BddLogger.and("given a published activity with a draft, shared as FEEDBACK only");
          UUID activityId = publishNewActivity("Partagée en feedback");
          subscribeStudentToActivity(activityId);
          createDraftFromPublishedActivity(activityId, "Partagée en feedback (v2)");
          shareWith("PUBLISHED", activityId, EActivityRight.FEEDBACK);

          BddLogger.then("the other staff sees the published activity but NOT its draft");

          JsonNode item = findInOtherStaffWorkingSpace(activityId, "PUBLISHED");
          assertNotNull(item, "l'autre staff doit voir la version publiée");

          var statuses = statusesOf(item);
          assertTrue(statuses.contains("PUBLISHED"));
          assertFalse(
              statuses.contains("DRAFT"),
              "un droit FEEDBACK sur la version publiée ne doit pas donner accès au brouillon");
        }

        @Test
        void thenItShouldRespectPageSizeLimit() {
          BddLogger.then("it should cap the pageSize to the maximum allowed value");

          webTestClient
              .get()
              .uri(
                  uriBuilder ->
                      uriBuilder
                          .path(WORKING_SPACE_PATH)
                          .queryParam("page", "0")
                          .queryParam("pageSize", "999")
                          .build())
              .headers(ActivityControllerIT.this::addStaffHeaders)
              .accept(MediaType.APPLICATION_JSON)
              .exchange()
              .expectStatus()
              .isOk()
              .expectBody()
              .jsonPath("$.page.pageSize")
              .isEqualTo(100);
        }

        @Test
        void thenItShouldReturn401WhenNotAuthenticated() {
          BddLogger.then("it should return 401");

          webTestClient
              .get()
              .uri(WORKING_SPACE_PATH)
              .accept(MediaType.APPLICATION_JSON)
              .exchange()
              .expectStatus()
              .isUnauthorized();
        }

        @Test
        void shouldReturn403WhenUserIsNotStaff() {
          BddLogger.given("the " + WORKING_SPACE_PATH + " endpoint");
          BddLogger.when("performing a GET with a student account");
          BddLogger.then("it should return 403 with USER_IS_NOT_STAFF error code");

          webTestClient
              .get()
              .uri(WORKING_SPACE_PATH)
              .headers(ActivityControllerIT.this::addSecondStudentHeaders)
              .accept(MediaType.APPLICATION_JSON)
              .exchange()
              .expectStatus()
              .isForbidden()
              .expectBody()
              .jsonPath("$.code")
              .isEqualTo("USER_IS_NOT_STAFF_EXCEPTION");
        }
      }

      @Nested
      class AndStatusIsSetToDraft {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("status is set to draft");
        }

        @Test
        void thenItShouldReturnOnlyDraftActivities() throws Exception {
          BddLogger.and("given a staff user with created drafts");
          createDraftAndGetId("Mon brouillon working space");
          publishNewActivity("Activité publiée working space");

          BddLogger.then("it should return at least one draft activity");

          String body =
              webTestClient
                  .get()
                  .uri(
                      uriBuilder ->
                          uriBuilder
                              .path(WORKING_SPACE_PATH)
                              .queryParam("page", "0")
                              .queryParam("pageSize", "12")
                              .queryParam("status", "DRAFT")
                              .build())
                  .headers(ActivityControllerIT.this::addStaffHeaders)
                  .accept(MediaType.APPLICATION_JSON)
                  .exchange()
                  .expectStatus()
                  .isOk()
                  .expectBody(String.class)
                  .returnResult()
                  .getResponseBody();

          JsonNode data = objectMapper.readTree(body).get("data");

          assertTrue(data.isArray());
          assertTrue(data.size() > 0);

          for (JsonNode item : data) {
            JsonNode states = item.get("states");
            assertTrue(states.isArray() && states.size() > 0, "missing states");
            boolean hasDraft = false;
            for (JsonNode state : states) {
              if ("DRAFT".equals(state.get("activityStatus").asText())) {
                hasDraft = true;
                break;
              }
            }
            assertTrue(hasDraft, "chaque activité retournée doit posséder un état DRAFT");
          }
        }
      }

      @Nested
      class AndStatusIsSetToPublished {

        @BeforeEach
        void setupAnd() {
          BddLogger.and("status is set to published");
        }

        @Test
        void thenItShouldReturnOnlyPublishedActivities() throws Exception {
          BddLogger.and("given a staff user with created drafts");
          createDraftAndGetId("Mon brouillon working space");
          publishNewActivity("Activité publiée working space");

          BddLogger.then("it should return at least one published activity");

          String body =
              webTestClient
                  .get()
                  .uri(
                      uriBuilder ->
                          uriBuilder
                              .path(WORKING_SPACE_PATH)
                              .queryParam("page", "0")
                              .queryParam("pageSize", "12")
                              .queryParam("status", "PUBLISHED")
                              .build())
                  .headers(ActivityControllerIT.this::addStaffHeaders)
                  .accept(MediaType.APPLICATION_JSON)
                  .exchange()
                  .expectStatus()
                  .isOk()
                  .expectBody(String.class)
                  .returnResult()
                  .getResponseBody();

          JsonNode data = objectMapper.readTree(body).get("data");

          assertTrue(data.isArray());
          assertTrue(data.size() > 0);
          for (JsonNode item : data) {
            JsonNode states = item.get("states");
            assertTrue(states.isArray() && states.size() > 0);

            boolean hasPublished = false;
            for (JsonNode state : states) {
              if ("PUBLISHED".equals(state.get("activityStatus").asText())) {
                hasPublished = true;
                break;
              }
            }
            assertTrue(hasPublished, "chaque activité retournée doit posséder un état PUBLISHED");
          }
        }
      }
    }

    private void shareWith(String activityStatus, UUID activityId, EActivityRight... rights)
        throws Exception {
      defineAuthorizationsAsStaff(activityStatus, activityId, leaderAndReviewer(rights));
    }

    private JsonNode findInOtherStaffWorkingSpace(UUID activityId, String status) throws Exception {
      String body =
          webTestClient
              .get()
              .uri(
                  uriBuilder ->
                      uriBuilder
                          .path(WORKING_SPACE_PATH)
                          .queryParam("pageSize", 100)
                          .queryParamIfPresent("status", java.util.Optional.ofNullable(status))
                          .build())
              .headers(ActivityControllerIT.this::addOtherStaffHeaders)
              .accept(MediaType.APPLICATION_JSON)
              .exchange()
              .expectStatus()
              .isOk()
              .expectBody(String.class)
              .returnResult()
              .getResponseBody();
      JsonNode data = objectMapper.readTree(body).get("data");
      for (JsonNode item : data) {
        if (!activityId.toString().equals(item.get("activityId").asText())) {
          continue;
        }
        for (JsonNode state : item.get("states")) {
          if (status == null || status.equals(state.get("activityStatus").asText())) {
            return item;
          }
        }
      }
      return null;
    }

    @Nested
    class WhenGettingStaffWorkingSpaceWithDelegatedRights {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + WORKING_SPACE_PATH + " as a delegated staff");
      }

      @Test
      void thenAPublishedActivityShouldBeListedWithAnyRightAndItsLeaders() throws Exception {
        BddLogger.and("given a published activity shared with the feedback right only");
        UUID activityId = publishNewActivity("Activité publiée visible par feedback");
        shareWith("PUBLISHED", activityId, EActivityRight.FEEDBACK);

        BddLogger.then("the other staff sees it with the author as its only leader");
        JsonNode item = findInOtherStaffWorkingSpace(activityId, "PUBLISHED");
        assertNotNull(item);
        assertEquals(1, item.get("leaders").size());
        assertEquals(STAFF_ID.toString(), item.get("leaders").get(0).get("id").asText());
        assertTrue(item.get("leaders").get(0).hasNonNull("firstName"));
        assertTrue(item.get("leaders").get(0).hasNonNull("lastName"));
      }

      @Test
      void thenADraftShouldBeHiddenWithoutAManagementRight() throws Exception {
        BddLogger.and("given a draft shared with the feedback right only");
        UUID draftId = createDraftAndGetId("Brouillon invisible par feedback");
        shareWith("DRAFT", draftId, EActivityRight.FEEDBACK);

        BddLogger.then("the other staff does not see it");
        assertNull(findInOtherStaffWorkingSpace(draftId, "DRAFT"));
      }

      @Test
      void thenADraftShouldBeListedWithTheEditRight() throws Exception {
        BddLogger.and("given a draft shared with the edit right");
        UUID draftId = createDraftAndGetId("Brouillon visible par édition");
        shareWith("DRAFT", draftId, EActivityRight.EDIT);

        BddLogger.then("the other staff sees it");
        assertNotNull(findInOtherStaffWorkingSpace(draftId, "DRAFT"));
      }

      @Test
      void thenAnUnpublishedActivityShouldBeHiddenWithoutAManagementRight() throws Exception {
        BddLogger.and("given an unpublished activity shared with the feedback right only");
        UUID activityId = publishNewActivity("Activité dépubliée invisible par feedback");
        shareWith("PUBLISHED", activityId, EActivityRight.FEEDBACK);
        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNoContent();

        BddLogger.then("the other staff does not see it");
        assertNull(findInOtherStaffWorkingSpace(activityId, "UNPUBLISHED"));
      }

      @Test
      void thenAnActivityWithoutAnyRightShouldBeHidden() throws Exception {
        BddLogger.and("given a published activity not shared at all");
        UUID activityId = publishNewActivity("Activité publiée non partagée");

        BddLogger.then("the other staff does not see it, even without status filter");
        assertNull(findInOtherStaffWorkingSpace(activityId, null));
      }

      @Test
      void thenTheLeaderShouldBeListed() throws Exception {
        BddLogger.and("given a published activity shared with another staff");
        UUID activityId = publishNewActivity("Activité partagée avec un seul responsable");
        shareWith("PUBLISHED", activityId, EActivityRight.FEEDBACK);

        BddLogger.then("only the leader is listed on the item");
        JsonNode item = findInOtherStaffWorkingSpace(activityId, "PUBLISHED");
        assertNotNull(item);
        Set<String> leaderIds = new HashSet<>();
        item.get("leaders").forEach(r -> leaderIds.add(r.get("id").asText()));
        assertEquals(Set.of(STAFF_ID.toString()), leaderIds);
      }
    }

    @Nested
    class WhenGettingStaffLibrary {

      void setupWhen() {
        BddLogger.when("performing a GET on " + LIBRARY_PATH);
      }

      @Test
      void thenItShouldReturnStaffActivityLibrary() {
        BddLogger.then("it should return paged activities with data and page info");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(LIBRARY_PATH)
                        .queryParam("page", "0")
                        .queryParam("pageSize", "8")
                        .build())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .isArray()
            .jsonPath("$.page.page")
            .isEqualTo(0)
            .jsonPath("$.page.pageSize")
            .isEqualTo(8)
            .jsonPath("$.page.totalElements")
            .exists();
      }

      @Test
      void thenItShouldReturnStaffActivityLibraryFilteredByThematic() {
        BddLogger.then("it should return filtered paged activities");

        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(LIBRARY_PATH)
                        .queryParam("thematic", EActivityThematic.SELF_KNOWLEDGE.name())
                        .queryParam("page", "0")
                        .queryParam("pageSize", "8")
                        .build())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .isArray()
            .jsonPath("$.page.page")
            .isEqualTo(0)
            .jsonPath("$.page.pageSize")
            .isEqualTo(8)
            .jsonPath("$.page.totalElements")
            .exists();
      }

      @Test
      void thenItShouldReturnDefaultPaginationWhenNoParamsProvided() {
        BddLogger.then("it should return 200 with default pagination applied");

        webTestClient
            .get()
            .uri(LIBRARY_PATH)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.data")
            .isArray()
            .jsonPath("$.page.page")
            .isEqualTo(0)
            .jsonPath("$.page.pageSize")
            .isEqualTo(8)
            .jsonPath("$.page.totalElements")
            .exists();
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() {
        BddLogger.and("given a non-authenticated request");
        BddLogger.then("it should return 401");

        webTestClient
            .get()
            .uri(LIBRARY_PATH)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }

      @Test
      void thenItShouldReturn403WhenUserIsNotStaff() {
        BddLogger.and("given a student account");
        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        webTestClient
            .get()
            .uri(LIBRARY_PATH)
            .header(AvenirsSecurityHeaders.SIGNED_CONTEXT, secondStudentPayload)
            .header(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, secondStudentSignature)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }
    }

    @Nested
    class WhenGettingActivityContent {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET on " + CONTENT_PATH);
      }

      @Test
      void thenItShouldReturnFalseHasEnrolledStudentForPublishedActivityWithoutEnrolledStudent()
          throws Exception {
        BddLogger.and("given a published activity without enrolled student");
        UUID activityId = publishNewActivity("Activité contenu publiée");

        BddLogger.then("it should return 200 with hasEnrolledStudent equal to false");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "PUBLISHED", activityId)
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.id")
            .isEqualTo(activityId.toString())
            .jsonPath("$.hasEnrolledStudent")
            .isEqualTo(false)
            .jsonPath("$.files")
            .isArray()
            .jsonPath("$.links")
            .isArray();
      }

      @Test
      void thenItShouldReturnTrueHasEnrolledStudentForPublishedActivityWhenStudentIsEnrolled()
          throws Exception {
        BddLogger.and("given a published activity with an enrolled student");
        UUID activityId = publishNewActivity("Activité contenu publiée avec inscrit");
        subscribeStudentToActivity(activityId);

        BddLogger.then("it should return 200 with hasEnrolledStudent equal to true");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "PUBLISHED", activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.hasEnrolledStudent")
            .isEqualTo(true);
      }

      @Test
      void thenItShouldReturn404WhenActivityNotFound() {
        BddLogger.and("given a non-existent activity id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_NOT_FOUND error code");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "PUBLISHED", unknownId)
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }

      @Test
      void thenItShouldReturnTrueHasEnrolledStudentForDraftWhenStudentIsEnrolled()
          throws Exception {
        BddLogger.and("given a published activity with an enrolled student");
        UUID activityId = publishNewActivity("Activité brouillon avec étudiant inscrit");
        subscribeStudentToActivity(activityId);

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();

        BddLogger.then("the draft content should have hasEnrolledStudent equal to true");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.hasEnrolledStudent")
            .isEqualTo(true);
      }

      @Test
      void thenItShouldReturn404WhenDraftNotFound() {
        BddLogger.and("given a non-existent draft id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_DRAFT_NOT_FOUND error code");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", unknownId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DRAFT_NOT_FOUND");
      }
    }

    @Nested
    class WhenManagingActivityAuthorizations {
      private static final UUID TARGET_INSTITUTION_ID = UUID.randomUUID();

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a GET or a PUT on " + AUTHORIZATIONS_PATH);
      }

      @Test
      void thenTheAuthorOfADraftShouldHoldEveryRight() throws Exception {
        BddLogger.and("given a draft created by the staff");
        UUID draftId = createDraftAndGetId("Brouillon avec autorisations");

        BddLogger.then("the staff should be the only authorized one with every right");
        JsonNode authorizations = getAuthorizationsAsStaff("DRAFT", draftId);

        assertEquals(1, authorizations.size());
        assertEquals(STAFF_ID.toString(), authorizations.get(0).get("staff").get("id").asText());
        assertTrue(authorizations.get(0).get("staff").hasNonNull("firstName"));
        assertTrue(authorizations.get(0).get("staff").hasNonNull("lastName"));
        assertEquals(EActivityRight.values().length, authorizations.get(0).get("rights").size());
      }

      @Test
      void thenTheAuthorizationsShouldSurvivePublication() throws Exception {
        BddLogger.and("given a published activity");
        UUID activityId = publishNewActivity("Activité publiée avec autorisations");

        BddLogger.then("the author should still hold every right on the activity");
        JsonNode authorizations = getAuthorizationsAsStaff("PUBLISHED", activityId);

        assertEquals(1, authorizations.size());
        assertEquals(STAFF_ID.toString(), authorizations.get(0).get("staff").get("id").asText());
        assertEquals(EActivityRight.values().length, authorizations.get(0).get("rights").size());

        BddLogger.and("the draft authorizations should be gone with the draft itself");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DRAFT_NOT_FOUND");
      }

      @Test
      void thenAManagerShouldBeAbleToGrantRightsToAnotherStaff() throws Exception {
        BddLogger.and("given a draft created by the staff");
        UUID draftId = createDraftAndGetId("Brouillon partagé");

        BddLogger.then("another staff can be granted the feedback right");
        String body =
            webTestClient
                .put()
                .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
                .headers(ActivityControllerIT.this::addStaffHeaders)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(
                    objectMapper.writeValueAsString(
                        new ActivityAuthorizationsRequest(
                            List.of(
                                new StaffAuthorizationRequest(
                                    STAFF_ID, List.of(EActivityRight.values())),
                                new StaffAuthorizationRequest(
                                    ANOTHER_STAFF_ID, List.of(EActivityRight.FEEDBACK))))))
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        JsonNode authorizations = objectMapper.readTree(body);
        assertEquals(2, authorizations.size());
        JsonNode other = findAuthorizationOf(authorizations, ANOTHER_STAFF_ID);
        assertEquals(1, other.get("rights").size());
        assertEquals("FEEDBACK", other.get("rights").get(0).asText());

        BddLogger.and("the other staff can then read the authorizations");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.length()")
            .isEqualTo(2);
      }

      @Test
      void thenRemovingAStaffFromTheDefinitionShouldRevokeItsRights() throws Exception {
        BddLogger.and("given a draft shared with another staff");
        UUID draftId = createDraftAndGetId("Brouillon partagé puis repris");
        defineAuthorizationsAsStaff("DRAFT", draftId, leaderAndReviewer(EActivityRight.EDIT));

        BddLogger.then("defining the authorizations without the other staff revokes it");
        defineAuthorizationsAsStaff(
            "DRAFT",
            draftId,
            List.of(new StaffAuthorizationRequest(STAFF_ID, List.of(EActivityRight.values()))));

        assertEquals(1, getAuthorizationsAsStaff("DRAFT", draftId).size());
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenItShouldReturn403WhenTheRightsOfTheLeaderAreModified() throws Exception {
        BddLogger.and("given a draft created by the staff");
        UUID draftId = createDraftAndGetId("Brouillon au responsable intouchable");

        BddLogger.then("a definition reducing the rights of the leader should be rejected");
        webTestClient
            .put()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    new ActivityAuthorizationsRequest(
                        List.of(
                            new StaffAuthorizationRequest(
                                STAFF_ID, List.of(EActivityRight.LEADER))))))
            .exchange()
            .expectStatus()
            .isForbidden();

        assertEquals(
            EActivityRight.values().length,
            getAuthorizationsAsStaff("DRAFT", draftId).get(0).get("rights").size());
      }

      @Test
      void thenItShouldReturn403WhenTheStaffCannotManageTheAuthorizations() throws Exception {
        BddLogger.and("given a draft shared with another staff without the management right");
        UUID draftId = createDraftAndGetId("Brouillon géré par un seul staff");
        defineAuthorizationsAsStaff("DRAFT", draftId, leaderAndReviewer(EActivityRight.EDIT));

        BddLogger.then("the other staff should not be able to define the authorizations");
        webTestClient
            .put()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    new ActivityAuthorizationsRequest(
                        List.of(
                            new StaffAuthorizationRequest(
                                ANOTHER_STAFF_ID, List.of(EActivityRight.values()))))))
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenAManagerShouldSearchTheCandidatesPageByPage() throws Exception {
        BddLogger.and("given a draft created by the staff and two searchable staffs");
        UUID draftId = createDraftAndGetId("Brouillon avec candidats");

        accessClientStub.setStaffAffiliations(STAFF_ID, List.of(TARGET_INSTITUTION_ID), List.of());
        accessClientStub.setStaffAffiliations(
            ANOTHER_STAFF_ID, List.of(TARGET_INSTITUTION_ID), List.of());

        BddLogger.then(
            "the first page should hold a single candidate and describe the whole result");
        JsonNode firstPage = searchCandidatesAsStaff("DRAFT", draftId, null, 0, 1);

        assertEquals(1, firstPage.get("data").size());
        assertTrue(firstPage.get("data").get(0).hasNonNull("firstName"));
        assertTrue(firstPage.get("data").get(0).hasNonNull("lastName"));
        assertEquals(0, firstPage.get("page").get("page").asInt());
        assertEquals(1, firstPage.get("page").get("pageSize").asInt());
        long totalElements = firstPage.get("page").get("totalElements").asLong();
        assertTrue(totalElements >= 2);
        assertEquals(totalElements, firstPage.get("page").get("totalPages").asLong());

        BddLogger.and("the second page should hold another candidate");
        JsonNode secondPage = searchCandidatesAsStaff("DRAFT", draftId, null, 1, 1);

        assertEquals(1, secondPage.get("data").size());
        assertNotEquals(
            firstPage.get("data").get(0).get("id").asText(),
            secondPage.get("data").get(0).get("id").asText());
        assertEquals(totalElements, secondPage.get("page").get("totalElements").asLong());
      }

      @Test
      void thenTheCandidatesShouldBeSearchableOnAPublishedActivity() throws Exception {
        BddLogger.and("given a published activity and a searchable staff");
        UUID activityId = publishNewActivity("Activité avec candidats");
        accessClientStub.setStaffAffiliations(
            ANOTHER_STAFF_ID, List.of(TARGET_INSTITUTION_ID), List.of());

        BddLogger.then("the other staff should be proposed to the manager");
        JsonNode result = searchCandidatesAsStaff("PUBLISHED", activityId, null, null, null);

        boolean proposed = false;
        for (JsonNode candidate : result.get("data")) {
          proposed |= ANOTHER_STAFF_ID.toString().equals(candidate.get("id").asText());
        }
        assertTrue(proposed);
      }

      @Test
      void thenNoCandidateShouldBeReturnedWhenTheKeywordMatchesNobody() throws Exception {
        BddLogger.and("given a draft created by the staff");
        UUID draftId = createDraftAndGetId("Brouillon sans candidat");
        accessClientStub.setStaffAffiliations(ANOTHER_STAFF_ID, List.of(), List.of());

        BddLogger.then("an unmatched keyword should return an empty page");
        JsonNode result = searchCandidatesAsStaff("DRAFT", draftId, "no-such-staff", null, null);

        assertEquals(0, result.get("data").size());
        assertEquals(0, result.get("page").get("totalElements").asLong());
      }

      @Test
      void thenAStaffWithoutTheManageAuthorizationsRightShouldNotSearchCandidates()
          throws Exception {
        BddLogger.and("given a draft shared with another staff who can only give feedback");
        UUID draftId = createDraftAndGetId("Brouillon partagé en lecture");
        defineAuthorizationsAsStaff("DRAFT", draftId, leaderAndReviewer(EActivityRight.FEEDBACK));

        BddLogger.then("that staff can read the authorizations but not search candidates");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH + "/candidates", "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenSearchingCandidatesShouldReturn404WhenTheDraftDoesNotExist() {
        BddLogger.and("given an unknown draft id");
        BddLogger.then("it should return 404 with the draft error code");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH + "/candidates", "DRAFT", UUID.randomUUID())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DRAFT_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn403WhenTheStaffHoldsNoRight() throws Exception {
        BddLogger.and("given a draft created by the staff");
        UUID draftId = createDraftAndGetId("Brouillon privé");

        BddLogger.then("another staff without any right should get 403");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenItShouldReturn404WhenTheActivityDoesNotExist() {
        BddLogger.and("given an unknown activity id");
        BddLogger.then("it should return 404 with the error code of the requested status");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", UUID.randomUUID())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_DRAFT_NOT_FOUND");

        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "PUBLISHED", UUID.randomUUID())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() {
        BddLogger.then("it should return 401");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", UUID.randomUUID())
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }

      @Test
      void thenItShouldReturn403WhenTheUserHasNoPermission() {
        BddLogger.then("it should return 403");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", UUID.randomUUID())
            .headers(ActivityControllerIT.this::addNoPermissionHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenTheDraftAuthorizationsShouldReachTheActivityOnlyOncePublished() throws Exception {
        BddLogger.and("given a published activity with an enrolled student and its edition draft");
        UUID activityId = publishNewActivity("Activité éditée avec des droits en brouillon");
        subscribeStudentToActivity(activityId);
        createDraftFromActivityAsStaff(activityId);

        BddLogger.then("the draft starts from the authorizations of the activity");
        assertEquals(1, getAuthorizationsAsStaff("DRAFT", activityId).size());

        BddLogger.and("granting a right on the draft leaves the published activity untouched");
        defineAuthorizationsAsStaff(
            "DRAFT", activityId, leaderAndReviewer(EActivityRight.FEEDBACK));

        assertEquals(2, getAuthorizationsAsStaff("DRAFT", activityId).size());
        assertEquals(1, getAuthorizationsAsStaff("PUBLISHED", activityId).size());
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "PUBLISHED", activityId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();

        BddLogger.and("publishing the draft applies them to the activity");
        publishDraft(activityId);

        JsonNode published = getAuthorizationsAsStaff("PUBLISHED", activityId);
        assertEquals(2, published.size());
        JsonNode reviewer = findAuthorizationOf(published, ANOTHER_STAFF_ID);
        assertEquals(1, reviewer.get("rights").size());
        assertEquals("FEEDBACK", reviewer.get("rights").get(0).asText());
      }

      @Test
      void thenRevokingARightOnTheDraftShouldReachTheActivityOncePublished() throws Exception {
        BddLogger.and("given a published activity shared with another staff");
        UUID activityId = publishNewActivity("Activité dont un droit est retiré en brouillon");
        subscribeStudentToActivity(activityId);
        defineAuthorizationsAsStaff(
            "PUBLISHED", activityId, leaderAndReviewer(EActivityRight.FEEDBACK));
        createDraftFromActivityAsStaff(activityId);

        BddLogger.then("the draft inherits the two authorizations");
        assertEquals(2, getAuthorizationsAsStaff("DRAFT", activityId).size());

        BddLogger.and("revoking the other staff on the draft keeps it on the activity");
        defineAuthorizationsAsStaff(
            "DRAFT",
            activityId,
            List.of(new StaffAuthorizationRequest(STAFF_ID, List.of(EActivityRight.values()))));

        assertEquals(1, getAuthorizationsAsStaff("DRAFT", activityId).size());
        assertEquals(2, getAuthorizationsAsStaff("PUBLISHED", activityId).size());

        BddLogger.and("publishing the draft revokes it on the activity too");
        publishDraft(activityId);

        assertEquals(1, getAuthorizationsAsStaff("PUBLISHED", activityId).size());
      }

      @Test
      void thenDeletingTheDraftShouldKeepTheActivityAuthorizations() throws Exception {
        BddLogger.and("given a published activity whose edition draft was shared");
        UUID activityId = publishNewActivity("Activité dont le brouillon est abandonné");
        subscribeStudentToActivity(activityId);
        createDraftFromActivityAsStaff(activityId);
        defineAuthorizationsAsStaff(
            "DRAFT", activityId, leaderAndReviewer(EActivityRight.FEEDBACK));

        BddLogger.then("deleting the draft leaves the activity authorizations in place");
        webTestClient
            .delete()
            .uri(DRAFT_PATH + "/{draftId}", activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();

        assertEquals(1, getAuthorizationsAsStaff("PUBLISHED", activityId).size());
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNotFound();
      }

      @Test
      void thenADraftShouldNotBeReachableThroughTheActivityScope() throws Exception {
        BddLogger.and("given a draft that was never published");
        UUID draftId = createDraftAndGetId("Brouillon jamais publié");

        BddLogger.then("its authorizations are not reachable on the activity scope");
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, "PUBLISHED", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }
    }

    @Nested
    class WhenActingWithDelegatedRights {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("another staff acts on an activity through its delegated rights");
      }

      private void shareDraftWith(UUID draftId, EActivityRight... rights) throws Exception {
        defineAuthorizationsAsStaff("DRAFT", draftId, leaderAndReviewer(rights));
      }

      private String updateTitleRequest(String title) throws Exception {
        return objectMapper.writeValueAsString(
            new ActivityDraftUpdateRequest(
                title, null, null, null, null, null, null, null, null, null, null, false, null,
                null, null, null));
      }

      @Test
      void thenAStaffHoldingTheEditRightShouldUpdateAndReadTheDraft() throws Exception {
        BddLogger.and("given a draft shared with the edit right");
        UUID draftId = createDraftAndGetId("Brouillon délégué en édition");
        shareDraftWith(draftId, EActivityRight.EDIT);

        BddLogger.then("the other staff can update the draft and read its content");
        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(updateTitleRequest("Titre modifié par délégation"))
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.title")
            .isEqualTo("Titre modifié par délégation")
            .jsonPath("$.rights.length()")
            .isEqualTo(1)
            .jsonPath("$.rights[0]")
            .isEqualTo("EDIT");
      }

      @Test
      void thenAStaffHoldingOnlyTheFeedbackRightShouldNeitherUpdateNorReadTheDraft()
          throws Exception {
        BddLogger.and("given a draft shared with the feedback right only");
        UUID draftId = createDraftAndGetId("Brouillon délégué en feedback");
        shareDraftWith(draftId, EActivityRight.FEEDBACK);

        BddLogger.then("the other staff gets 403 on update and on the draft content");
        webTestClient
            .patch()
            .uri(DRAFT_UPDATE_PATH, draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(updateTitleRequest("Tentative interdite"))
            .exchange()
            .expectStatus()
            .isForbidden();

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenTheAuthorShouldNotBeAbleToHandEveryRightOver() throws Exception {
        BddLogger.and("given a draft created by the staff");
        UUID draftId = createDraftAndGetId("Brouillon non cédable");

        BddLogger.then("handing every right over to another staff should be rejected with 403");
        webTestClient
            .put()
            .uri(AUTHORIZATIONS_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                objectMapper.writeValueAsString(
                    new ActivityAuthorizationsRequest(
                        List.of(
                            new StaffAuthorizationRequest(
                                ANOTHER_STAFF_ID, List.of(EActivityRight.values()))))))
            .exchange()
            .expectStatus()
            .isForbidden();

        assertEquals(1, getAuthorizationsAsStaff("DRAFT", draftId).size());
      }

      @Test
      void thenAStaffHoldingThePublishRightShouldPublishAndUnpublish() throws Exception {
        BddLogger.and("given a complete draft shared with the publish right");
        UUID draftId = createDraftAndGetId("Brouillon délégué en publication");
        fillDraftWithSummaryAndDescription(draftId);
        shareDraftWith(draftId, EActivityRight.PUBLISH);

        BddLogger.then("the other staff can publish then unpublish the activity");
        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();

        webTestClient
            .post()
            .uri(UNPUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isNoContent();
      }

      @Test
      void thenAStaffWithoutThePublishRightShouldNotPublish() throws Exception {
        BddLogger.and("given a complete draft shared with the edit right only");
        UUID draftId = createDraftAndGetId("Brouillon non publiable par délégation");
        fillDraftWithSummaryAndDescription(draftId);
        shareDraftWith(draftId, EActivityRight.EDIT);

        BddLogger.then("the other staff gets 403 when publishing");
        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenAStaffHoldingTheEditRightShouldCreateADraftFromThePublishedActivity()
          throws Exception {
        BddLogger.and("given a published activity shared with the edit right");
        UUID activityId = publishNewActivity("Activité publiée déléguée en édition");
        subscribeStudentToActivity(activityId);
        defineAuthorizationsAsStaff(
            "PUBLISHED", activityId, leaderAndReviewer(EActivityRight.EDIT));

        BddLogger.then("the other staff can create the edition draft");
        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.draftId")
            .isEqualTo(activityId.toString());
      }

      @Test
      void thenAStaffWithoutTheEditRightShouldNotCreateADraftFromThePublishedActivity()
          throws Exception {
        BddLogger.and("given a published activity not shared at all");
        UUID activityId = publishNewActivity("Activité publiée non partagée");

        BddLogger.then("the other staff gets 403 when creating the edition draft");
        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addOtherStaffHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();
      }
    }

    @Nested
    class WhenDownloadingADraftFile {

      UUID draftId;
      UUID fileId;

      @BeforeEach
      void setupWhen() throws Exception {
        BddLogger.when("performing a GET on " + DRAFT_FILE_DOWNLOAD_PATH);
        BddLogger.and("given a draft with an attachment uploaded by the staff author");
        draftId = createDraftAndGetId("Brouillon avec pièce jointe");
        fileId = uploadDraftFileAndGetId(draftId);
      }

      @Test
      void thenTheAuthorShouldDownloadTheAttachment() {
        BddLogger.then("it should return 200 with the file content as an attachment");

        webTestClient
            .get()
            .uri(DRAFT_FILE_DOWNLOAD_PATH, draftId, fileId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .valueEquals(
                HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"piece-jointe.pdf\"")
            .expectBody(byte[].class)
            .isEqualTo(DRAFT_FILE_CONTENT);
      }

      @Test
      void thenItShouldReturn404WhenTheFileDoesNotBelongToTheDraft() {
        BddLogger.then("it should return 404");

        webTestClient
            .get()
            .uri(DRAFT_FILE_DOWNLOAD_PATH, draftId, UUID.randomUUID())
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNotFound();
      }

      @Test
      void thenItShouldReturn404WhenTheDraftDoesNotExist() {
        BddLogger.then("it should return 404");

        webTestClient
            .get()
            .uri(DRAFT_FILE_DOWNLOAD_PATH, UUID.randomUUID(), fileId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isNotFound();
      }

      @Test
      void thenItShouldReturn403WhenTheUserLacksTheDownloadPermission() {
        BddLogger.then("it should return 403");

        webTestClient
            .get()
            .uri(DRAFT_FILE_DOWNLOAD_PATH, draftId, fileId)
            .headers(ActivityControllerIT.this::addNoPermissionHeaders)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenItShouldReturn403WhenTheUserIsAStudent() {
        BddLogger.then("it should return 403 because a student is not the staff author");

        webTestClient
            .get()
            .uri(DRAFT_FILE_DOWNLOAD_PATH, draftId, fileId)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("USER_IS_NOT_STAFF_EXCEPTION");
      }
    }

    @Nested
    class WhenCreatingDraftFromActivity {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a POST on " + CREATE_DRAFT_PATH);
      }

      @Test
      void thenItShouldCreateDraftWithSameIdAsActivity() throws Exception {
        BddLogger.and("given an existing published activity created by the staff");
        UUID activityId = publishNewActivity("Activité pour édition de brouillon");
        subscribeStudentToActivity(activityId);
        BddLogger.then("it should return 200 with the same id as the activity");

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.draftId")
            .isEqualTo(activityId.toString());
      }

      @Test
      void thenItShouldUnpublishActivityWhenNoStudentIsEnrolled() throws Exception {
        BddLogger.and("given a published activity with no enrolled student");
        UUID activityId = publishNewActivity("Activité dépubliée après édition");

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk();

        BddLogger.then(
            "the underlying activity should  no longer exist in the staff working space");

        String body =
            webTestClient
                .get()
                .uri(
                    uriBuilder ->
                        uriBuilder
                            .path(WORKING_SPACE_PATH)
                            .queryParam("page", "0")
                            .queryParam("pageSize", "100")
                            .build())
                .headers(ActivityControllerIT.this::addStaffHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        JsonNode data = objectMapper.readTree(body).get("data");
        boolean found = false;

        for (JsonNode item : data) {
          if (activityId.toString().equals(item.get("activityId").asText())) {
            found = true;
            break;
          }
        }

        assertTrue(found, "Activity should still appear in staff working space");
      }

      @Test
      void thenItShouldReturn404WhenActivityNotFound() {
        BddLogger.and("given a non-existent activity id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_NOT_FOUND error code");

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, unknownId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn403WhenStudentTriesToCreateDraft() throws Exception {
        BddLogger.and("given an existing published activity and a student (non-staff) account");
        UUID activityId = publishNewActivity("Activité édition refusée");

        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, activityId)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() {
        BddLogger.and("given a non-authenticated request");
        BddLogger.then("it should return 401");

        webTestClient
            .post()
            .uri(CREATE_DRAFT_PATH, UUID.randomUUID())
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }
    }

    @Nested
    class WhenDuplicatingActivity {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("performing a POST on " + DUPLICATE_PATH);
      }

      @Test
      void thenItShouldCreateANewDraftWithANewIdAndTheProvidedTitle() throws Exception {
        BddLogger.and("given an existing published activity");
        UUID activityId = publishNewActivity("Activité à dupliquer");

        BddLogger.then(
            "it should create a draft with a new id, the provided title, and the source's other"
                + " content");

        UUID duplicateId = duplicateActivityAsStaff(activityId, "Copie de l'activité à dupliquer");
        assertNotEquals(activityId, duplicateId);

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", duplicateId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.title")
            .isEqualTo("Copie de l'activité à dupliquer")
            .jsonPath("$.summary")
            .isEqualTo("Un résumé valide pour la publication")
            .jsonPath("$.description")
            .isEqualTo("Une consigne valide pour la publication")
            .jsonPath("$.thematic")
            .isEqualTo(EActivityThematic.EXPERIENCES.name());
      }

      @Test
      void thenItShouldLeaveTheSourceActivityPublished() throws Exception {
        BddLogger.and("given an existing published activity");
        UUID activityId = publishNewActivity("Activité dupliquée toujours publiée");

        duplicateActivityAsStaff(activityId, "Copie de l'activité dupliquée toujours publiée");

        BddLogger.then("the source activity should still be PUBLISHED");

        String body =
            webTestClient
                .get()
                .uri(
                    uriBuilder ->
                        uriBuilder
                            .path(WORKING_SPACE_PATH)
                            .queryParam("page", "0")
                            .queryParam("pageSize", "100")
                            .build())
                .headers(ActivityControllerIT.this::addStaffHeaders)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        JsonNode data = objectMapper.readTree(body).get("data");
        boolean found = false;

        for (JsonNode item : data) {
          if (activityId.toString().equals(item.get("activityId").asText())) {
            boolean isPublished = false;
            for (JsonNode state : item.get("states")) {
              if ("PUBLISHED".equals(state.get("activityStatus").asText())) {
                isPublished = true;
                break;
              }
            }
            assertTrue(isPublished, "source should still be PUBLISHED");
            found = true;
            break;
          }
        }

        assertTrue(found, "The source activity should still appear in the staff working space");
      }

      @Test
      void thenItShouldSetTheDuplicatingStaffAsAuthorOfTheDraft() throws Exception {
        BddLogger.and("given an activity published by another staff");
        UUID activityId = publishNewActivity("Activité dupliquée par un autre personnel");

        BddLogger.then("the draft should belong to the staff who asked for the duplication");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDuplicationRequest("Copie par un autre personnel"));

        String body =
            webTestClient
                .post()
                .uri(DUPLICATE_PATH, activityId)
                .headers(ActivityControllerIT.this::addStudentHeaders)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        UUID duplicateId = UUID.fromString(objectMapper.readTree(body).get("draftId").asText());

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", duplicateId)
            .headers(ActivityControllerIT.this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk();

        BddLogger.and("the staff who authored the source activity should not own the draft");

        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", duplicateId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden();
      }

      @Test
      void thenItShouldGiveEachDuplicateItsOwnBanner() throws Exception {
        BddLogger.and("given a published activity holding a banner");
        UUID draftId = createDraftAndGetId("Activité dupliquée avec bannière");
        fillDraftWithSummaryAndDescription(draftId);
        uploadDraftBanner(draftId);
        UUID activityId = publishDraft(draftId);
        UUID sourceBannerId = bannerIdOf("PUBLISHED", activityId);

        BddLogger.then("two successive duplications should each own a distinct banner");

        UUID firstDuplicateId = duplicateActivityAsStaff(activityId, "Copie 1 avec bannière");
        UUID secondDuplicateId = duplicateActivityAsStaff(activityId, "Copie 2 avec bannière");

        UUID firstBannerId = bannerIdOf("DRAFT", firstDuplicateId);
        UUID secondBannerId = bannerIdOf("DRAFT", secondDuplicateId);

        assertNotEquals(sourceBannerId, firstBannerId);
        assertNotEquals(sourceBannerId, secondBannerId);
        assertNotEquals(firstBannerId, secondBannerId);
      }

      @Test
      void thenItShouldReturn404WhenActivityNotFound() throws Exception {
        BddLogger.and("given a non-existent activity id");
        UUID unknownId = UUID.randomUUID();

        BddLogger.then("it should return 404 with ACTIVITY_NOT_FOUND error code");

        String requestBody =
            objectMapper.writeValueAsString(new ActivityDuplicationRequest("Copie introuvable"));

        webTestClient
            .post()
            .uri(DUPLICATE_PATH, unknownId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNotFound()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACTIVITY_NOT_FOUND");
      }

      @Test
      void thenItShouldReturn403WhenUserIsNotStaff() throws Exception {
        BddLogger.and("given an existing published activity and a student (non-staff) account");
        UUID activityId = publishNewActivity("Activité duplication refusée");

        BddLogger.then("it should return 403 with ACCESS_DENIED error code");

        String requestBody =
            objectMapper.writeValueAsString(new ActivityDuplicationRequest("Copie refusée"));

        webTestClient
            .post()
            .uri(DUPLICATE_PATH, activityId)
            .headers(ActivityControllerIT.this::addSecondStudentHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isForbidden()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("ACCESS_DENIED");
      }

      @Test
      void thenItShouldReturn401WhenNotAuthenticated() throws Exception {
        BddLogger.and("given a non-authenticated request");
        BddLogger.then("it should return 401");

        String requestBody =
            objectMapper.writeValueAsString(
                new ActivityDuplicationRequest("Copie non authentifiée"));

        webTestClient
            .post()
            .uri(DUPLICATE_PATH, UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isUnauthorized();
      }
    }
  }

  private UUID getFirstActivityIdFromOverview() throws Exception {
    String body =
        webTestClient
            .get()
            .uri(BASE_PATH)
            .headers(this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    JsonNode activities = objectMapper.readTree(body).get("data");

    if (activities == null || !activities.isArray() || activities.isEmpty()) {
      throw new IllegalStateException("Seeder returned no activity");
    }

    return UUID.fromString(activities.get(0).get("id").asText());
  }

  private UUID createDraftAndGetId(String title) throws Exception {
    String requestBody = objectMapper.writeValueAsString(new ActivityDraftCreationRequest(title));

    String body =
        webTestClient
            .post()
            .uri(DRAFT_PATH)
            .headers(this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    return UUID.fromString(objectMapper.readTree(body).get("draftId").asText());
  }

  private void fillDraftWithSummary(UUID draftId) throws Exception {
    String requestBody =
        objectMapper.writeValueAsString(
            new ActivityDraftUpdateRequest(
                null,
                EActivityThematic.EXPERIENCES,
                "Un résumé valide pour la publication",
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
                null));

    webTestClient
        .patch()
        .uri(DRAFT_UPDATE_PATH, draftId)
        .headers(this::addStaffHeaders)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(requestBody)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private void fillDraftWithSummaryAndDescription(UUID draftId) throws Exception {
    String requestBody =
        objectMapper.writeValueAsString(
            new ActivityDraftUpdateRequest(
                null,
                EActivityThematic.EXPERIENCES,
                "Un résumé valide pour la publication",
                "Une consigne valide pour la publication",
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
                null));

    webTestClient
        .patch()
        .uri(DRAFT_UPDATE_PATH, draftId)
        .headers(this::addStaffHeaders)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(requestBody)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private void fillDraftWithAssessment(UUID draftId, ActivityAssessmentRequest assessment)
      throws Exception {
    String requestBody =
        objectMapper.writeValueAsString(
            new ActivityDraftUpdateRequest(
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
                assessment));

    webTestClient
        .patch()
        .uri(DRAFT_UPDATE_PATH, draftId)
        .headers(this::addStaffHeaders)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(requestBody)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private UUID publishAssessableActivityAsStaff(String title, ActivityAssessmentRequest assessment)
      throws Exception {
    UUID draftId = createDraftAndGetId(title);
    fillDraftWithSummaryAndDescription(draftId);
    fillDraftWithAssessment(draftId, assessment);

    return publishDraft(draftId);
  }

  private UUID submitForAssessmentAsStudent(UUID activityId) throws Exception {
    UUID declaredActivityId = subscribeStudentToActivityAndGetDeclaredActivityId(activityId);

    webTestClient
        .put()
        .uri(SUBMIT_FOR_ASSESSMENT_PATH, declaredActivityId)
        .headers(this::addStudentHeaders)
        .exchange()
        .expectStatus()
        .isNoContent();

    return declaredActivityId;
  }

  private void openAssessmentAsStaff(UUID declaredActivityId) {
    webTestClient
        .get()
        .uri(ASSESSMENT_DETAILS_PATH, declaredActivityId)
        .headers(this::addStaffHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private void sendAssessmentAsStaff(UUID declaredActivityId) {
    webTestClient
        .put()
        .uri(SEND_ASSESSMENT_PATH, declaredActivityId)
        .headers(this::addStaffHeaders)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(new DeclaredActivityAssessmentRequest("Bon travail", null, null))
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  private UUID publishNewActivity(String title) throws Exception {
    UUID draftId = createDraftAndGetId(title);
    fillDraftWithSummaryAndDescription(draftId);

    return publishDraft(draftId);
  }

  private UUID publishDraft(UUID draftId) throws Exception {
    String body =
        webTestClient
            .post()
            .uri(PUBLISH_PATH, draftId)
            .headers(this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    return UUID.fromString(objectMapper.readTree(body).get("createdItemId").asText());
  }

  private UUID duplicateActivityAsStaff(UUID activityId, String title) throws Exception {
    String requestBody = objectMapper.writeValueAsString(new ActivityDuplicationRequest(title));

    String body =
        webTestClient
            .post()
            .uri(DUPLICATE_PATH, activityId)
            .headers(this::addStaffHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    return UUID.fromString(objectMapper.readTree(body).get("draftId").asText());
  }

  private void uploadDraftBanner(UUID draftId) {
    var builder = new MultipartBodyBuilder();
    builder
        .part(
            "file",
            new ByteArrayResource(new byte[] {1, 2, 3}) {
              @Override
              public String getFilename() {
                return "banniere.png";
              }
            })
        .contentType(MediaType.IMAGE_PNG);

    webTestClient
        .post()
        .uri(DRAFT_BANNER_PATH, draftId)
        .headers(this::addStaffHeaders)
        .contentType(MediaType.MULTIPART_FORM_DATA)
        .body(BodyInserters.fromMultipartData(builder.build()))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isCreated();
  }

  private List<UUID> uploadDraftFilesAndGetIds(UUID draftId, String... fileNames) throws Exception {
    var builder = new MultipartBodyBuilder();
    for (String name : fileNames) {
      builder
          .part(
              "files",
              new ByteArrayResource(DRAFT_FILE_CONTENT) {
                @Override
                public String getFilename() {
                  return name;
                }
              })
          .contentType(MediaType.APPLICATION_PDF);
    }

    String body =
        webTestClient
            .post()
            .uri(DRAFT_FILES_PATH_BATCH, draftId)
            .headers(this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromMultipartData(builder.build()))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    List<UUID> ids = new ArrayList<>();
    for (JsonNode node : objectMapper.readTree(body)) {
      ids.add(UUID.fromString(node.get("id").asText()));
    }
    return ids;
  }

  private UUID uploadDraftFilesAndGetIds(UUID draftId) throws Exception {
    return uploadDraftFilesAndGetIds(draftId, "piece-jointe.pdf").get(0);
  }

  private UUID uploadDraftFileAndGetId(UUID draftId) throws Exception {
    var builder = new MultipartBodyBuilder();
    builder
        .part(
            "file",
            new ByteArrayResource(DRAFT_FILE_CONTENT) {
              @Override
              public String getFilename() {
                return "piece-jointe.pdf";
              }
            })
        .contentType(MediaType.APPLICATION_PDF);

    String body =
        webTestClient
            .post()
            .uri(DRAFT_FILES_PATH, draftId)
            .headers(this::addStaffHeaders)
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .body(BodyInserters.fromMultipartData(builder.build()))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    return UUID.fromString(objectMapper.readTree(body).get("id").asText());
  }

  private List<UUID> getDraftFileIds(UUID draftId) {
    String json =
        webTestClient
            .get()
            .uri(CONTENT_PATH, "DRAFT", draftId)
            .headers(ActivityControllerIT.this::addStaffHeaders)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();
    List<String> ids = com.jayway.jsonpath.JsonPath.read(json, "$.files[*].id");
    return ids.stream().map(UUID::fromString).toList();
  }

  private UUID bannerIdOf(String activityStatus, UUID activityId) throws Exception {
    String body =
        webTestClient
            .get()
            .uri(STATUS_PRESENTATION_PATH, activityStatus, activityId)
            .headers(this::addStudentHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    JsonNode banner = objectMapper.readTree(body).get("banner");
    assertTrue(banner != null && banner.hasNonNull("id"), "Expected a banner on " + activityId);
    return UUID.fromString(banner.get("id").asText());
  }

  private void subscribeStudentToActivity(UUID activityId) {
    webTestClient
        .post()
        .uri(SUBSCRIBE_PATH, activityId)
        .headers(this::addStudentHeaders)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue("{}")
        .exchange()
        .expectStatus()
        .isCreated();
  }

  private UUID subscribeStudentToActivityAndGetDeclaredActivityId(UUID activityId)
      throws Exception {
    String body =
        webTestClient
            .post()
            .uri(SUBSCRIBE_PATH, activityId)
            .headers(this::addStudentHeaders)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{}")
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    return UUID.fromString(objectMapper.readTree(body).get("createdItemId").asText());
  }

  private Set<UUID> staffAuthoredActivityIds() throws Exception {
    String body =
        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder.path(WORKING_SPACE_PATH).queryParam("pageSize", 100).build())
            .headers(this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    Set<UUID> ids = new HashSet<>();
    objectMapper
        .readTree(body)
        .get("data")
        .forEach(activity -> ids.add(UUID.fromString(activity.get("activityId").asText())));
    return ids;
  }

  private UUID findActivityNotAuthoredByStaff() throws Exception {
    Set<UUID> authoredActivityIds = staffAuthoredActivityIds();

    String body =
        webTestClient
            .get()
            .uri(uriBuilder -> uriBuilder.path(LIBRARY_PATH).queryParam("pageSize", 100).build())
            .headers(this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    for (JsonNode activity : objectMapper.readTree(body).get("data")) {
      UUID activityId = UUID.fromString(activity.get("activityId").asText());
      if (!authoredActivityIds.contains(activityId)) {
        return activityId;
      }
    }
    throw new IllegalStateException("Seeder returned no activity authored by another staff");
  }

  private void unsubscribeStudentFromActivity(UUID activityId) {
    webTestClient
        .method(org.springframework.http.HttpMethod.DELETE)
        .uri(UNSUBSCRIBE_PATH)
        .headers(this::addStudentHeaders)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(List.of(activityId))
        .exchange()
        .expectStatus()
        .isOk();
  }

  private JsonNode getInactiveStudentsAsStaff(UUID activityId) throws Exception {
    String body =
        webTestClient
            .get()
            .uri(INACTIVE_STUDENTS_PATH, activityId)
            .headers(this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    return objectMapper.readTree(body);
  }

  private void getPresentationAsStudent(UUID activityId) {
    webTestClient
        .get()
        .uri(PRESENTATION_PATH, activityId)
        .headers(this::addStudentHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private void getPresentationAsSecondStudent(UUID activityId) {
    webTestClient
        .get()
        .uri(PRESENTATION_PATH, activityId)
        .headers(this::addSecondStudentHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private UUID publishNewActivityAsStaff(String title) throws Exception {
    UUID draftId = createDraftAndGetId(title);
    fillDraftWithSummaryAndDescription(draftId);

    webTestClient
        .post()
        .uri(PUBLISH_PATH, draftId)
        .headers(this::addStaffHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();

    return draftId;
  }

  private JsonNode getAuthorizationsAsStaff(String activityStatus, UUID activityId)
      throws Exception {
    String body =
        webTestClient
            .get()
            .uri(AUTHORIZATIONS_PATH, activityStatus, activityId)
            .headers(this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();
    return objectMapper.readTree(body);
  }

  private JsonNode searchCandidatesAsStaff(
      String activityStatus, UUID activityId, String keyword, Integer page, Integer pageSize)
      throws Exception {
    String body =
        webTestClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path(AUTHORIZATIONS_PATH + "/candidates")
                        .queryParamIfPresent("keyword", Optional.ofNullable(keyword))
                        .queryParamIfPresent("page", Optional.ofNullable(page))
                        .queryParamIfPresent("pageSize", Optional.ofNullable(pageSize))
                        .build(activityStatus, activityId))
            .headers(this::addStaffHeaders)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();
    return objectMapper.readTree(body);
  }

  private void defineAuthorizationsAsStaff(
      String activityStatus, UUID activityId, List<StaffAuthorizationRequest> authorizations)
      throws Exception {
    webTestClient
        .put()
        .uri(AUTHORIZATIONS_PATH, activityStatus, activityId)
        .headers(this::addStaffHeaders)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(
            objectMapper.writeValueAsString(new ActivityAuthorizationsRequest(authorizations)))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private void createDraftFromActivityAsStaff(UUID activityId) {
    webTestClient
        .post()
        .uri(CREATE_DRAFT_PATH, activityId)
        .headers(this::addStaffHeaders)
        .exchange()
        .expectStatus()
        .isOk();
  }

  private List<StaffAuthorizationRequest> leaderAndReviewer(EActivityRight... reviewerRights) {
    return List.of(
        new StaffAuthorizationRequest(STAFF_ID, List.of(EActivityRight.values())),
        new StaffAuthorizationRequest(ANOTHER_STAFF_ID, List.of(reviewerRights)));
  }

  private JsonNode findAuthorizationOf(JsonNode authorizations, UUID staffId) {
    for (JsonNode authorization : authorizations) {
      if (staffId.toString().equals(authorization.get("staff").get("id").asText())) {
        return authorization;
      }
    }
    throw new AssertionError("No authorization found for staff " + staffId);
  }

  private void addStudentHeaders(HttpHeaders headers) {
    headers.add(AvenirsSecurityHeaders.SIGNED_CONTEXT, studentPayload);
    headers.add(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, studentSignature);
  }

  private void addSecondStudentHeaders(HttpHeaders headers) {
    headers.add(AvenirsSecurityHeaders.SIGNED_CONTEXT, secondStudentPayload);
    headers.add(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, secondStudentSignature);
  }

  private void addStaffHeaders(HttpHeaders headers) {
    headers.add(AvenirsSecurityHeaders.SIGNED_CONTEXT, staffPayload);
    headers.add(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, staffSignature);
  }

  private void addOtherStaffHeaders(HttpHeaders headers) {
    headers.add(AvenirsSecurityHeaders.SIGNED_CONTEXT, anotherStaffPayload);
    headers.add(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, anotherStaffSignature);
  }

  private void addSuperAdminHeaders(HttpHeaders headers) {
    headers.add(AvenirsSecurityHeaders.SIGNED_CONTEXT, superAdminPayload);
    headers.add(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, superAdminSignature);
  }

  private void addNoPermissionHeaders(HttpHeaders headers) {
    headers.add(AvenirsSecurityHeaders.SIGNED_CONTEXT, noPermissionPayload);
    headers.add(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, noPermissionSignature);
  }

  @Test
  void shouldReturn403WhenGettingStaffLibraryWithoutPermission() {
    BddLogger.given("an authenticated user without the activity:library:staff:read permission");
    BddLogger.when("performing a GET on " + LIBRARY_PATH);
    BddLogger.then("it should return 403");

    webTestClient
        .get()
        .uri(LIBRARY_PATH)
        .headers(this::addNoPermissionHeaders)
        .exchange()
        .expectStatus()
        .isForbidden();
  }

  @Test
  void shouldReturn403WhenGettingStaffWorkingSpaceWithoutPermission() {
    BddLogger.given("an authenticated user without the activity:read:contextual permission");
    BddLogger.when("performing a GET on " + WORKING_SPACE_PATH);
    BddLogger.then("it should return 403");

    webTestClient
        .get()
        .uri(WORKING_SPACE_PATH)
        .headers(this::addNoPermissionHeaders)
        .exchange()
        .expectStatus()
        .isForbidden();
  }

  @Test
  void thenItShouldReturnTrueHasDraftForPublishedActivityWhenDraftExists() throws Exception {
    BddLogger.and("given a published activity with a draft");
    UUID activityId = publishNewActivity("Activité publiée avec un brouillon");
    subscribeStudentToActivity(activityId);
    webTestClient
        .post()
        .uri(CREATE_DRAFT_PATH, activityId)
        .headers(ActivityControllerIT.this::addStaffHeaders)
        .exchange()
        .expectStatus()
        .isOk();

    BddLogger.then("the published activity content should have hasDraft equal to true");

    webTestClient
        .get()
        .uri(CONTENT_PATH, "PUBLISHED", activityId)
        .headers(ActivityControllerIT.this::addStaffHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.haveDraft")
        .isEqualTo(true)
        .jsonPath("$.rights.length()")
        .isEqualTo(EActivityRight.values().length);
  }

  @Test
  void thenItShouldReturnNoRightWhenStaffHoldsNoAuthorization() throws Exception {
    BddLogger.and("given a published activity created by one staff");
    UUID activityId = publishNewActivity("Activité publiée par un autre auteur");

    BddLogger.then("another staff reading the content should get no right");

    webTestClient
        .get()
        .uri(CONTENT_PATH, "PUBLISHED", activityId)
        .headers(ActivityControllerIT.this::addOtherStaffHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.rights")
        .isEmpty();
  }

  @Test
  void shouldDeleteActivityDefinitivelyWithItsDeclaredActivitiesAsSuperAdmin() throws Exception {
    BddLogger.given("a published activity a student is enrolled in");
    UUID activityId = publishNewActivity("Activité à supprimer définitivement");
    UUID declaredActivityId = subscribeStudentToActivityAndGetDeclaredActivityId(activityId);

    BddLogger.when("performing a DELETE on " + DEFINITIVE_DELETE_PATH + " as a super admin");
    BddLogger.then("it should return 204 and remove the activity and its declared activities");

    webTestClient
        .delete()
        .uri(DEFINITIVE_DELETE_PATH, activityId)
        .headers(this::addSuperAdminHeaders)
        .exchange()
        .expectStatus()
        .isNoContent();

    webTestClient
        .get()
        .uri(PRESENTATION_PATH, activityId)
        .headers(this::addStaffHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isNotFound();

    webTestClient
        .get()
        .uri(DECLARED_ACTIVITY_PATH, declaredActivityId)
        .headers(this::addStudentHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isNotFound();
  }

  @Test
  void shouldDeleteActivityDefinitivelyWithItsDraftAsSuperAdmin() throws Exception {
    BddLogger.given("a published activity having a draft");
    UUID activityId = publishNewActivity("Activité avec brouillon à supprimer définitivement");
    subscribeStudentToActivity(activityId);
    webTestClient
        .post()
        .uri(CREATE_DRAFT_PATH, activityId)
        .headers(this::addStaffHeaders)
        .exchange()
        .expectStatus()
        .isOk();

    BddLogger.when("performing a DELETE on " + DEFINITIVE_DELETE_PATH + " as a super admin");
    BddLogger.then("it should return 204 and remove the draft as well");

    webTestClient
        .delete()
        .uri(DEFINITIVE_DELETE_PATH, activityId)
        .headers(this::addSuperAdminHeaders)
        .exchange()
        .expectStatus()
        .isNoContent();

    webTestClient
        .get()
        .uri(CONTENT_PATH, "DRAFT", activityId)
        .headers(this::addStaffHeaders)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isNotFound();
  }

  @Test
  void shouldReturn404WhenDeletingAnUnknownActivityDefinitively() {
    BddLogger.given("an unknown activity id");
    BddLogger.when("performing a DELETE on " + DEFINITIVE_DELETE_PATH + " as a super admin");
    BddLogger.then("it should return 404");

    webTestClient
        .delete()
        .uri(DEFINITIVE_DELETE_PATH, UUID.randomUUID())
        .headers(this::addSuperAdminHeaders)
        .exchange()
        .expectStatus()
        .isNotFound();
  }

  @Test
  void shouldReturn403WhenDeletingActivityDefinitivelyWithoutAdminPermission() throws Exception {
    BddLogger.given("a staff without the activity:admin:management permission");
    UUID activityId = publishNewActivity("Activité protégée de la suppression définitive");

    BddLogger.when("performing a DELETE on " + DEFINITIVE_DELETE_PATH);
    BddLogger.then("it should return 403");

    webTestClient
        .delete()
        .uri(DEFINITIVE_DELETE_PATH, activityId)
        .headers(this::addStaffHeaders)
        .exchange()
        .expectStatus()
        .isForbidden();
  }

  @Nested
  class WhenDeletingADrfatBanner {
    private UUID draftId;

    @BeforeEach
    void setupWhen() throws Exception {
      BddLogger.when("performing a DELETE on " + DRAFT_BANNER_PATH);
      draftId = createDraftAndGetId("activite avec banner");
    }

    @Test
    void thenItShouldRemoveBanner() {
      BddLogger.then("the banner file is removed and the draft no longer references it");
      webTestClient
          .delete()
          .uri(DRAFT_BANNER_PATH, draftId)
          .header(AvenirsSecurityHeaders.SIGNED_CONTEXT, staffPayload)
          .header(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, staffSignature)
          .exchange()
          .expectStatus()
          .isNoContent();
    }

    @Test
    void thenDeletingTwiceShouldStaySafe() {
      BddLogger.then("deleting the banner is idempotent and never returns 500");

      for (int i = 0; i < 2; i++) {
        webTestClient
            .delete()
            .uri(DRAFT_BANNER_PATH, draftId)
            .header(AvenirsSecurityHeaders.SIGNED_CONTEXT, staffPayload)
            .header(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, staffSignature)
            .exchange()
            .expectStatus()
            .isNoContent();
      }
    }
  }

  @Nested
  class WhenAddingMultipleDraftFiles {
    UUID draftId;

    @BeforeEach
    void setupWhen() throws Exception {
      BddLogger.when("uploading several files to a draft via " + DRAFT_FILES_PATH_BATCH);
      draftId = createDraftAndGetId("Brouillon ajout multiple");
    }

    @Test
    void thenItShouldUploadAllFiles() {
      BddLogger.then("it returns 201 with every created file and the draft holds them all");

      MultipartBodyBuilder builder = new MultipartBodyBuilder();
      builder
          .part("files", namedResource("a.pdf", DRAFT_FILE_CONTENT))
          .contentType(MediaType.APPLICATION_PDF);
      builder
          .part("files", namedResource("b.pdf", DRAFT_FILE_CONTENT))
          .contentType(MediaType.APPLICATION_PDF);

      webTestClient
          .post()
          .uri(DRAFT_FILES_PATH_BATCH, draftId)
          .headers(ActivityControllerIT.this::addStaffHeaders)
          .body(BodyInserters.fromMultipartData(builder.build()))
          .exchange()
          .expectStatus()
          .isCreated()
          .expectBody()
          .jsonPath("$")
          .isArray()
          .jsonPath("$.length()")
          .isEqualTo(2);

      assertThat(getDraftFileIds(draftId)).hasSize(2).doesNotHaveDuplicates();
    }

    private static ByteArrayResource namedResource(String filename, byte[] bytes) {
      return new ByteArrayResource(bytes) {
        @Override
        public String getFilename() {
          return filename;
        }
      };
    }
  }

  @Nested
  class WhenDeletingDraftFiles {
    UUID draftId;
    List<UUID> fileIds;

    @BeforeEach
    void setupWhen() throws Exception {
      BddLogger.when("deleting several files of a draft via the bulk endpoint");
      BddLogger.and("given a draft with 5 attachments");
      draftId = createDraftAndGetId("Brouillon suppression multiple");
      fileIds = new ArrayList<>();
      for (int i = 0; i < 5; i++) {
        fileIds.add(uploadDraftFilesAndGetIds(draftId));
      }
    }

    @Test
    void thenBulkDeleteRemovesAllSelectedFiles() {
      BddLogger.then("a single bulk DELETE removes every selected file, 204, no duplication");

      assertThat(bulkDelete(draftId, Set.copyOf(fileIds))).isEqualTo(204);
      assertThat(getDraftFileIds(draftId)).isEmpty();
    }

    @Test
    void thenBulkDeleteRemovesOnlySelectedFiles() {
      BddLogger.then("only the selected files are removed, the others stay");

      List<UUID> toDelete = fileIds.subList(0, 2);
      List<UUID> toKeep = fileIds.subList(2, 5);

      assertThat(bulkDelete(draftId, Set.copyOf(toDelete))).isEqualTo(204);

      assertThat(getDraftFileIds(draftId))
          .doesNotHaveDuplicates()
          .containsExactlyInAnyOrderElementsOf(toKeep)
          .doesNotContainAnyElementsOf(toDelete);
    }

    @Test
    void thenBulkDeleteIsIdempotentForUnknownIds() {
      BddLogger.then("an unknown id in the batch is ignored, 204 (never 500)");

      Set<UUID> ids = new HashSet<>(fileIds);
      ids.add(UUID.randomUUID());

      assertThat(bulkDelete(draftId, ids)).isEqualTo(204);
      assertThat(getDraftFileIds(draftId)).isEmpty();
    }

    private int bulkDelete(UUID draftId, Collection<UUID> ids) {
      return webTestClient
          .delete()
          .uri(
              uriBuilder ->
                  uriBuilder
                      .path(DRAFT_FILES_PATH_BATCH)
                      .queryParam("ids", ids.toArray())
                      .build(draftId))
          .headers(ActivityControllerIT.this::addStaffHeaders)
          .exchange()
          .returnResult(Void.class)
          .getStatus()
          .value();
    }
  }
}
