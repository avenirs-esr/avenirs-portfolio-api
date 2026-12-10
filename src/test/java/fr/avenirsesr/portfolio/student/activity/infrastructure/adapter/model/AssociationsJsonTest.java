package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import org.junit.jupiter.api.Test;

class AssociationsJsonTest {

  @Test
  void should_read_a_snapshot_kept_before_the_sub_activities_without_any_sub_activity_group()
      throws Exception {
    BddLogger.given("a snapshot kept before the sub-activities had their own group");
    var json =
        """
        {"traces": [], "skillProgresses": [], "declaredExperiences": [], "declaredPrograms": []}
        """;

    BddLogger.when("reading it");
    var associations = new ObjectMapper().readValue(json, AssociationsJson.class);

    BddLogger.then("it should hold no group of sub-activity");
    assertThat(associations.subAssociations()).isEmpty();
  }
}
