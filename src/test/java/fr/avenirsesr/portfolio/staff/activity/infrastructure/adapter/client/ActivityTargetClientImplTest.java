package fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import fr.avenirsesr.portfolio.user.domain.port.output.client.GroupClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.InstitutionClient;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActivityTargetClientImplTest {

  @Mock private InstitutionClient institutionClient;
  @Mock private GroupClient groupClient;

  @InjectMocks private ActivityTargetClientImpl client;

  @Test
  void shouldReturnTheKnownInstitutionsAsReadModelsAndOmitTheUnknownOnes() {
    BddLogger.given("an institution known by the back-office and an unknown one");
    UUID id = UUID.randomUUID();
    UUID unknownId = UUID.randomUUID();
    UUID parentId = UUID.randomUUID();
    var dto = new InstitutionDTO(id, "IUT de Rennes", EInstitutionType.SECONDARY, parentId);
    when(institutionClient.getById(id)).thenReturn(Optional.of(dto));
    when(institutionClient.getById(unknownId)).thenReturn(Optional.empty());

    BddLogger.when("getting the institutions by ids");
    Map<UUID, InstitutionReadModel> result = client.getInstitutionsByIds(List.of(id, unknownId));

    BddLogger.then("only the known institution should be returned, as a read model");
    var expected =
        new InstitutionReadModel(id, "IUT de Rennes", EInstitutionType.SECONDARY, parentId);
    assertEquals(Map.of(id, expected), result);
  }

  @Test
  void shouldReturnTheKnownGroupsAsReadModelsWithTheirReferences() {
    BddLogger.given("a group known by the back-office, with its institution and parent");
    UUID id = UUID.randomUUID();
    UUID institutionId = UUID.randomUUID();
    UUID parentId = UUID.randomUUID();
    var dto =
        new GroupDTO(
            id,
            "BUT Informatique - Parcours IA",
            EGroupType.PROGRAM_OPTION,
            new InstitutionReferenceDTO(institutionId, "IUT de Rennes"),
            new GroupReferenceDTO(parentId, "BUT Informatique", EGroupType.PROGRAM),
            42);
    when(groupClient.getById(id)).thenReturn(Optional.of(dto));

    BddLogger.when("getting the groups by ids");
    Map<UUID, GroupReadModel> result = client.getGroupsByIds(List.of(id));

    BddLogger.then("the group should be returned as a read model, references included");
    var expected =
        new GroupReadModel(
            id,
            "BUT Informatique - Parcours IA",
            EGroupType.PROGRAM_OPTION,
            new InstitutionReferenceData(institutionId, "IUT de Rennes"),
            new GroupReferenceData(parentId, "BUT Informatique", EGroupType.PROGRAM),
            42);
    assertEquals(Map.of(id, expected), result);
  }

  @Test
  void shouldFetchADuplicatedIdOnlyOnce() {
    BddLogger.given("the same group id requested twice");
    UUID id = UUID.randomUUID();
    when(groupClient.getById(id)).thenReturn(Optional.empty());

    BddLogger.when("getting the groups by ids");
    client.getGroupsByIds(List.of(id, id));

    BddLogger.then("the back-office should be called once for that id");
    verify(groupClient, times(1)).getById(id);
  }
}
