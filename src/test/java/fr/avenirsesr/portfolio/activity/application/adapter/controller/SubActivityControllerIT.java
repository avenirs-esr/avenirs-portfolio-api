package fr.avenirsesr.portfolio.activity.application.adapter.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.avenirsesr.portfolio.common.language.domain.model.enums.ELanguage;
import fr.avenirsesr.portfolio.common.security.infrastructure.adapter.model.AvenirsSecurityHeaders;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.shared.infrastructure.ContainerConfigurationTest;
import fr.avenirsesr.portfolio.shared.infrastructure.adapter.seeder.SeederRunner;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.AssociationsJson;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.DeclaredActivityEntity;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.repository.DeclaredActivityJpaRepository;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.repository.FeedbackJpaRepository;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.util.UriBuilder;

class SubActivityControllerIT extends ContainerConfigurationTest {

  private static final String BASE_PATH = "/me/activities";
  private static final String CONTENT_PATH = BASE_PATH + "/{activityStatus}/{activityId}/content";
  private static final String PRESENTATION_PATH =
      BASE_PATH + "/PUBLISHED/{activityId}/presentation";
  private static final String SUB_ACTIVITIES_PATH = BASE_PATH + "/draft/{draftId}/sub-activities";
  private static final String SUB_ACTIVITIES_ORDER_PATH = SUB_ACTIVITIES_PATH + "/order";
  private static final String SUB_ACTIVITY_PATH = SUB_ACTIVITIES_PATH + "/{subActivityId}";
  private static final String SUB_ACTIVITY_DETAILS_PATH =
      "/me/activity-progress/{declaredActivityId}/sub-activities/{subActivityId}";
  private static final String DECLARED_ACTIVITY_PATH = "/me/activity-progress/{declaredActivityId}";
  private static final String FEEDBACK_PATH =
      "/me/activity-progress/feedbacks/{declaredActivityId}";
  private static final String FEEDBACK_DETAILS_PATH =
      "/me/activity-progress/feedbacks/{userCategory}/{feedbackId}";
  private static final String ASSESSMENT_DETAILS_PATH =
      "/me/activity-progress/assessments/{declaredActivityId}";
  private static final String ASSOCIATIONS_PATH = "/me/associations/{contextType}/{elementId}";

  private static final UUID MAIN_ACTIVITY_ID =
      UUID.fromString("b3e7a1c9-4f2d-4a8e-9c61-7d2e5f8a1b01");
  private static final UUID FIRST_SUB_ACTIVITY_ID =
      UUID.fromString("b3e7a1c9-4f2d-4a8e-9c61-7d2e5f8a1b11");
  private static final UUID SECOND_SUB_ACTIVITY_ID =
      UUID.fromString("b3e7a1c9-4f2d-4a8e-9c61-7d2e5f8a1b12");
  private static final UUID THIRD_SUB_ACTIVITY_ID =
      UUID.fromString("b3e7a1c9-4f2d-4a8e-9c61-7d2e5f8a1b13");
  private static final List<UUID> SUB_ACTIVITY_IDS =
      List.of(FIRST_SUB_ACTIVITY_ID, SECOND_SUB_ACTIVITY_ID, THIRD_SUB_ACTIVITY_ID);

  private static final UUID DELETABLE_MAIN_ACTIVITY_ID =
      UUID.fromString("b3e7a1c9-4f2d-4a8e-9c61-7d2e5f8a1b02");
  private static final List<UUID> DELETABLE_SUB_ACTIVITY_IDS =
      List.of(
          UUID.fromString("b3e7a1c9-4f2d-4a8e-9c61-7d2e5f8a1b21"),
          UUID.fromString("b3e7a1c9-4f2d-4a8e-9c61-7d2e5f8a1b22"));

  private static final UUID STAFF_ID = UUID.fromString("57ff122f-ff76-4d95-b6c1-61a4efeabd80");
  private static final UUID ANOTHER_STAFF_ID =
      UUID.fromString("5fcd76c5-017c-4d61-99d2-62a6f199c94e");

  private static final String SUB_ACTIVITY_OPERATION_NOT_ALLOWED =
      "SUB_ACTIVITY_OPERATION_NOT_ALLOWED";

  private static final int TRACE_UNLIMITED_ITERATIONS = -1;

  @Autowired private WebTestClient webTestClient;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private DeclaredActivityJpaRepository declaredActivityJpaRepository;
  @Autowired private FeedbackJpaRepository feedbackJpaRepository;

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

  @BeforeAll
  void setup(@Autowired SeederRunner seederRunner) {
    seederRunner.run();
  }

  @Nested
  class GivenAMainActivityWithSubActivities {

    @Test
    void thenTheStudentCatalogShouldOnlyListTheMainActivity() throws Exception {
      BddLogger.given("a published main activity with three sub-activities");
      BddLogger.when("a student browses the activity catalog");
      var body = getAllPages(BASE_PATH, studentHeaders());

      BddLogger.then("the main activity should be listed, not its sub-activities");
      assertThat(body).contains(MAIN_ACTIVITY_ID.toString());
      SUB_ACTIVITY_IDS.forEach(id -> assertThat(body).doesNotContain(id.toString()));
    }

    @Test
    void thenTheLatestActivitiesShouldNotListTheSubActivities() throws Exception {
      BddLogger.when("a student browses the latest activities");
      var body = getAllPages(BASE_PATH + "/latest", studentHeaders());

      BddLogger.then("no sub-activity should be listed");
      SUB_ACTIVITY_IDS.forEach(id -> assertThat(body).doesNotContain(id.toString()));
    }

    @Test
    void thenTheNavigationShouldOnlyListTheMainActivity() throws Exception {
      BddLogger.when("a student gets the activity navigation");
      var body = get(uri -> uri.path(BASE_PATH + "/navigation").build(), studentHeaders());

      BddLogger.then("the main activity should be listed, not its sub-activities");
      assertThat(body).contains(MAIN_ACTIVITY_ID.toString());
      SUB_ACTIVITY_IDS.forEach(id -> assertThat(body).doesNotContain(id.toString()));
    }

    @Test
    void thenTheStaffLibraryShouldOnlyListTheMainActivity() throws Exception {
      BddLogger.when("a staff browses the activity library");
      var body = getAllPages(BASE_PATH + "/staff/library", staffHeaders());

      BddLogger.then("the main activity should be listed, not its sub-activities");
      assertThat(body).contains(MAIN_ACTIVITY_ID.toString());
      SUB_ACTIVITY_IDS.forEach(id -> assertThat(body).doesNotContain(id.toString()));
    }

    @Test
    void thenTheWorkingSpaceShouldNotListTheSubActivities() throws Exception {
      BddLogger.when("the author of the main activity browses its working space");
      var body = getAllPages(BASE_PATH + "/staff/working-space", studentHeaders());

      BddLogger.then("no sub-activity should be listed");
      SUB_ACTIVITY_IDS.forEach(id -> assertThat(body).doesNotContain(id.toString()));
    }

    @Test
    void thenTheContentOfTheMainActivityShouldListItsSubActivitiesInOrder() throws Exception {
      BddLogger.when("a staff reads the content of the main activity");
      var content =
          readJson(
              get(
                  uri -> uri.path(CONTENT_PATH).build("PUBLISHED", MAIN_ACTIVITY_ID),
                  staffHeaders()));

      BddLogger.then("the sub-activities should be listed with their id and title, in order");
      assertThat(idsOf(content.get("subActivities"))).isEqualTo(SUB_ACTIVITY_IDS);
      assertThat(content.get("subActivities").get(0).get("title").asText())
          .isEqualTo("Faire le point sur ses envies");
      assertThat(content.get("mainActivityId").isNull()).isTrue();
    }

    @Test
    void thenTheContentOfASubActivityShouldPointToItsMainActivityAndCarryItsRights()
        throws Exception {
      BddLogger.when("the author of the main activity reads the content of a sub-activity");
      var content =
          readJson(
              get(
                  uri -> uri.path(CONTENT_PATH).build("PUBLISHED", SECOND_SUB_ACTIVITY_ID),
                  studentHeaders()));

      BddLogger.then("the content should point to the main activity and carry its rights");
      assertThat(content.get("mainActivityId").asText()).isEqualTo(MAIN_ACTIVITY_ID.toString());
      assertThat(content.get("title").asText()).isEqualTo("Explorer les métiers ciblés");
      assertThat(content.get("activityStatus").asText()).isEqualTo("PUBLISHED");
      assertThat(content.get("subActivities")).isEmpty();
      assertThat(content.get("rights")).isNotEmpty();
    }

    @Test
    void thenThePresentationOfTheMainActivityShouldListItsSubActivities() throws Exception {
      BddLogger.when("a student reads the presentation of the main activity");
      var presentation =
          readJson(
              get(uri -> uri.path(PRESENTATION_PATH).build(MAIN_ACTIVITY_ID), studentHeaders()));

      BddLogger.then("the sub-activities should be listed in order");
      assertThat(idsOf(presentation.get("subActivities"))).isEqualTo(SUB_ACTIVITY_IDS);
    }

    @Test
    void thenThePresentationOfASubActivityShouldPointToItsMainActivity() throws Exception {
      BddLogger.when("a student reads the presentation of a sub-activity");
      var presentation =
          readJson(
              get(
                  uri -> uri.path(PRESENTATION_PATH).build(FIRST_SUB_ACTIVITY_ID),
                  studentHeaders()));

      BddLogger.then("the presentation should point to the main activity");
      assertThat(presentation.get("mainActivityId").asText())
          .isEqualTo(MAIN_ACTIVITY_ID.toString());
      assertThat(presentation.get("activityStatus").asText()).isEqualTo("PUBLISHED");
    }
  }

  @Nested
  class GivenAnOperationReservedToMainActivities {

    @Test
    void thenSubscribingToASubActivityShouldBeRejected() {
      BddLogger.when("a student subscribes to a sub-activity");
      BddLogger.then("it should be rejected with 409");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .post()
              .uri("/me/activity-progress/subscribe/{activityId}", FIRST_SUB_ACTIVITY_ID)
              .headers(studentHeaders())
              .contentType(MediaType.APPLICATION_JSON)
              .bodyValue(Map.of()));
    }

    @Test
    void thenUnpublishingASubActivityShouldBeRejected() {
      BddLogger.then("unpublishing a sub-activity should be rejected with 409");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .post()
              .uri(BASE_PATH + "/unpublish/{activityId}", FIRST_SUB_ACTIVITY_ID)
              .headers(staffHeaders()));
    }

    @Test
    void thenCreatingADraftFromASubActivityShouldBeRejected() {
      BddLogger.then("creating a draft from a sub-activity should be rejected with 409");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .post()
              .uri(BASE_PATH + "/create-draft/{activityId}", FIRST_SUB_ACTIVITY_ID)
              .headers(staffHeaders()));
    }

    @Test
    void thenDuplicatingASubActivityShouldBeRejected() {
      BddLogger.then("duplicating a sub-activity should be rejected with 409");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .post()
              .uri(BASE_PATH + "/duplicate/{activityId}", FIRST_SUB_ACTIVITY_ID)
              .headers(staffHeaders())
              .contentType(MediaType.APPLICATION_JSON)
              .bodyValue(Map.of("title", "Copie")));
    }

    @Test
    void thenDeletingASubActivityDefinitivelyShouldBeRejected() {
      BddLogger.then("deleting a sub-activity definitively should be rejected with 409");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .delete()
              .uri(BASE_PATH + "/{activityId}", FIRST_SUB_ACTIVITY_ID)
              .headers(superAdminHeaders()));
    }

    @Test
    void thenTheDashboardOfASubActivityShouldBeRejected() {
      BddLogger.then("the dashboard of a sub-activity should be rejected with 409");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .get()
              .uri(BASE_PATH + "/{activityId}/dashboard", FIRST_SUB_ACTIVITY_ID)
              .headers(staffHeaders()));
      expectSubActivityOperationNotAllowed(
          webTestClient
              .get()
              .uri(BASE_PATH + "/{activityId}/dashboard/inactive-students", FIRST_SUB_ACTIVITY_ID)
              .headers(staffHeaders()));
    }

    @Test
    void thenManagingTheAuthorizationsOfASubActivityShouldBeRejected() {
      BddLogger.then("reading or defining the authorizations of a sub-activity should be rejected");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .get()
              .uri(BASE_PATH + "/PUBLISHED/{activityId}/authorizations", FIRST_SUB_ACTIVITY_ID)
              .headers(staffHeaders()));
      expectSubActivityOperationNotAllowed(
          webTestClient
              .put()
              .uri(BASE_PATH + "/PUBLISHED/{activityId}/authorizations", FIRST_SUB_ACTIVITY_ID)
              .headers(staffHeaders())
              .contentType(MediaType.APPLICATION_JSON)
              .bodyValue(Map.of("authorizations", List.of())));
    }
  }

  @Nested
  class GivenADuplicatedMainActivity {

    @Test
    void thenTheSubActivitiesShouldBeDuplicatedEditedAndDeletedWithTheirMainDraft()
        throws Exception {
      BddLogger.given("a staff duplicating the main activity");
      var duplicateId = duplicate(MAIN_ACTIVITY_ID, "Copie du projet professionnel");

      BddLogger.when("reading the content of the duplicate");
      var duplicateContent =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", duplicateId), staffHeaders()));

      BddLogger.then("its sub-activities should be new drafts keeping the titles and the order");
      var duplicatedSubActivities = duplicateContent.get("subActivities");
      assertThat(duplicatedSubActivities).hasSize(3);
      assertThat(
              StreamSupport.stream(duplicatedSubActivities.spliterator(), false)
                  .map(subActivity -> subActivity.get("title").asText())
                  .toList())
          .containsExactly(
              "Faire le point sur ses envies",
              "Explorer les métiers ciblés",
              "Formaliser son projet");
      var duplicatedSubActivityIds = idsOf(duplicatedSubActivities);
      assertThat(duplicatedSubActivityIds).doesNotContainAnyElementsOf(SUB_ACTIVITY_IDS);
      var duplicatedSubActivityId = duplicatedSubActivityIds.getFirst();

      BddLogger.and("a sub-activity draft should carry the rights held on the duplicate");
      var subActivityContent =
          readJson(
              get(
                  uri -> uri.path(CONTENT_PATH).build("DRAFT", duplicatedSubActivityId),
                  staffHeaders()));
      assertThat(subActivityContent.get("mainActivityId").asText())
          .isEqualTo(duplicateId.toString());
      assertThat(subActivityContent.get("rights")).isNotEmpty();

      BddLogger.and("its sub-activity fields should be editable");
      patchDraft(duplicatedSubActivityId, Map.of("title", "Faire le point sur ses priorités"))
          .expectStatus()
          .isOk();

      BddLogger.and("the fields of a main activity should be rejected on it");
      patchDraft(duplicatedSubActivityId, Map.of("thematic", "OTHER"))
          .expectStatus()
          .isBadRequest()
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo("SUB_ACTIVITY_FIELD_NOT_ALLOWED");

      BddLogger.and("the sub-activity draft should neither be published nor deleted on its own");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .post()
              .uri(BASE_PATH + "/publish/{draftId}", duplicatedSubActivityId)
              .headers(staffHeaders()));
      expectSubActivityOperationNotAllowed(
          webTestClient
              .delete()
              .uri(BASE_PATH + "/draft/{draftId}", duplicatedSubActivityId)
              .headers(staffHeaders()));

      BddLogger.when("deleting the duplicate");
      webTestClient
          .delete()
          .uri(BASE_PATH + "/draft/{draftId}", duplicateId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .is2xxSuccessful();

      BddLogger.then("its sub-activity drafts should be deleted too");
      duplicatedSubActivityIds.forEach(
          id ->
              webTestClient
                  .get()
                  .uri(CONTENT_PATH, "DRAFT", id)
                  .headers(staffHeaders())
                  .exchange()
                  .expectStatus()
                  .isNotFound());
    }
  }

  @Nested
  class GivenAMainActivityDeletedDefinitively {

    @Test
    void thenItsSubActivitiesShouldBeDeletedToo() {
      BddLogger.given("a published main activity with two sub-activities");
      BddLogger.when("a super admin deletes the main activity definitively");
      webTestClient
          .delete()
          .uri(BASE_PATH + "/{activityId}", DELETABLE_MAIN_ACTIVITY_ID)
          .headers(superAdminHeaders())
          .exchange()
          .expectStatus()
          .is2xxSuccessful();

      BddLogger.then("its sub-activities should not be found anymore");
      DELETABLE_SUB_ACTIVITY_IDS.forEach(
          id ->
              webTestClient
                  .get()
                  .uri(CONTENT_PATH, "PUBLISHED", id)
                  .headers(staffHeaders())
                  .exchange()
                  .expectStatus()
                  .isNotFound());
    }
  }

  @Nested
  class GivenAMainDraft {

    private UUID mainDraftId;

    @BeforeEach
    void createMainDraft() throws Exception {
      BddLogger.given("a staff owning a main draft");
      mainDraftId = createDraft("Projet avec sous-activités");
    }

    @AfterEach
    void deleteMainDraft() {
      webTestClient
          .delete()
          .uri(BASE_PATH + "/draft/{draftId}", mainDraftId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .is2xxSuccessful();
    }

    @Test
    void thenNewSubActivitiesShouldBeAddedLastAndBeEditable() throws Exception {
      BddLogger.when("adding four sub-activities");
      var firstId = createSubActivity(mainDraftId, "Première étape");
      var secondId = createSubActivity(mainDraftId, "Deuxième étape");
      var thirdId = createSubActivity(mainDraftId, "Troisième étape");
      var lastId = createSubActivity(mainDraftId, "Dernière étape");

      BddLogger.then("they should be listed in their order of creation");
      var content =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders()));
      assertThat(idsOf(content.get("subActivities")))
          .containsExactly(firstId, secondId, thirdId, lastId);

      BddLogger.and("the last one should point to its main draft and carry its rights");
      var subActivityContent =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", lastId), staffHeaders()));
      assertThat(subActivityContent.get("mainActivityId").asText())
          .isEqualTo(mainDraftId.toString());
      assertThat(subActivityContent.get("title").asText()).isEqualTo("Dernière étape");
      assertThat(subActivityContent.get("rights")).isNotEmpty();

      BddLogger.and("it should be editable through the draft update endpoint");
      patchDraft(lastId, Map.of("description", "<p>Consigne</p>")).expectStatus().isOk();
    }

    @Test
    void thenAddingASubActivityToASubActivityDraftShouldBeRejected() throws Exception {
      var subActivityId = createSubActivity(mainDraftId, "Première étape");

      BddLogger.then("adding a sub-activity to a sub-activity draft should be rejected with 409");
      expectSubActivityOperationNotAllowed(
          webTestClient
              .post()
              .uri(SUB_ACTIVITIES_PATH, subActivityId)
              .headers(staffHeaders())
              .contentType(MediaType.APPLICATION_JSON)
              .bodyValue(Map.of("title", "Étape imbriquée")));
    }

    @Test
    void thenAStaffWithoutRightOnTheMainDraftShouldBeRejected() {
      BddLogger.when("another staff adds a sub-activity to the main draft");
      BddLogger.then("it should be rejected with 403");
      postSubActivity(mainDraftId, Map.of("title", "Étape"), anotherStaffHeaders())
          .expectStatus()
          .isForbidden();
    }

    @Test
    void thenABlankTitleShouldBeRejected() {
      BddLogger.when("adding a sub-activity with a blank title");
      BddLogger.then("it should be rejected with 400");
      postSubActivity(mainDraftId, Map.of("title", " "), staffHeaders())
          .expectStatus()
          .isBadRequest();
    }

    @Test
    void thenTheTitleShouldBeLimitedToEightyCharacters() throws Exception {
      BddLogger.then("a title of 81 characters should be rejected with 400");
      postSubActivity(mainDraftId, Map.of("title", "a".repeat(81)), staffHeaders())
          .expectStatus()
          .isBadRequest();

      BddLogger.and("a title of 80 characters should be accepted");
      createSubActivity(mainDraftId, "a".repeat(80));
    }

    @Test
    void thenTheRightsOnASubActivityShouldFollowThoseOfTheMainDraft() throws Exception {
      var subActivityId = createSubActivity(mainDraftId, "Première étape");

      BddLogger.then("another staff without right should not edit the sub-activity");
      patchDraft(subActivityId, Map.of("title", "Titre revu"), anotherStaffHeaders())
          .expectStatus()
          .isForbidden();

      BddLogger.when("the edit right on the main draft is granted to that staff");
      webTestClient
          .put()
          .uri(BASE_PATH + "/DRAFT/{draftId}/authorizations", mainDraftId)
          .headers(staffHeaders())
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
              Map.of(
                  "authorizations",
                  List.of(
                      Map.of(
                          "staffId",
                          STAFF_ID,
                          "rights",
                          List.of(
                              "LEADER",
                              "EDIT",
                              "MANAGE_AUTHORIZATIONS",
                              "FEEDBACK",
                              "EVALUATION",
                              "PUBLISH")),
                      Map.of("staffId", ANOTHER_STAFF_ID, "rights", List.of("EDIT")))))
          .exchange()
          .expectStatus()
          .isOk();

      BddLogger.then("that staff should edit the sub-activity and add a new one");
      patchDraft(subActivityId, Map.of("title", "Titre revu"), anotherStaffHeaders())
          .expectStatus()
          .isOk();
      postSubActivity(mainDraftId, Map.of("title", "Deuxième étape"), anotherStaffHeaders())
          .expectStatus()
          .isCreated();
    }

    @Test
    void thenTheSubActivitiesShouldBeReordered() throws Exception {
      var firstId = createSubActivity(mainDraftId, "Première étape");
      var secondId = createSubActivity(mainDraftId, "Deuxième étape");
      var thirdId = createSubActivity(mainDraftId, "Troisième étape");

      BddLogger.when("reordering the sub-activities");
      putSubActivitiesOrder(mainDraftId, List.of(thirdId, firstId, secondId), staffHeaders())
          .expectStatus()
          .isNoContent();

      BddLogger.then("they should be listed in the new order");
      var content =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders()));
      assertThat(idsOf(content.get("subActivities"))).containsExactly(thirdId, firstId, secondId);

      BddLogger.and("a sub-activity added afterwards should be added last");
      var lastId = createSubActivity(mainDraftId, "Dernière étape");
      var updatedContent =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders()));
      assertThat(idsOf(updatedContent.get("subActivities")))
          .containsExactly(thirdId, firstId, secondId, lastId);
    }

    @Test
    void thenAnOrderNotMatchingTheSubActivitiesShouldBeRejected() throws Exception {
      var firstId = createSubActivity(mainDraftId, "Première étape");
      var secondId = createSubActivity(mainDraftId, "Deuxième étape");

      BddLogger.then("a missing, unknown or duplicated sub-activity should be rejected with 400");
      for (var order :
          List.of(
              List.of(secondId),
              List.of(secondId, firstId, UUID.randomUUID()),
              List.of(secondId, UUID.randomUUID()),
              List.of(secondId, secondId))) {
        putSubActivitiesOrder(mainDraftId, order, staffHeaders())
            .expectStatus()
            .isBadRequest()
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("SUB_ACTIVITY_ORDER_MISMATCH");
      }

      BddLogger.and("the order should be left unchanged");
      var content =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders()));
      assertThat(idsOf(content.get("subActivities"))).containsExactly(firstId, secondId);
    }

    @Test
    void thenReorderingWithoutRightOnTheMainDraftShouldBeRejected() throws Exception {
      var firstId = createSubActivity(mainDraftId, "Première étape");
      var secondId = createSubActivity(mainDraftId, "Deuxième étape");

      BddLogger.when("another staff reorders the sub-activities of the main draft");
      BddLogger.then("it should be rejected with 403");
      putSubActivitiesOrder(mainDraftId, List.of(secondId, firstId), anotherStaffHeaders())
          .expectStatus()
          .isForbidden();
    }

    @Test
    void thenReorderingTheSubActivitiesOfASubActivityDraftShouldBeRejected() throws Exception {
      var subActivityId = createSubActivity(mainDraftId, "Première étape");

      BddLogger.then("reordering from a sub-activity draft should be rejected with 409");
      putSubActivitiesOrder(subActivityId, List.of(), staffHeaders())
          .expectStatus()
          .isEqualTo(409)
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo(SUB_ACTIVITY_OPERATION_NOT_ALLOWED);
    }

    @Test
    void thenASubActivityShouldBeDeletedAndTheFollowingOnesRelinked() throws Exception {
      var firstId = createSubActivity(mainDraftId, "Première étape");
      var secondId = createSubActivity(mainDraftId, "Deuxième étape");
      var thirdId = createSubActivity(mainDraftId, "Troisième étape");

      BddLogger.when("deleting the second sub-activity");
      deleteSubActivity(mainDraftId, secondId, staffHeaders()).expectStatus().isNoContent();

      BddLogger.then("the remaining sub-activities should keep their order");
      var content =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders()));
      assertThat(idsOf(content.get("subActivities"))).containsExactly(firstId, thirdId);

      BddLogger.and("the deleted sub-activity should be gone");
      webTestClient
          .get()
          .uri(CONTENT_PATH, "DRAFT", secondId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .isNotFound();

      BddLogger.and("a sub-activity added afterwards should be added last");
      var lastId = createSubActivity(mainDraftId, "Dernière étape");
      var updatedContent =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders()));
      assertThat(idsOf(updatedContent.get("subActivities")))
          .containsExactly(firstId, thirdId, lastId);
    }

    @Test
    void thenDeletingWithoutRightOnTheMainDraftShouldBeRejected() throws Exception {
      var subActivityId = createSubActivity(mainDraftId, "Première étape");

      BddLogger.when("another staff deletes a sub-activity of the main draft");
      BddLogger.then("it should be rejected with 403");
      deleteSubActivity(mainDraftId, subActivityId, anotherStaffHeaders())
          .expectStatus()
          .isForbidden();
    }

    @Test
    void thenDeletingFromASubActivityDraftShouldBeRejected() throws Exception {
      var firstId = createSubActivity(mainDraftId, "Première étape");
      var secondId = createSubActivity(mainDraftId, "Deuxième étape");

      BddLogger.then("deleting from a sub-activity draft should be rejected with 409");
      deleteSubActivity(firstId, secondId, staffHeaders())
          .expectStatus()
          .isEqualTo(409)
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo(SUB_ACTIVITY_OPERATION_NOT_ALLOWED);
    }

    @Test
    void thenDeletingASubActivityOfAnotherDraftShouldReturnNotFound() throws Exception {
      createSubActivity(mainDraftId, "Première étape");

      BddLogger.when("deleting a sub-activity that is not attached to the main draft");
      BddLogger.then("it should return 404");
      deleteSubActivity(mainDraftId, UUID.randomUUID(), staffHeaders()).expectStatus().isNotFound();
    }
  }

  @Nested
  class GivenAnUnknownMainDraft {

    @Test
    void thenAddingASubActivityShouldReturnNotFound() {
      BddLogger.when("adding a sub-activity to a draft that does not exist");
      BddLogger.then("it should return 404");
      postSubActivity(UUID.randomUUID(), Map.of("title", "Étape"), staffHeaders())
          .expectStatus()
          .isNotFound();
    }

    @Test
    void thenAddingASubActivityToAPublishedActivityWithoutDraftShouldReturnNotFound() {
      BddLogger.when("adding a sub-activity to a published activity that has no draft");
      BddLogger.then("it should return 404");
      postSubActivity(MAIN_ACTIVITY_ID, Map.of("title", "Étape"), staffHeaders())
          .expectStatus()
          .isNotFound();
    }

    @Test
    void thenReorderingItsSubActivitiesShouldReturnNotFound() {
      BddLogger.when("reordering the sub-activities of a draft that does not exist");
      BddLogger.then("it should return 404");
      putSubActivitiesOrder(UUID.randomUUID(), List.of(), staffHeaders())
          .expectStatus()
          .isNotFound();
    }

    @Test
    void thenDeletingOneOfItsSubActivitiesShouldReturnNotFound() {
      BddLogger.when("deleting a sub-activity of a draft that does not exist");
      BddLogger.then("it should return 404");
      deleteSubActivity(UUID.randomUUID(), UUID.randomUUID(), staffHeaders())
          .expectStatus()
          .isNotFound();
    }
  }

  @Nested
  class GivenAMainDraftReadyToBePublished {

    private UUID mainDraftId;

    @BeforeEach
    void createMainDraft() throws Exception {
      BddLogger.given("a staff owning a main draft ready to be published");
      mainDraftId = createDraft("Projet à publier");
      patchDraft(
              mainDraftId,
              Map.of("thematic", "OTHER", "summary", "Résumé", "description", "<p>Description</p>"))
          .expectStatus()
          .isOk();
    }

    @Test
    void thenPublishingItShouldPublishItsSubActivitiesInOrder() throws Exception {
      var firstId = createPublishableSubActivity("Première étape");
      var secondId = createPublishableSubActivity("Deuxième étape");
      var lastId = createPublishableSubActivity("Dernière étape");

      BddLogger.when("publishing the main draft");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the published activity should list its sub-activities in order");
      assertThat(publishedSubActivityIds(mainDraftId)).containsExactly(firstId, secondId, lastId);

      BddLogger.and("a published sub-activity should point to its main activity");
      var subActivityContent =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("PUBLISHED", lastId), staffHeaders()));
      assertThat(subActivityContent.get("mainActivityId").asText())
          .isEqualTo(mainDraftId.toString());
      assertThat(subActivityContent.get("title").asText()).isEqualTo("Dernière étape");
      assertThat(subActivityContent.get("description").asText()).contains("Consigne");

      BddLogger.and("the main draft and its sub-activity drafts should be gone");
      List.of(mainDraftId, firstId, secondId, lastId).forEach(this::expectNoDraft);
    }

    @Test
    void thenASubActivityWithoutDescriptionShouldBlockThePublication() throws Exception {
      createSubActivity(mainDraftId, "Étape sans consigne");

      BddLogger.when("publishing the main draft");
      BddLogger.then("it should be rejected with 400");
      publish(mainDraftId)
          .expectStatus()
          .isBadRequest()
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo("SUB_ACTIVITY_NOT_PUBLISHABLE");

      BddLogger.and("the main draft should remain and nothing should be published");
      get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders());
      webTestClient
          .get()
          .uri(CONTENT_PATH, "PUBLISHED", mainDraftId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .isNotFound();

      deleteMainDraft();
    }

    @Test
    void thenEditingAPublishedActivityWithoutStudentShouldKeepItsSubActivities() throws Exception {
      var firstId = createPublishableSubActivity("Première étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.when("editing the published activity and adding a sub-activity");
      createDraftFromPublishedActivity();
      var secondId = createPublishableSubActivity("Deuxième étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("both sub-activities should be published in order");
      assertThat(publishedSubActivityIds(mainDraftId)).containsExactly(firstId, secondId);
    }

    @Test
    void thenReorderingThePublishedSubActivitiesShouldPublishTheNewOrder() throws Exception {
      var firstId = createPublishableSubActivity("Première étape");
      var secondId = createPublishableSubActivity("Deuxième étape");
      var lastId = createPublishableSubActivity("Dernière étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.when("editing the published activity and reordering its sub-activities");
      createDraftFromPublishedActivity();
      putSubActivitiesOrder(mainDraftId, List.of(lastId, firstId, secondId), staffHeaders())
          .expectStatus()
          .isNoContent();
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the published activity should list its sub-activities in the new order");
      assertThat(publishedSubActivityIds(mainDraftId)).containsExactly(lastId, firstId, secondId);
    }

    @Test
    void thenEditingAPublishedActivityWithEnrolledStudentsShouldUpdateItsSubActivities()
        throws Exception {
      var firstId = createPublishableSubActivity("Première étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity");
      webTestClient
          .post()
          .uri("/me/activity-progress/subscribe/{activityId}", mainDraftId)
          .headers(studentHeaders())
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(Map.of())
          .exchange()
          .expectStatus()
          .isCreated();

      BddLogger.when("editing a sub-activity of the published activity");
      createDraftFromPublishedActivity();
      patchDraft(firstId, Map.of("title", "Première étape revue")).expectStatus().isOk();

      BddLogger.then("adding a new sub-activity should be rejected with 409");
      postSubActivity(mainDraftId, Map.of("title", "Étape en trop"), staffHeaders())
          .expectStatus()
          .isEqualTo(409)
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo("SUB_ACTIVITY_ADDITION_NOT_ALLOWED");

      BddLogger.when("publishing the main draft");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the published sub-activity should reflect its draft");
      assertThat(publishedSubActivityIds(mainDraftId)).containsExactly(firstId);
      var subActivityContent =
          readJson(get(uri -> uri.path(CONTENT_PATH).build("PUBLISHED", firstId), staffHeaders()));
      assertThat(subActivityContent.get("title").asText()).isEqualTo("Première étape revue");
    }

    @Test
    void thenASubActivityShouldOnlyBeDeletedOnceNoStudentIsEnrolledAndThenUnpublished()
        throws Exception {
      var firstId = createPublishableSubActivity("Première étape");
      var secondId = createPublishableSubActivity("Deuxième étape");
      var lastId = createPublishableSubActivity("Dernière étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity");
      subscribe(mainDraftId);

      BddLogger.when("editing the published activity and deleting a sub-activity");
      createDraftFromPublishedActivity();

      BddLogger.then("it should be rejected with 409");
      deleteSubActivity(mainDraftId, secondId, staffHeaders())
          .expectStatus()
          .isEqualTo(409)
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo("SUB_ACTIVITY_DELETION_NOT_ALLOWED");

      BddLogger.when("the student unsubscribes from the activity");
      unsubscribe(mainDraftId);

      BddLogger.then("deleting the sub-activity should be accepted");
      deleteSubActivity(mainDraftId, secondId, staffHeaders()).expectStatus().isNoContent();

      BddLogger.when("publishing the main draft");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the deleted sub-activity should no longer be published");
      assertThat(publishedSubActivityIds(mainDraftId)).containsExactly(firstId, lastId);
      webTestClient
          .get()
          .uri(CONTENT_PATH, "PUBLISHED", secondId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .isNotFound();
    }

    @Test
    void thenTheTraceAllowanceOfASubActivityShouldOnlyChangeWithoutEnrolledStudent()
        throws Exception {
      var subActivityId = createPublishableSubActivity("Première étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity");
      subscribe(mainDraftId);

      BddLogger.when("changing the trace allowance of the sub-activity");
      createDraftFromPublishedActivity();
      patchDraft(subActivityId, Map.of("traceAllowedAssociations", 3)).expectStatus().isOk();

      BddLogger.then("the change should be ignored while the student is enrolled");
      assertThat(traceAllowedAssociationsOf("DRAFT", subActivityId)).isEqualTo(-1);

      BddLogger.when("the student unsubscribes and the change is made again");
      unsubscribe(mainDraftId);
      patchDraft(subActivityId, Map.of("traceAllowedAssociations", 3)).expectStatus().isOk();
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the published sub-activity should take the new trace allowance");
      assertThat(traceAllowedAssociationsOf("PUBLISHED", subActivityId)).isEqualTo(3);
    }

    @Test
    void thenModifiedSubActivitiesShouldBeNotifiedOnceAsPartOfTheirMainActivity() throws Exception {
      var firstId = createPublishableSubActivity("Première étape");
      var secondId = createPublishableSubActivity("Deuxième étape");
      createPublishableSubActivity("Dernière étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity with notifications enabled");
      var declaredActivityId = subscribe(mainDraftId);
      enableStudentNotifications();

      BddLogger.when("modifying the main activity and two of its sub-activities in a draft");
      createDraftFromPublishedActivity();
      patchDraft(mainDraftId, Map.of("title", "Projet à publier revu")).expectStatus().isOk();
      patchDraft(firstId, Map.of("title", "Première étape revue")).expectStatus().isOk();
      patchDraft(secondId, Map.of("description", "<p>Nouvelle consigne</p>")).expectStatus().isOk();

      BddLogger.then("saving the draft should not notify the student");
      assertThat(studentNotificationsOf(declaredActivityId)).isEmpty();

      BddLogger.when("publishing the main draft");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the student should get a single notification about the main activity");
      var notifications = studentNotificationsOf(declaredActivityId);
      assertThat(notifications).hasSize(1);
      var notification = notifications.getFirst();
      assertThat(notification.get("type").asText()).isEqualTo("ACTIVITY_MODIFIED");

      BddLogger.and("it should mention the current title and the modified sub-activities");
      var parameters = notification.get("parameters");
      assertThat(parameters.get("activityTitle").asText()).isEqualTo("Projet à publier revu");
      assertThat(textsOf(parameters.get("updatedFields")))
          .containsExactly("ACTIVITY_TITLE", "SUB_ACTIVITIES");
      assertThat(textsOf(parameters.get("updatedSubActivityTitles")))
          .containsExactly("Première étape revue", "Deuxième étape");
    }

    @Test
    void thenTheDeclaredActivityDetailsShouldListTheSubActivitiesInOrder() throws Exception {
      var firstId = createPublishableSubActivity("Première étape");
      var secondId = createPublishableSubActivity("Deuxième étape");
      var lastId = createPublishableSubActivity("Dernière étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity");
      var declaredActivityId = subscribe(mainDraftId);

      BddLogger.when("the student reads the details of its declared activity");
      var details =
          readJson(
              get(
                  uri ->
                      uri.path("/me/activity-progress/{declaredActivityId}")
                          .build(declaredActivityId),
                  studentHeaders()));

      BddLogger.then("the sub-activities should be listed with their id and title, in order");
      var subActivities = details.get("subActivities");
      assertThat(idsOf(subActivities)).containsExactly(firstId, secondId, lastId);
      assertThat(subActivities.findValuesAsText("title"))
          .containsExactly("Première étape", "Deuxième étape", "Dernière étape");
    }

    @Test
    void thenTheStudentShouldReadTheDetailsOfASubActivityOfItsDeclaredActivity() throws Exception {
      BddLogger.given("a fully configured sub-activity of the main draft");
      var subActivityId = createSubActivity(mainDraftId, "Étape à consulter");
      patchDraft(
              subActivityId,
              Map.of(
                  "description", "<p>Consigne</p>",
                  "recommendedCompletionContexts", "En groupe",
                  "links", List.of("https://example.com/ressource"),
                  "enableCompletionPeriod", true,
                  "startDate", "2027-03-01",
                  "endDate", "2027-03-31"))
          .expectStatus()
          .isOk();
      uploadFile(subActivityId);
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity");
      var declaredActivityId = subscribe(mainDraftId);

      BddLogger.when("the student reads the details of the sub-activity");
      var details =
          readJson(
              get(
                  uri ->
                      uri.path(SUB_ACTIVITY_DETAILS_PATH).build(declaredActivityId, subActivityId),
                  studentHeaders()));

      BddLogger.then("the content of the sub-activity should be returned");
      var activity = details.get("activity");
      assertThat(activity.get("id").asText()).isEqualTo(subActivityId.toString());
      assertThat(activity.get("mainActivityId").asText()).isEqualTo(mainDraftId.toString());
      assertThat(activity.get("title").asText()).isEqualTo("Étape à consulter");
      assertThat(activity.get("description").asText()).contains("Consigne");
      assertThat(activity.get("recommendedCompletionContexts").asText()).isEqualTo("En groupe");
      assertThat(activity.get("startDate").asText()).isEqualTo("2027-03-01");
      assertThat(activity.get("endDate").asText()).isEqualTo("2027-03-31");
      assertThat(textsOf(activity.get("links"))).containsExactly("https://example.com/ressource");
      assertThat(activity.get("files")).hasSize(1);
      assertThat(activity.get("rights")).isEmpty();
    }

    @Test
    void thenASubActivityOfAnotherActivityShouldNotBeFoundFromTheDeclaredActivity()
        throws Exception {
      createPublishableSubActivity("Première étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity");
      var declaredActivityId = subscribe(mainDraftId);

      BddLogger.when("the student reads a sub-activity of another activity through it");
      BddLogger.then("it should return 404");
      webTestClient
          .get()
          .uri(SUB_ACTIVITY_DETAILS_PATH, declaredActivityId, FIRST_SUB_ACTIVITY_ID)
          .headers(studentHeaders())
          .exchange()
          .expectStatus()
          .isNotFound()
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo("ACTIVITY_NOT_FOUND");
    }

    @Test
    void thenAnotherStudentShouldNotReadTheSubActivityThroughTheDeclaredActivity()
        throws Exception {
      var subActivityId = createPublishableSubActivity("Première étape");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.and("a student enrolled in the published activity");
      var declaredActivityId = subscribe(mainDraftId);

      BddLogger.when("another student reads the sub-activity through this declared activity");
      BddLogger.then("it should return 403");
      webTestClient
          .get()
          .uri(SUB_ACTIVITY_DETAILS_PATH, declaredActivityId, subActivityId)
          .headers(secondStudentHeaders())
          .exchange()
          .expectStatus()
          .isForbidden();
    }

    @Test
    void thenASubActivityShouldBeConfigurableThroughTheDraftEndpointsAndPublished()
        throws Exception {
      BddLogger.when("adding a sub-activity with only a title");
      var subActivityId = createSubActivity(mainDraftId, "Étape à compléter");

      BddLogger.then("its detail should be readable before being completed");
      var initialContent =
          readJson(
              get(uri -> uri.path(CONTENT_PATH).build("DRAFT", subActivityId), staffHeaders()));
      assertThat(initialContent.get("title").asText()).isEqualTo("Étape à compléter");
      assertThat(initialContent.get("description").isNull()).isTrue();
      assertThat(initialContent.get("traceAllowedAssociations").asInt())
          .isEqualTo(TRACE_UNLIMITED_ITERATIONS);
      get(
          uri -> uri.path(BASE_PATH + "/DRAFT/{activityId}/presentation").build(subActivityId),
          staffHeaders());

      BddLogger.when("completing it through the draft update and file endpoints");
      patchDraft(
              subActivityId,
              Map.of(
                  "title", "Étape complétée",
                  "description", "<p>Consigne</p>",
                  "recommendedCompletionContexts", "En groupe",
                  "traceAllowedAssociations", 3,
                  "links", List.of("https://example.com/ressource"),
                  "enableCompletionPeriod", true,
                  "startDate", "2027-03-01",
                  "endDate", "2027-03-31"))
          .expectStatus()
          .isOk();
      uploadFile(subActivityId);

      BddLogger.then("the draft should hold its whole configuration");
      assertConfigured(
          readJson(
              get(uri -> uri.path(CONTENT_PATH).build("DRAFT", subActivityId), staffHeaders())));

      BddLogger.when("publishing the main draft");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the published sub-activity should hold its whole configuration");
      assertConfigured(
          readJson(
              get(
                  uri -> uri.path(CONTENT_PATH).build("PUBLISHED", subActivityId),
                  staffHeaders())));
    }

    @Test
    void thenTheFieldsOfAMainActivityShouldBeRejectedOnASubActivity() throws Exception {
      var subActivityId = createSubActivity(mainDraftId, "Première étape");

      BddLogger.then("the out-of-scope settings should be rejected with 400");
      Map.<String, Object>of(
              "thematic",
              "OTHER",
              "summary",
              "Résumé",
              "feedbackAllowedIterations",
              1,
              "enableReflection",
              true,
              "national",
              true)
          .forEach(
              (field, value) ->
                  patchDraft(subActivityId, Map.of(field, value))
                      .expectStatus()
                      .isBadRequest()
                      .expectBody()
                      .jsonPath("$.code")
                      .isEqualTo("SUB_ACTIVITY_FIELD_NOT_ALLOWED"));

      deleteMainDraft();
    }

    @Test
    void thenThePeriodOfASubActivityShouldStayWithinTheOneOfItsMainDraft() throws Exception {
      BddLogger.given("a main draft with a period and a sub-activity");
      patchPeriod(mainDraftId, "2027-03-01", "2027-03-31").expectStatus().isOk();
      var subActivityId = createSubActivity(mainDraftId, "Première étape");

      BddLogger.then("a period outside the one of the main draft should be rejected with 400");
      patchPeriod(subActivityId, "2027-02-28", "2027-03-15")
          .expectStatus()
          .isBadRequest()
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo("SUB_ACTIVITY_PERIOD_OUTSIDE_MAIN_ACTIVITY");

      BddLogger.and("a period matching the bounds of the main draft should be accepted");
      patchPeriod(subActivityId, "2027-03-01", "2027-03-31").expectStatus().isOk();

      deleteMainDraft();
    }

    @Test
    void thenThePeriodOfAMainDraftShouldCoverTheOnesOfItsSubActivities() throws Exception {
      BddLogger.given("a sub-activity with a period");
      var subActivityId = createSubActivity(mainDraftId, "Première étape");
      patchPeriod(subActivityId, "2027-03-10", "2027-03-20").expectStatus().isOk();

      BddLogger.then("a main period not covering it should be rejected with 400");
      patchPeriod(mainDraftId, "2027-03-15", "2027-03-31")
          .expectStatus()
          .isBadRequest()
          .expectBody()
          .jsonPath("$.code")
          .isEqualTo("ACTIVITY_PERIOD_EXCLUDES_SUB_ACTIVITIES");

      BddLogger.and("a main period covering it should be accepted");
      patchPeriod(mainDraftId, "2027-03-10", "2027-03-20").expectStatus().isOk();

      deleteMainDraft();
    }

    @Test
    void thenThePeriodOfEachSubActivityShouldBeListedWithItsMainActivity() throws Exception {
      BddLogger.given("a sub-activity with a period, followed by one without");
      var datedSubActivityId = createPublishableSubActivity("Étape datée");
      patchPeriod(datedSubActivityId, "2027-03-01", "2027-03-31").expectStatus().isOk();
      createPublishableSubActivity("Étape sans période");

      BddLogger.then("the content of the main draft should list the period of each sub-activity");
      assertListedPeriods(
          readJson(get(uri -> uri.path(CONTENT_PATH).build("DRAFT", mainDraftId), staffHeaders())));

      BddLogger.when("publishing the main draft");
      publish(mainDraftId).expectStatus().isOk();

      BddLogger.then("the content and the presentation of the activity should list them too");
      assertListedPeriods(
          readJson(
              get(uri -> uri.path(CONTENT_PATH).build("PUBLISHED", mainDraftId), staffHeaders())));
      assertListedPeriods(
          readJson(get(uri -> uri.path(PRESENTATION_PATH).build(mainDraftId), studentHeaders())));

      BddLogger.and("so should the details of the declared activity of an enrolled student");
      var declaredActivityId = subscribe(mainDraftId);
      assertListedPeriods(
          readJson(
              get(
                  uri ->
                      uri.path("/me/activity-progress/{declaredActivityId}")
                          .build(declaredActivityId),
                  studentHeaders())));
    }

    @Nested
    class AndPublishedWithAnEnrolledStudent {

      private UUID subActivityId;
      private UUID declaredActivityId;

      @BeforeEach
      void publishAndSubscribe() throws Exception {
        BddLogger.and("published with a sub-activity, and a student enrolled in it");
        subActivityId = createPublishableSubActivity("Étape suivie");
        publish(mainDraftId).expectStatus().isOk();
        declaredActivityId = subscribe(mainDraftId);
      }

      @Test
      void thenSubscribingShouldHaveCreatedTheDeclaredActivityOfTheSubActivity() {
        BddLogger.then("the declared activity of the sub-activity should exist");
        assertThat(declaredActivityIdsOf(subActivityId)).hasSize(1);

        BddLogger.when("the student reads the sub-activity");
        readSubActivity();

        BddLogger.then("no other declared activity should be created");
        assertThat(declaredActivityIdsOf(subActivityId)).hasSize(1);
      }

      @Test
      void thenANewSubActivityShouldGetTheDeclaredActivityOfTheStudentOncePublished()
          throws Exception {
        BddLogger.when("a sub-activity is added once the student unsubscribed");
        createDraftFromPublishedActivity();
        unsubscribe(mainDraftId);
        var newSubActivityId = createPublishableSubActivity("Étape ajoutée");

        BddLogger.then("it should have no declared activity before being published");
        assertThat(declaredActivityIdsOf(newSubActivityId)).isEmpty();

        BddLogger.when("the activity is published again");
        publish(mainDraftId).expectStatus().isOk();

        BddLogger.then("the student should get the declared activity of the new sub-activity");
        var newSubDeclaredActivityId = onlyDeclaredActivityIdOf(newSubActivityId);

        BddLogger.and("subscribing again should keep it");
        assertThat(subscribe(mainDraftId)).isEqualTo(declaredActivityId);
        assertThat(declaredActivityIdsOf(newSubActivityId))
            .containsExactly(newSubDeclaredActivityId);
      }

      @Test
      void thenTheDeclaredActivityOfTheSubActivityShouldNotBeListed() throws Exception {
        var subDeclaredActivityId = onlyDeclaredActivityIdOf(subActivityId);

        BddLogger.when("the student lists its declared activities");
        var body = getAllPages("/me/activity-progress", studentHeaders());

        BddLogger.then("the declared activity should be listed, not the one of the sub-activity");
        assertThat(body)
            .contains(declaredActivityId.toString())
            .doesNotContain(subDeclaredActivityId.toString());
      }

      @Test
      void thenTheDeclaredActivityOfTheSubActivityShouldSurviveAResubscription() throws Exception {
        var subDeclaredActivityId = onlyDeclaredActivityIdOf(subActivityId);

        BddLogger.when("the student unsubscribes");
        unsubscribe(mainDraftId);

        BddLogger.then("the declared activity of the sub-activity should be kept");
        assertThat(declaredActivityIdsOf(subActivityId)).containsExactly(subDeclaredActivityId);

        BddLogger.when("the student subscribes again");
        assertThat(subscribe(mainDraftId)).isEqualTo(declaredActivityId);

        BddLogger.then("the same declared activity of the sub-activity should be kept");
        assertThat(declaredActivityIdsOf(subActivityId)).containsExactly(subDeclaredActivityId);
      }

      @Test
      void thenTheStudentEndpointsShouldRejectTheDeclaredActivityOfTheSubActivity() {
        var subDeclaredActivityId = onlyDeclaredActivityIdOf(subActivityId);

        BddLogger.then("every student operation on it should be rejected with 409");
        expectSubActivityOperationNotAllowed(
            webTestClient
                .get()
                .uri(DECLARED_ACTIVITY_PATH, subDeclaredActivityId)
                .headers(studentHeaders()));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .get()
                .uri(SUB_ACTIVITY_DETAILS_PATH, subDeclaredActivityId, subActivityId)
                .headers(studentHeaders()));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .put()
                .uri("/me/activity-progress/finish/{declaredActivityId}", subDeclaredActivityId)
                .headers(studentHeaders()));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .put()
                .uri(DECLARED_ACTIVITY_PATH + "/reflection", subDeclaredActivityId)
                .headers(studentHeaders())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("reflection", "Une réflexion")));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .patch()
                .uri(DECLARED_ACTIVITY_PATH, subDeclaredActivityId)
                .headers(studentHeaders())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("valorized", true)));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .put()
                .uri(DECLARED_ACTIVITY_PATH + "/submit-for-assessment", subDeclaredActivityId)
                .headers(studentHeaders()));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .post()
                .uri(FEEDBACK_PATH + "/ask-for-feedback", subDeclaredActivityId)
                .headers(studentHeaders()));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .delete()
                .uri(DECLARED_ACTIVITY_PATH, subDeclaredActivityId)
                .headers(studentHeaders()));

        BddLogger.and("it should still exist");
        assertThat(declaredActivityIdsOf(subActivityId)).containsExactly(subDeclaredActivityId);
      }

      @Test
      void thenTheStaffEndpointsShouldRejectTheDeclaredActivityOfTheSubActivity() {
        var subDeclaredActivityId = onlyDeclaredActivityIdOf(subActivityId);

        BddLogger.then("every staff operation on it should be rejected with 409");
        expectSubActivityOperationNotAllowed(
            webTestClient
                .get()
                .uri(ASSESSMENT_DETAILS_PATH, subDeclaredActivityId)
                .headers(staffHeaders()));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .put()
                .uri(DECLARED_ACTIVITY_PATH + "/assessment", subDeclaredActivityId)
                .headers(staffHeaders())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("comment", "Bon travail")));
        expectSubActivityOperationNotAllowed(
            webTestClient
                .get()
                .uri(FEEDBACK_PATH + "/history", subDeclaredActivityId)
                .headers(staffHeaders()));
      }

      @Test
      void thenDeletingTheDeclaredActivityShouldDeleteTheOneOfTheSubActivity() {
        assertThat(declaredActivityIdsOf(subActivityId)).hasSize(1);
        unsubscribe(mainDraftId);

        BddLogger.when("the student deletes its declared activity");
        webTestClient
            .delete()
            .uri(DECLARED_ACTIVITY_PATH, declaredActivityId)
            .headers(studentHeaders())
            .exchange()
            .expectStatus()
            .isNoContent();

        BddLogger.then("the declared activity of the sub-activity should be deleted too");
        assertThat(declaredActivityIdsOf(subActivityId)).isEmpty();
        assertThat(declaredActivityIdsOf(mainDraftId)).isEmpty();
      }

      @Test
      void thenRemovingTheSubActivityShouldDeleteItsDeclaredActivity() throws Exception {
        assertThat(declaredActivityIdsOf(subActivityId)).hasSize(1);

        BddLogger.when("the sub-activity is removed after the student unsubscribed");
        createDraftFromPublishedActivity();
        unsubscribe(mainDraftId);
        deleteSubActivity(mainDraftId, subActivityId, staffHeaders()).expectStatus().isNoContent();

        BddLogger.and("the activity is published again");
        publish(mainDraftId).expectStatus().isOk();

        BddLogger.then("the declared activity of the sub-activity should be deleted with it");
        assertThat(publishedSubActivityIds(mainDraftId)).isEmpty();
        assertThat(declaredActivityIdsOf(subActivityId)).isEmpty();

        BddLogger.and("the declared activity of the student should remain");
        assertThat(declaredActivityIdsOf(mainDraftId)).containsExactly(declaredActivityId);
      }

      @Test
      void thenDeletingTheActivityDefinitivelyShouldDeleteItsDeclaredActivities() {
        assertThat(declaredActivityIdsOf(subActivityId)).hasSize(1);

        BddLogger.when("a super admin deletes the activity definitively");
        webTestClient
            .delete()
            .uri(BASE_PATH + "/{activityId}", mainDraftId)
            .headers(superAdminHeaders())
            .exchange()
            .expectStatus()
            .is2xxSuccessful();

        BddLogger.then("no declared activity of the activity or its sub-activity should remain");
        assertThat(declaredActivityIdsOf(subActivityId)).isEmpty();
        assertThat(declaredActivityIdsOf(mainDraftId)).isEmpty();
      }

      private void readSubActivity() {
        get(
            uri -> uri.path(SUB_ACTIVITY_DETAILS_PATH).build(declaredActivityId, subActivityId),
            studentHeaders());
      }

      private UUID onlyDeclaredActivityIdOf(UUID activityId) {
        var declaredActivityIds = declaredActivityIdsOf(activityId);
        assertThat(declaredActivityIds).hasSize(1);
        return declaredActivityIds.getFirst();
      }
    }

    @Nested
    class AndAStudentWhoReadOneOfItsSubActivities {

      private UUID subActivityId;
      private UUID declaredActivityId;
      private UUID subDeclaredActivityId;

      @BeforeEach
      void publishSubscribeAndReadTheSubActivity() throws Exception {
        BddLogger.and(
            "published as assessable with 1 trace allowed, and a sub-activity allowing 2");
        patchDraft(
                mainDraftId,
                Map.of("traceAllowedAssociations", 1, "assessment", Map.of("comment", true)))
            .expectStatus()
            .isOk();
        subActivityId = createPublishableSubActivity("Étape à documenter");
        patchDraft(subActivityId, Map.of("traceAllowedAssociations", 2)).expectStatus().isOk();
        publish(mainDraftId).expectStatus().isOk();

        BddLogger.and("a student enrolled in it who read the sub-activity");
        declaredActivityId = subscribe(mainDraftId);
        subDeclaredActivityId = UUID.fromString(subActivityDetails().get("id").asText());
      }

      @Test
      void thenTheDetailsOfTheSubActivityShouldExposeItsDeclaredActivity() throws Exception {
        BddLogger.when("the student reads the sub-activity again");
        var details = subActivityDetails();

        BddLogger.then("the details should give its declared activity and its content");
        assertThat(declaredActivityIdsOf(subActivityId)).containsExactly(subDeclaredActivityId);
        assertThat(details.get("id").asText()).isEqualTo(subDeclaredActivityId.toString());
        assertThat(details.get("activity").get("id").asText()).isEqualTo(subActivityId.toString());
        assertThat(details.get("activity").get("title").asText()).isEqualTo("Étape à documenter");
      }

      @Test
      void thenATraceAssociatedWithTheSubActivityShouldBeShownUnderItsMainActivity()
          throws Exception {
        BddLogger.when("the student associates a trace with the sub-activity");
        var traceId = createTrace("Trace de l'étape");
        associateTraces(subDeclaredActivityId, List.of(traceId)).expectStatus().isOk();

        BddLogger.then("the sub-activity should list the trace");
        assertThat(
                associationsOf("DECLARED_ACTIVITY", subDeclaredActivityId, false)
                    .get("traceAssociations")
                    .get(0)
                    .get("trace")
                    .get("id")
                    .asText())
            .isEqualTo(traceId.toString());

        BddLogger.and("the trace should list the sub-activity under its main activity");
        var declaredActivityAssociations =
            associationsOf("TRACE", traceId, false).get("declaredActivityAssociations");
        assertThat(declaredActivityAssociations).hasSize(1);
        var mainAssociation = declaredActivityAssociations.get(0);
        assertThat(mainAssociation.get("associationId").isNull()).isTrue();
        assertThat(mainAssociation.get("declaredActivity").get("id").asText())
            .isEqualTo(declaredActivityId.toString());
        assertThat(mainAssociation.get("subAssociations")).hasSize(1);
        var subDeclaredActivity =
            mainAssociation.get("subAssociations").get(0).get("subDeclaredActivity");
        assertThat(subDeclaredActivity.get("id").asText())
            .isEqualTo(subDeclaredActivityId.toString());
        assertThat(subDeclaredActivity.get("activityId").asText())
            .isEqualTo(subActivityId.toString());
        assertThat(subDeclaredActivity.get("status").asText()).isEqualTo("SUBSCRIBED");
      }

      @Test
      void thenATraceShouldBeAssociatedWithTheActivityAndItsSubActivityFromTheTrace()
          throws Exception {
        BddLogger.when("the student associates a trace with the activity and its sub-activity");
        var traceId = createTrace("Trace associée depuis la trace");
        var traceAssociations =
            readJson(
                    associateDeclaredActivities(
                            traceId, List.of(declaredActivityId, subDeclaredActivityId))
                        .expectStatus()
                        .isOk()
                        .expectBody(String.class)
                        .returnResult()
                        .getResponseBody())
                .get("declaredActivityAssociations");

        BddLogger.then("the trace should list the activity with its sub-activity under it");
        assertThat(traceAssociations).hasSize(1);
        var mainAssociation = traceAssociations.get(0);
        assertThat(mainAssociation.get("associationId").isNull()).isFalse();
        assertThat(mainAssociation.get("declaredActivity").get("id").asText())
            .isEqualTo(declaredActivityId.toString());
        assertThat(mainAssociation.get("subAssociations")).hasSize(1);
        var subAssociation = mainAssociation.get("subAssociations").get(0);
        assertThat(subAssociation.get("subDeclaredActivity").get("id").asText())
            .isEqualTo(subDeclaredActivityId.toString());

        BddLogger.and("the sub-activity should list the trace");
        assertThat(
                associationsOf("DECLARED_ACTIVITY", subDeclaredActivityId, false)
                    .get("traceAssociations")
                    .get(0)
                    .get("trace")
                    .get("id")
                    .asText())
            .isEqualTo(traceId.toString());

        BddLogger.when("the student dissociates the sub-activity from the trace");
        unassociateFromTrace(
                traceId, List.of(UUID.fromString(subAssociation.get("associationId").asText())))
            .expectStatus()
            .isNoContent();

        BddLogger.then("only the association with the activity should remain");
        var remainingAssociations =
            associationsOf("TRACE", traceId, false).get("declaredActivityAssociations");
        assertThat(remainingAssociations).hasSize(1);
        assertThat(remainingAssociations.get(0).get("associationId").asText())
            .isEqualTo(mainAssociation.get("associationId").asText());
        assertThat(remainingAssociations.get(0).get("subAssociations")).isEmpty();
        assertThat(
                associationsOf("DECLARED_ACTIVITY", subDeclaredActivityId, false)
                    .get("traceAssociations"))
            .isEmpty();
      }

      @Test
      void thenTheTraceLimitOfTheSubActivityShouldNotDependOnTheMainOne() throws Exception {
        BddLogger.then("the sub-activity should report its own limit of traces");
        assertThat(traceLimitOf(subDeclaredActivityId).get("max").asInt()).isEqualTo(2);

        BddLogger.when("two traces are associated with the sub-activity");
        associateTraces(
                subDeclaredActivityId, List.of(createTrace("Trace 1"), createTrace("Trace 2")))
            .expectStatus()
            .isOk();

        BddLogger.then("a third one should be refused");
        associateTraces(subDeclaredActivityId, List.of(createTrace("Trace 3")))
            .expectStatus()
            .isForbidden();

        BddLogger.and("the main activity should still accept the trace it allows");
        associateTraces(declaredActivityId, List.of(createTrace("Trace 4"))).expectStatus().isOk();
        assertThat(traceLimitOf(declaredActivityId).get("remaining").asInt()).isZero();
      }

      @Test
      void thenAssociatingWithTheSubActivityShouldBeRefusedOnceTheStudentLeftTheActivity()
          throws Exception {
        BddLogger.when("the student unsubscribes from the activity");
        unsubscribe(mainDraftId);

        BddLogger.then("associating a trace with the sub-activity should be rejected with 409");
        associateTraces(subDeclaredActivityId, List.of(createTrace("Trace refusée")))
            .expectStatus()
            .isEqualTo(409)
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("DECLARED_ACTIVITY_UNSUBSCRIBED");
      }

      @Test
      void thenTheAssociationsOfTheSubActivityShouldFollowTheEndOfTheActivity() throws Exception {
        BddLogger.given("a trace associated with the sub-activity");
        var traceId = createTrace("Trace d'une activité terminée");
        var associationId =
            UUID.fromString(
                readJson(
                        associateTraces(subDeclaredActivityId, List.of(traceId))
                            .expectStatus()
                            .isOk()
                            .expectBody(String.class)
                            .returnResult()
                            .getResponseBody())
                    .get("traceAssociations")
                    .get(0)
                    .get("associationId")
                    .asText());

        BddLogger.when("the student finishes the activity");
        finishTheDeclaredActivity();

        BddLogger.then("dissociating the trace from the sub-activity should be refused");
        unassociate(subDeclaredActivityId, List.of(associationId)).expectStatus().isEqualTo(409);

        BddLogger.and("the trace should hide the sub-activity when only ongoing ones are asked");
        assertThat(associationsOf("TRACE", traceId, true).get("declaredActivityAssociations"))
            .isEmpty();
        assertThat(
                associationsOf("TRACE", traceId, false)
                    .get("declaredActivityAssociations")
                    .get(0)
                    .get("subAssociations")
                    .get(0)
                    .get("subDeclaredActivity")
                    .get("status")
                    .asText())
            .isEqualTo("COMPLETED");

        BddLogger.and("the trace should be locked by the sub-activity, through its main activity");
        var lockedDeclaredActivity = lockedDeclaredActivitiesOf(traceId).get(0);
        assertThat(lockedDeclaredActivity.get("activityId").asText())
            .isEqualTo(subDeclaredActivityId.toString());
        assertThat(lockedDeclaredActivity.get("activityTitle").asText())
            .isEqualTo("Étape à documenter");
        assertThat(lockedDeclaredActivity.get("activityStatus").asText()).isEqualTo("COMPLETED");
        assertThat(lockedDeclaredActivity.get("mainActivityId").asText())
            .isEqualTo(declaredActivityId.toString());
        assertThat(lockedDeclaredActivity.get("mainActivityTitle").asText())
            .isEqualTo("Projet à publier");
      }

      @Test
      void thenDeletingTheDeclaredActivityShouldRemoveTheAssociationsOfTheSubActivity()
          throws Exception {
        BddLogger.given("a trace associated with the sub-activity");
        var traceId = createTrace("Trace d'une activité supprimée");
        associateTraces(subDeclaredActivityId, List.of(traceId)).expectStatus().isOk();

        BddLogger.when("the student unsubscribes and deletes its declared activity");
        unsubscribe(mainDraftId);
        webTestClient
            .delete()
            .uri(DECLARED_ACTIVITY_PATH, declaredActivityId)
            .headers(studentHeaders())
            .exchange()
            .expectStatus()
            .isNoContent();

        BddLogger.then("the trace should remain, without any association with the activity");
        assertThat(associationsOf("TRACE", traceId, false).get("declaredActivityAssociations"))
            .isEmpty();
      }

      @Test
      void thenSearchingTheTitleOfTheSubActivityShouldFindTheActivityWithItsSubActivities()
          throws Exception {
        BddLogger.when(
            "the student searches the activities to associate with the sub-activity title");
        var results = searchDeclaredActivitiesFor(createTrace("Trace à associer"), "documenter");

        BddLogger.then("the activity should be found with its sub-activity as a child");
        var activity = resultOf(results, declaredActivityId);
        assertThat(activity.get("title").asText()).isEqualTo("Projet à publier");
        assertThat(activity.get("description").isNull()).isTrue();
        assertThat(activity.get("children")).hasSize(1);
        var child = activity.get("children").get(0);
        assertThat(child.get("id").asText()).isEqualTo(subDeclaredActivityId.toString());
        assertThat(child.get("title").asText()).isEqualTo("Étape à documenter");
        assertThat(child.get("category").isNull()).isTrue();
        assertThat(child.get("description").isNull()).isTrue();
        assertThat(child.get("children")).isEmpty();
        assertSearchFlags(child, false, false);
      }

      @Test
      void thenTheSearchShouldFlagTheSubActivityOnItsOwn() throws Exception {
        BddLogger.given("a trace associated with the main activity only");
        var traceId = createTrace("Trace de l'activité");
        associateTraces(declaredActivityId, List.of(traceId)).expectStatus().isOk();

        BddLogger.when("the activities are searched for that trace");
        var results = searchDeclaredActivitiesFor(traceId, "documenter");

        BddLogger.then("the main activity should be disabled, not its sub-activity");
        assertSearchFlags(resultOf(results, declaredActivityId), true, false);
        assertSearchFlags(childOf(results), false, false);
      }

      @Test
      void thenTheSearchShouldDisableTheSubActivityOnceAssociatedOrFull() throws Exception {
        BddLogger.given("two traces associated with the sub-activity, which reaches its limit");
        var associatedTraceId = createTrace("Trace de l'étape");
        associateTraces(subDeclaredActivityId, List.of(associatedTraceId, createTrace("Trace 2")))
            .expectStatus()
            .isOk();

        BddLogger.when("the activities are searched for one of them and for another trace");
        var resultsForTheAssociatedTrace =
            searchDeclaredActivitiesFor(associatedTraceId, "documenter");
        var resultsForAnotherTrace =
            searchDeclaredActivitiesFor(createTrace("Trace libre"), "documenter");

        BddLogger.then("the sub-activity should be disabled, as associated then as full");
        assertSearchFlags(childOf(resultsForTheAssociatedTrace), true, false);
        assertSearchFlags(childOf(resultsForAnotherTrace), true, true);

        BddLogger.and("the main activity should stay selectable for both traces");
        assertSearchFlags(resultOf(resultsForTheAssociatedTrace, declaredActivityId), false, false);
        assertSearchFlags(resultOf(resultsForAnotherTrace, declaredActivityId), false, false);
      }

      @Test
      void thenTheSearchShouldDisableTheSubActivitiesOfAFinishedActivity() throws Exception {
        BddLogger.given("the student finished the activity");
        finishTheDeclaredActivity();

        BddLogger.when("the activities are searched for a trace");
        var results = searchDeclaredActivitiesFor(createTrace("Trace tardive"), "documenter");

        BddLogger.then("the activity and its sub-activity should be disabled");
        assertSearchFlags(resultOf(results, declaredActivityId), true, false);
        assertSearchFlags(childOf(results), true, false);
      }

      @Test
      void thenAskingForFeedbackShouldKeepTheAssociationsOfTheSubActivityInTheSnapshot()
          throws Exception {
        BddLogger.given("a trace associated with the sub-activity");
        var traceId = createTrace("Trace de l'étape à commenter");
        associateTraces(subDeclaredActivityId, List.of(traceId)).expectStatus().isOk();

        BddLogger.when("the student asks for feedback on the activity");
        var feedbackId = askForFeedback();

        BddLogger.then("the snapshot should keep the trace under the sub-activity only");
        var associations =
            feedbackJpaRepository.findById(feedbackId).orElseThrow().getAssociations();
        assertThat(associations.traces()).isEmpty();
        assertThat(associations.subAssociations()).hasSize(1);
        var subAssociations = associations.subAssociations().getFirst();
        assertThat(subAssociations.subActivityId()).isEqualTo(subActivityId);
        assertThat(subAssociations.traces())
            .extracting(AssociationsJson.TraceSnapshot::id)
            .containsExactly(traceId);
      }

      @Test
      void thenTheFeedbackDetailsShouldListTheSubActivityWithItsTraceAndLeadToItsContent()
          throws Exception {
        BddLogger.given("a feedback asked with a trace associated with the sub-activity");
        var traceId = createTrace("Trace de l'étape à relire");
        associateTraces(subDeclaredActivityId, List.of(traceId)).expectStatus().isOk();
        var feedbackId = askForFeedback();

        BddLogger.and("another staff holding only the feedback right on the activity");
        defineTheRightsOfAnotherStaff(List.of("FEEDBACK"));

        BddLogger.when("the student and that staff read the details of the feedback");
        var studentDetails = feedbackDetails("STUDENT", feedbackId, studentHeaders());
        var staffDetails = feedbackDetails("STAFF", feedbackId, anotherStaffHeaders());

        BddLogger.then("both should list the sub-activity with the trace kept under it");
        assertTheSubActivityHoldsTheTrace(studentDetails, traceId);
        assertTheSubActivityHoldsTheTrace(staffDetails, traceId);

        BddLogger.and("that staff should read the content of the sub-activity");
        var content =
            readJson(
                get(
                    uri -> uri.path(CONTENT_PATH).build("PUBLISHED", subActivityId),
                    anotherStaffHeaders()));
        assertThat(content.get("mainActivityId").asText()).isEqualTo(mainDraftId.toString());
        assertThat(content.get("title").asText()).isEqualTo("Étape à documenter");

        defineTheRightsOfAnotherStaff(List.of());
      }

      @Test
      void thenTheAssessmentDetailsShouldListTheSubActivityWithItsTrace() throws Exception {
        BddLogger.given("a submission with a trace associated with the sub-activity");
        var traceId = createTrace("Trace de l'étape à évaluer");
        associateTraces(subDeclaredActivityId, List.of(traceId)).expectStatus().isOk();
        webTestClient
            .put()
            .uri(DECLARED_ACTIVITY_PATH + "/submit-for-assessment", declaredActivityId)
            .headers(studentHeaders())
            .exchange()
            .expectStatus()
            .isNoContent();

        BddLogger.and("another staff holding only the evaluation right on the activity");
        defineTheRightsOfAnotherStaff(List.of("EVALUATION"));

        BddLogger.when("that staff reads the details of the submission");
        var details =
            readJson(
                get(
                    uri -> uri.path(ASSESSMENT_DETAILS_PATH).build(declaredActivityId),
                    anotherStaffHeaders()));

        BddLogger.then("they should list the sub-activity with the trace associated with it");
        assertTheSubActivityHoldsTheTrace(details, traceId);

        defineTheRightsOfAnotherStaff(List.of());
      }

      private JsonNode feedbackDetails(
          String userCategory, UUID feedbackId, Consumer<HttpHeaders> headers) throws Exception {
        return readJson(
            get(uri -> uri.path(FEEDBACK_DETAILS_PATH).build(userCategory, feedbackId), headers));
      }

      private void assertTheSubActivityHoldsTheTrace(JsonNode details, UUID traceId) {
        assertThat(idsOf(details.get("activity").get("subActivities")))
            .containsExactly(subActivityId);
        var associations = details.get("associations");
        assertThat(associations.get("traces")).isEmpty();
        assertThat(associations.get("subAssociations")).hasSize(1);
        var subAssociation = associations.get("subAssociations").get(0);
        assertThat(subAssociation.get("subActivityId").asText())
            .isEqualTo(subActivityId.toString());
        assertThat(idsOf(subAssociation.get("traces"))).containsExactly(traceId);
        assertThat(subAssociation.get("skillProgresses")).isEmpty();
        assertThat(subAssociation.get("declaredExperiences")).isEmpty();
      }

      private void defineTheRightsOfAnotherStaff(List<String> rights) {
        Map<String, Object> author =
            Map.of(
                "staffId",
                STAFF_ID,
                "rights",
                List.of(
                    "LEADER",
                    "EDIT",
                    "MANAGE_AUTHORIZATIONS",
                    "FEEDBACK",
                    "EVALUATION",
                    "PUBLISH"));
        List<Map<String, Object>> authorizations =
            rights.isEmpty()
                ? List.of(author)
                : List.of(author, Map.of("staffId", ANOTHER_STAFF_ID, "rights", rights));
        webTestClient
            .put()
            .uri(BASE_PATH + "/PUBLISHED/{activityId}/authorizations", mainDraftId)
            .headers(staffHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("authorizations", authorizations))
            .exchange()
            .expectStatus()
            .isOk();
      }

      private UUID askForFeedback() throws Exception {
        var body =
            webTestClient
                .post()
                .uri(FEEDBACK_PATH + "/ask-for-feedback", declaredActivityId)
                .headers(studentHeaders())
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        return UUID.fromString(readJson(body).get("id").asText());
      }

      private JsonNode subActivityDetails() throws Exception {
        return readJson(
            get(
                uri -> uri.path(SUB_ACTIVITY_DETAILS_PATH).build(declaredActivityId, subActivityId),
                studentHeaders()));
      }

      private UUID createTrace(String title) throws Exception {
        var body =
            webTestClient
                .post()
                .uri("/me/traces")
                .headers(studentHeaders())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("title", title, "language", "FRENCH", "authorType", "PERSONAL"))
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        return UUID.fromString(readJson(body).get("traceId").asText());
      }

      private WebTestClient.ResponseSpec associateTraces(UUID elementId, List<UUID> traceIds) {
        return webTestClient
            .post()
            .uri(ASSOCIATIONS_PATH + "/TRACE", "DECLARED_ACTIVITY", elementId)
            .headers(studentHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("idsToAssociate", traceIds))
            .exchange();
      }

      private WebTestClient.ResponseSpec unassociate(UUID elementId, List<UUID> associationIds) {
        return webTestClient
            .method(HttpMethod.DELETE)
            .uri(ASSOCIATIONS_PATH, "DECLARED_ACTIVITY", elementId)
            .headers(studentHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("idsToDelete", associationIds))
            .exchange();
      }

      private WebTestClient.ResponseSpec associateDeclaredActivities(
          UUID traceId, List<UUID> declaredActivityIds) {
        return webTestClient
            .post()
            .uri(ASSOCIATIONS_PATH + "/DECLARED_ACTIVITY", "TRACE", traceId)
            .headers(studentHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("idsToAssociate", declaredActivityIds))
            .exchange();
      }

      private WebTestClient.ResponseSpec unassociateFromTrace(
          UUID traceId, List<UUID> associationIds) {
        return webTestClient
            .method(HttpMethod.DELETE)
            .uri(ASSOCIATIONS_PATH, "TRACE", traceId)
            .headers(studentHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("idsToDelete", associationIds))
            .exchange();
      }

      private JsonNode associationsOf(String contextType, UUID elementId, boolean onlyNotCompleted)
          throws Exception {
        return readJson(
            get(
                uri ->
                    uri.path(ASSOCIATIONS_PATH)
                        .queryParam("onlyNotCompleted", onlyNotCompleted)
                        .build(contextType, elementId),
                studentHeaders()));
      }

      private JsonNode traceLimitOf(UUID elementId) throws Exception {
        var limits =
            readJson(
                get(
                    uri ->
                        uri.path(ASSOCIATIONS_PATH + "/limits")
                            .build("DECLARED_ACTIVITY", elementId),
                    studentHeaders()));
        for (var limit : limits) {
          if ("TRACE".equals(limit.get("associatedContextType").asText())) {
            return limit;
          }
        }
        throw new AssertionError("No limit of traces for " + elementId);
      }

      private void finishTheDeclaredActivity() {
        webTestClient
            .put()
            .uri(DECLARED_ACTIVITY_PATH + "/reflection", declaredActivityId)
            .headers(studentHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("reflection", "Ma prise de recul"))
            .exchange()
            .expectStatus()
            .isOk();
        webTestClient
            .put()
            .uri("/me/activity-progress/finish/{declaredActivityId}", declaredActivityId)
            .headers(studentHeaders())
            .exchange()
            .expectStatus()
            .isNoContent();
      }

      private JsonNode lockedDeclaredActivitiesOf(UUID traceId) throws Exception {
        var body =
            webTestClient
                .post()
                .uri("/me/traces/locked-declared-activities")
                .headers(studentHeaders())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(traceId))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        return readJson(body).get(0).get("lockedDeclaredActivities");
      }

      private JsonNode searchDeclaredActivitiesFor(UUID traceId, String keyword) throws Exception {
        return readJson(
                get(
                    uri ->
                        uri.path(ASSOCIATIONS_PATH + "/DECLARED_ACTIVITY/search")
                            .queryParam("keyword", keyword)
                            .build("TRACE", traceId),
                    studentHeaders()))
            .get("data");
      }

      private JsonNode resultOf(JsonNode results, UUID id) {
        for (var result : results) {
          if (id.toString().equals(result.get("id").asText())) {
            return result;
          }
        }
        throw new AssertionError("No search result for " + id);
      }

      private JsonNode childOf(JsonNode results) {
        return resultOf(results, declaredActivityId).get("children").get(0);
      }

      private void assertSearchFlags(JsonNode result, boolean disabled, boolean limitReached) {
        assertThat(result.get("disabled").asBoolean()).isEqualTo(disabled);
        assertThat(result.get("limitReached").asBoolean()).isEqualTo(limitReached);
      }
    }

    private void assertConfigured(JsonNode content) {
      assertThat(content.get("title").asText()).isEqualTo("Étape complétée");
      assertThat(content.get("description").asText()).contains("Consigne");
      assertThat(content.get("recommendedCompletionContexts").asText()).isEqualTo("En groupe");
      assertThat(content.get("startDate").asText()).isEqualTo("2027-03-01");
      assertThat(content.get("endDate").asText()).isEqualTo("2027-03-31");
      assertThat(content.get("traceAllowedAssociations").asInt()).isEqualTo(3);
      assertThat(content.get("links").get(0).asText()).isEqualTo("https://example.com/ressource");
      assertThat(content.get("files")).hasSize(1);
      assertThat(content.get("rights")).isNotEmpty();
    }

    private void assertListedPeriods(JsonNode activity) {
      var subActivities = activity.get("subActivities");
      assertThat(subActivities).hasSize(2);
      assertThat(subActivities.get(0).get("startDate").asText()).isEqualTo("2027-03-01");
      assertThat(subActivities.get(0).get("endDate").asText()).isEqualTo("2027-03-31");
      assertThat(subActivities.get(1).hasNonNull("startDate")).isFalse();
      assertThat(subActivities.get(1).hasNonNull("endDate")).isFalse();
    }

    private WebTestClient.ResponseSpec patchPeriod(UUID draftId, String startDate, String endDate) {
      return patchDraft(
          draftId,
          Map.of("enableCompletionPeriod", true, "startDate", startDate, "endDate", endDate));
    }

    private void uploadFile(UUID draftId) {
      var multipart = new MultipartBodyBuilder();
      multipart
          .part("file", new ByteArrayResource("contenu".getBytes(StandardCharsets.UTF_8)))
          .filename("consigne.pdf")
          .contentType(MediaType.APPLICATION_PDF);
      webTestClient
          .post()
          .uri(BASE_PATH + "/draft/{draftId}/file", draftId)
          .headers(staffHeaders())
          .contentType(MediaType.MULTIPART_FORM_DATA)
          .body(BodyInserters.fromMultipartData(multipart.build()))
          .exchange()
          .expectStatus()
          .isCreated();
    }

    private void deleteMainDraft() {
      webTestClient
          .delete()
          .uri(BASE_PATH + "/draft/{draftId}", mainDraftId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .is2xxSuccessful();
    }

    private UUID createPublishableSubActivity(String title) throws Exception {
      var subActivityId = createSubActivity(mainDraftId, title);
      patchDraft(
              subActivityId,
              Map.of(
                  "description",
                  "<p>Consigne</p>",
                  "recommendedCompletionContexts",
                  "<p>Ma consigne</p>"))
          .expectStatus()
          .isOk();
      return subActivityId;
    }

    private void createDraftFromPublishedActivity() {
      webTestClient
          .post()
          .uri(BASE_PATH + "/create-draft/{activityId}", mainDraftId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .isOk();
    }

    private WebTestClient.ResponseSpec publish(UUID draftId) {
      return webTestClient
          .post()
          .uri(BASE_PATH + "/publish/{draftId}", draftId)
          .headers(staffHeaders())
          .exchange();
    }

    private UUID subscribe(UUID activityId) throws Exception {
      var body =
          webTestClient
              .post()
              .uri("/me/activity-progress/subscribe/{activityId}", activityId)
              .headers(studentHeaders())
              .contentType(MediaType.APPLICATION_JSON)
              .bodyValue(Map.of())
              .exchange()
              .expectStatus()
              .isCreated()
              .expectBody(String.class)
              .returnResult()
              .getResponseBody();
      return UUID.fromString(readJson(body).get("createdItemId").asText());
    }

    private void unsubscribe(UUID activityId) {
      webTestClient
          .method(HttpMethod.DELETE)
          .uri("/me/activity-progress/unsubscribe")
          .headers(studentHeaders())
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(List.of(activityId))
          .exchange()
          .expectStatus()
          .isOk();
    }

    private void enableStudentNotifications() {
      webTestClient
          .patch()
          .uri("/me/preferences/notification")
          .headers(studentHeaders())
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(Map.of("notificationEnabled", true))
          .exchange()
          .expectStatus()
          .isNoContent();
    }

    private List<JsonNode> studentNotificationsOf(UUID elementId) throws Exception {
      var notifications =
          readJson(
                  get(
                      uri ->
                          uri.path("/me/notifications/STUDENT").queryParam("pageSize", 100).build(),
                      studentHeaders()))
              .get("data");
      return StreamSupport.stream(notifications.spliterator(), false)
          .filter(
              notification -> elementId.toString().equals(notification.get("elementId").asText()))
          .toList();
    }

    private List<String> textsOf(JsonNode values) {
      return StreamSupport.stream(values.spliterator(), false).map(JsonNode::asText).toList();
    }

    private List<UUID> publishedSubActivityIds(UUID activityId) throws Exception {
      return idsOf(
          readJson(
                  get(uri -> uri.path(CONTENT_PATH).build("PUBLISHED", activityId), staffHeaders()))
              .get("subActivities"));
    }

    private int traceAllowedAssociationsOf(String status, UUID id) throws Exception {
      var body = get(uri -> uri.path(CONTENT_PATH).build(status, id), staffHeaders());
      return readJson(body).get("traceAllowedAssociations").asInt();
    }

    private void expectNoDraft(UUID draftId) {
      webTestClient
          .get()
          .uri(CONTENT_PATH, "DRAFT", draftId)
          .headers(staffHeaders())
          .exchange()
          .expectStatus()
          .isNotFound();
    }
  }

  private UUID createDraft(String title) throws Exception {
    var body =
        webTestClient
            .post()
            .uri(BASE_PATH + "/draft")
            .headers(staffHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("title", title))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();
    return UUID.fromString(readJson(body).get("draftId").asText());
  }

  private UUID createSubActivity(UUID draftId, String title) throws Exception {
    var body =
        postSubActivity(draftId, Map.of("title", title), staffHeaders())
            .expectStatus()
            .isCreated()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();
    return UUID.fromString(readJson(body).get("draftId").asText());
  }

  private WebTestClient.ResponseSpec postSubActivity(
      UUID draftId, Map<String, Object> body, Consumer<HttpHeaders> headers) {
    return webTestClient
        .post()
        .uri(SUB_ACTIVITIES_PATH, draftId)
        .headers(headers)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(body)
        .exchange();
  }

  private WebTestClient.ResponseSpec putSubActivitiesOrder(
      UUID draftId, List<UUID> subActivityIds, Consumer<HttpHeaders> headers) {
    return webTestClient
        .put()
        .uri(SUB_ACTIVITIES_ORDER_PATH, draftId)
        .headers(headers)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(subActivityIds)
        .exchange();
  }

  private WebTestClient.ResponseSpec deleteSubActivity(
      UUID draftId, UUID subActivityId, Consumer<HttpHeaders> headers) {
    return webTestClient
        .delete()
        .uri(SUB_ACTIVITY_PATH, draftId, subActivityId)
        .headers(headers)
        .exchange();
  }

  private UUID duplicate(UUID activityId, String title) throws Exception {
    var body =
        webTestClient
            .post()
            .uri(BASE_PATH + "/duplicate/{activityId}", activityId)
            .headers(staffHeaders())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("title", title))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();
    return UUID.fromString(readJson(body).get("draftId").asText());
  }

  private WebTestClient.ResponseSpec patchDraft(UUID draftId, Map<String, Object> body) {
    return patchDraft(draftId, body, staffHeaders());
  }

  private WebTestClient.ResponseSpec patchDraft(
      UUID draftId, Map<String, Object> body, Consumer<HttpHeaders> headers) {
    return webTestClient
        .patch()
        .uri(BASE_PATH + "/{draftId}", draftId)
        .headers(headers)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(body)
        .exchange();
  }

  private String get(Function<UriBuilder, URI> uri, Consumer<HttpHeaders> headers) {
    return webTestClient
        .get()
        .uri(uri)
        .headers(headers)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .returnResult()
        .getResponseBody();
  }

  private String getAllPages(String path, Consumer<HttpHeaders> headers) throws Exception {
    var pages = new StringBuilder();
    var totalPages = 1;
    for (var page = 0; page < totalPages; page++) {
      var pageNumber = page;
      var body =
          get(
              uri ->
                  uri.path(path).queryParam("page", pageNumber).queryParam("pageSize", 100).build(),
              headers);
      totalPages = readJson(body).get("page").get("totalPages").asInt();
      pages.append(body);
    }
    return pages.toString();
  }

  private void expectSubActivityOperationNotAllowed(WebTestClient.RequestHeadersSpec<?> request) {
    request
        .exchange()
        .expectStatus()
        .isEqualTo(409)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(SUB_ACTIVITY_OPERATION_NOT_ALLOWED);
  }

  private JsonNode readJson(String body) throws Exception {
    return objectMapper.readTree(body);
  }

  private List<UUID> idsOf(JsonNode subActivities) {
    return StreamSupport.stream(subActivities.spliterator(), false)
        .map(subActivity -> UUID.fromString(subActivity.get("id").asText()))
        .toList();
  }

  private List<UUID> declaredActivityIdsOf(UUID activityId) {
    return declaredActivityJpaRepository
        .findAll(
            (root, query, builder) -> builder.equal(root.get("activity").get("id"), activityId))
        .stream()
        .map(DeclaredActivityEntity::getId)
        .toList();
  }

  private Consumer<HttpHeaders> studentHeaders() {
    return headers -> withContext(headers, studentPayload, studentSignature);
  }

  private Consumer<HttpHeaders> secondStudentHeaders() {
    return headers -> withContext(headers, secondStudentPayload, secondStudentSignature);
  }

  private Consumer<HttpHeaders> staffHeaders() {
    return headers -> withContext(headers, staffPayload, staffSignature);
  }

  private Consumer<HttpHeaders> anotherStaffHeaders() {
    return headers -> withContext(headers, anotherStaffPayload, anotherStaffSignature);
  }

  private Consumer<HttpHeaders> superAdminHeaders() {
    return headers -> withContext(headers, superAdminPayload, superAdminSignature);
  }

  private void withContext(HttpHeaders headers, String payload, String signature) {
    headers.add(HttpHeaders.ACCEPT_LANGUAGE, ELanguage.FRENCH.getCode());
    headers.add(AvenirsSecurityHeaders.SIGNED_CONTEXT, payload);
    headers.add(AvenirsSecurityHeaders.CONTEXT_SIGNATURE, signature);
  }
}
