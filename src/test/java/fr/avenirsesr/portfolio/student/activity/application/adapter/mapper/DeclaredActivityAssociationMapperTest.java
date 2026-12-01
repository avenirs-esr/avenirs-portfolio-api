package fr.avenirsesr.portfolio.student.activity.application.adapter.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityAssociationDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.SubDeclaredActivityAssociationDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.SubDeclaredActivityViewDTO;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssociationData;
import fr.avenirsesr.portfolio.student.activity.domain.data.SubDeclaredActivityAssociationData;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StudentFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class DeclaredActivityAssociationMapperTest {

  private final DeclaredActivityAssociationMapper mapper =
      Mappers.getMapper(DeclaredActivityAssociationMapper.class);

  private final Student student = StudentFixture.create().toModel();

  @Test
  void shouldMapTheAssociationOfADeclaredActivityWithoutSubActivity() {
    BddLogger.given("a declared activity associated directly");
    Activity activity = ActivityFixture.create().toModel();
    DeclaredActivity declaredActivity = declaredActivityOf(activity);
    UUID associationId = UUID.randomUUID();
    var data =
        new DeclaredActivityAssociationData(
            associationId, declaredActivity, EDeclaredActivityStatus.IN_PROGRESS, List.of());

    BddLogger.when("mapping to DeclaredActivityAssociationDTO");
    DeclaredActivityAssociationDTO dto = mapper.toDTO(data);

    BddLogger.then("it should carry the association and the view of the declared activity");
    assertEquals(associationId, dto.associationId());
    assertEquals(declaredActivity.getId(), dto.declaredActivity().id());
    assertEquals(activity.getTitle(), dto.declaredActivity().title());
    assertEquals(EDeclaredActivityStatus.IN_PROGRESS, dto.declaredActivity().status());
    assertTrue(dto.subAssociations().isEmpty());
  }

  @Test
  void shouldNestTheSubActivitiesWithTheStatusOfTheirMainDeclaredActivity() {
    BddLogger.given("a declared activity known only through one of its sub-activities");
    Activity activity = ActivityFixture.create().toModel();
    Activity subActivity = ActivityFixture.create().toModel();
    subActivity.attachAsSubActivity(activity.getId(), activity.getId());
    DeclaredActivity subDeclaredActivity =
        DeclaredActivity.createSubDeclaredActivity(student, subActivity);
    UUID subAssociationId = UUID.randomUUID();
    var subAssociationData =
        new SubDeclaredActivityAssociationData(subAssociationId, subDeclaredActivity);
    var data =
        new DeclaredActivityAssociationData(
            null,
            declaredActivityOf(activity),
            EDeclaredActivityStatus.COMPLETED,
            List.of(subAssociationData));

    BddLogger.when("mapping to DeclaredActivityAssociationDTO");
    DeclaredActivityAssociationDTO dto = mapper.toDTO(data);

    BddLogger.then("the sub-activity should be nested with the status of its main one");
    assertNull(dto.associationId());
    assertEquals(1, dto.subAssociations().size());
    SubDeclaredActivityAssociationDTO subAssociation = dto.subAssociations().getFirst();
    assertEquals(subAssociationId, subAssociation.associationId());
    SubDeclaredActivityViewDTO view = subAssociation.subDeclaredActivity();
    assertEquals(subDeclaredActivity.getId(), view.id());
    assertEquals(subActivity.getId(), view.activityId());
    assertEquals(subActivity.getTitle(), view.title());
    assertEquals(subActivity.getDescription(), view.description());
    assertEquals(subActivity.getStartDate().orElse(null), view.optionalStartDate());
    assertEquals(subActivity.getEndDate().orElse(null), view.optionalEndDate());
    assertEquals(EDeclaredActivityStatus.COMPLETED, view.status());
  }

  private DeclaredActivity declaredActivityOf(Activity activity) {
    return DeclaredActivity.create(
        UUID.randomUUID(), student, activity, null, null, null, null, null);
  }
}
