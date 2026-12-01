package fr.avenirsesr.portfolio.student.association.application.adapter.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.association.application.adapter.dto.AssociationSearchResultDTO;
import fr.avenirsesr.portfolio.student.association.domain.data.AssociationSearchResultData;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class AssociationSearchResultDTOMapperTest {

  private final AssociationSearchResultDTOMapper mapper =
      Mappers.getMapper(AssociationSearchResultDTOMapper.class);

  @Test
  void shouldMapToDTO() {
    BddLogger.given("an association search result");
    UUID id = UUID.randomUUID();
    AssociationSearchResultData data =
        new AssociationSearchResultData(
            id, "Java Workshop", EActivityThematic.EXPERIENCES.name(), true, "report.pdf");

    BddLogger.when("mapping to DTO");
    AssociationSearchResultDTO dto = mapper.toDTO(data);

    BddLogger.then("it should return the same fields");
    assertNotNull(dto);
    assertEquals(id, dto.id());
    assertEquals("Java Workshop", dto.title());
    assertEquals(EActivityThematic.EXPERIENCES.name(), dto.category());
    assertTrue(dto.disabled());
    assertFalse(dto.limitReached());
    assertEquals("report.pdf", dto.description());
    assertTrue(dto.children().isEmpty());
  }

  @Test
  void shouldHandleNullCategory() {
    BddLogger.given("an association search result without category");
    AssociationSearchResultData data =
        new AssociationSearchResultData(UUID.randomUUID(), "My Trace", null, false);

    BddLogger.when("mapping to DTO");
    AssociationSearchResultDTO dto = mapper.toDTO(data);

    BddLogger.then("it should return null for category");
    assertNull(dto.category());
    assertFalse(dto.disabled());
  }

  @Test
  void shouldMapTheChildren() {
    BddLogger.given("an association search result with a child");
    UUID childId = UUID.randomUUID();
    AssociationSearchResultData data =
        new AssociationSearchResultData(
            UUID.randomUUID(),
            "Activity",
            EActivityThematic.EXPERIENCES.name(),
            false,
            false,
            "<p>Activity</p>",
            List.of(
                new AssociationSearchResultData(
                    childId, "Sub-activity", null, true, true, "<p>Sub-activity</p>")));

    BddLogger.when("mapping to DTO");
    AssociationSearchResultDTO dto = mapper.toDTO(data);

    BddLogger.then("the child should be mapped with all its fields and no children");
    assertEquals(1, dto.children().size());
    AssociationSearchResultDTO child = dto.children().getFirst();
    assertEquals(childId, child.id());
    assertEquals("Sub-activity", child.title());
    assertNull(child.category());
    assertTrue(child.disabled());
    assertTrue(child.limitReached());
    assertEquals("<p>Sub-activity</p>", child.description());
    assertTrue(child.children().isEmpty());
  }
}
