package fr.avenirsesr.portfolio.activity.application.adapter.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityStaffLibraryDtoMapperImpl;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.StaffInfoDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffLibraryData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.UserFixture;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ActivityStaffLibraryDtoMapperTest {

  @Spy private StaffInfoDtoMapper staffInfoDtoMapper = Mappers.getMapper(StaffInfoDtoMapper.class);

  @InjectMocks private ActivityStaffLibraryDtoMapperImpl mapper;

  private Staff aStaff(String firstName, String lastName) {
    var user = UserFixture.create().withFirstName(firstName).withLastName(lastName).toModel();
    return Staff.create(user, "staff@email.com", "bio");
  }

  @Test
  void shouldMapAllFieldsAndLeaders() {
    BddLogger.given("a library data with a leader");
    UUID activityId = UUID.randomUUID();
    Instant updatedAt = Instant.parse("2024-01-15T10:00:00Z");
    Staff leader = aStaff("Lucas", "Tessier");

    var data =
        new ActivityStaffLibraryData(
            activityId,
            "Titre",
            EActivityThematic.EXPERIENCES,
            List.of(leader),
            EActivityStatus.PUBLISHED,
            updatedAt);

    BddLogger.when("mapping to ActivityStaffLibraryDTO");
    var dto = mapper.toDTO(data);

    BddLogger.then("all fields and the leader are mapped");
    assertNotNull(dto);
    assertEquals(activityId, dto.activityId());
    assertEquals("Titre", dto.title());
    assertEquals(EActivityThematic.EXPERIENCES, dto.thematic());
    assertEquals(EActivityStatus.PUBLISHED, dto.activityStatus());
    assertEquals(updatedAt, dto.updatedAt());

    assertEquals(1, dto.leaders().size());
    assertEquals("Lucas", dto.leaders().get(0).firstName());
    assertEquals("Tessier", dto.leaders().get(0).lastName());
  }
}
