package fr.avenirsesr.portfolio.user.infrastructure.adapter.client;

import static org.assertj.core.api.Assertions.assertThat;

import fr.avenirsesr.portfolio.common.group.application.adapter.dto.GroupDTO;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReferenceData;
import fr.avenirsesr.portfolio.common.group.domain.model.enums.EGroupType;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReferenceData;
import fr.avenirsesr.portfolio.common.security.infrastructure.adapter.model.AvenirsSecurityHeaders;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;

class GroupClientImplTest {

  private static final UUID GROUP_ID = UUID.fromString("4a1b1f8e-3f0a-4f4b-8f9e-6c9a0c0f1a33");
  private static final UUID INSTITUTION_ID =
      UUID.fromString("6a3c1f8e-3f0a-4f4b-8f9e-6c9a0c0f1a55");
  private static final String INSTITUTION_NAME = "institution-name";
  private static final UUID PARENT_ID = UUID.fromString("5d2c2f8e-3f0a-4f4b-8f9e-6c9a0c0f1a44");
  private static final String PARENT_NAME = "parent-name";
  private static final int USERS_COUNT = 1;

  private MockWebServer mockWebServer;
  private GroupClientImpl client;

  @BeforeEach
  void setUp() throws IOException {
    mockWebServer = new MockWebServer();
    mockWebServer.start();

    WebClient webClient = WebClient.builder().build();
    client = new GroupClientImpl(webClient);

    ReflectionTestUtils.setField(
        client, "groupEndpoint", mockWebServer.url("/back-office/groups").toString());
    ReflectionTestUtils.setField(client, "apiKey", "test-key");
  }

  @AfterEach
  void tearDown() throws IOException {
    mockWebServer.shutdown();
  }

  @Test
  void shouldReturnGroupWhenBackOfficeRespondsSuccessfully() throws InterruptedException {
    BddLogger.given("a back-office knowing the group");
    String responseBody =
        """
        {
            "id": "%s",
            "name": "Licence 3 Informatique",
            "type": "PROGRAM_OPTION",
            "institution": {"id": "%s", "name": "%s"},
            "parent": {"id": "%s", "name": "%s", "type": "PROGRAM"},
            "usersCount": %d
        }
        """
            .formatted(
                GROUP_ID, INSTITUTION_ID, INSTITUTION_NAME, PARENT_ID, PARENT_NAME, USERS_COUNT);
    mockWebServer.enqueue(
        new MockResponse().setBody(responseBody).addHeader("Content-Type", "application/json"));

    BddLogger.when("fetching the group by id");
    Optional<GroupReadModel> result = client.getById(GROUP_ID);

    BddLogger.then("the group is returned as a read model and the api key is sent");
    assertThat(result)
        .contains(
            new GroupReadModel(
                GROUP_ID,
                "Licence 3 Informatique",
                EGroupType.PROGRAM_OPTION,
                new InstitutionReferenceData(INSTITUTION_ID, INSTITUTION_NAME),
                new GroupReferenceData(PARENT_ID, PARENT_NAME, EGroupType.PROGRAM),
                USERS_COUNT));

    RecordedRequest request = mockWebServer.takeRequest();
    assertThat(request.getPath()).isEqualTo("/back-office/groups/" + GROUP_ID);
    assertThat(request.getHeader(AvenirsSecurityHeaders.API_KEY)).isEqualTo("test-key");
  }

  @Test
  void shouldReturnEmptyWhenGroupIsUnknown() {
    BddLogger.given("a back-office answering 404 for the group");
    mockWebServer.enqueue(new MockResponse().setResponseCode(404));

    BddLogger.when("fetching the group by id");
    Optional<GroupReadModel> result = client.getById(GROUP_ID);

    BddLogger.then("no group is returned");
    assertThat(result).isEmpty();
  }

  @Test
  void shouldReturnProgramOfGroupWhenBackOfficeRespondsSuccessfully() throws InterruptedException {
    BddLogger.given("a back-office resolving the program of the group");
    String responseBody =
        """
        {
            "id": "%s",
            "name": "Licence Informatique",
            "type": "PROGRAM",
            "institution": {"id": "%s", "name": "%s"},
            "parent": null,
            "usersCount": %d
        }
        """
            .formatted(PARENT_ID, INSTITUTION_ID, INSTITUTION_NAME, USERS_COUNT);
    mockWebServer.enqueue(
        new MockResponse().setBody(responseBody).addHeader("Content-Type", "application/json"));

    BddLogger.when("fetching the program of the group");
    Optional<GroupDTO> result = client.getProgramOfGroup(GROUP_ID);

    BddLogger.then("the program is returned and the program sub-resource is called");
    assertThat(result).isPresent();
    assertThat(result.get().id()).isEqualTo(PARENT_ID);
    assertThat(result.get().type()).isEqualTo(EGroupType.PROGRAM);
    assertThat(result.get().parent()).isNull();

    RecordedRequest request = mockWebServer.takeRequest();
    assertThat(request.getPath()).isEqualTo("/back-office/groups/" + GROUP_ID + "/program");
    assertThat(request.getHeader(AvenirsSecurityHeaders.API_KEY)).isEqualTo("test-key");
  }

  @Test
  void shouldReturnEmptyWhenTheGroupHasNoProgram() {
    BddLogger.given("a back-office answering 404 for the program of the group");
    mockWebServer.enqueue(new MockResponse().setResponseCode(404));

    BddLogger.when("fetching the program of the group");
    Optional<GroupDTO> result = client.getProgramOfGroup(GROUP_ID);

    BddLogger.then("no program is returned");
    assertThat(result).isEmpty();
  }

  @Test
  void shouldReturnEmptyWhenBackOfficeFails() {
    BddLogger.given("a back-office answering 500");
    mockWebServer.enqueue(new MockResponse().setResponseCode(500));

    BddLogger.when("fetching the group by id");
    Optional<GroupReadModel> result = client.getById(GROUP_ID);

    BddLogger.then("no group is returned and no exception escapes the client");
    assertThat(result).isEmpty();
  }
}
