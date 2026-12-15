package fr.avenirsesr.portfolio.staff.activity.domain.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TargetResolutionDataTest {

  @Test
  void shouldSplitTheResolvedTargetsFromTheUnresolvedIdsKeepingTheirOrder() {
    BddLogger.given("ids among which only some can be resolved");
    UUID first = UUID.randomUUID();
    UUID firstUnknown = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    UUID secondUnknown = UUID.randomUUID();
    Map<UUID, String> knownTargets = Map.of(first, "first", second, "second");

    BddLogger.when("resolving them");
    TargetResolutionData<String> resolution =
        TargetResolutionData.resolve(
            List.of(first, firstUnknown, second, secondUnknown),
            id -> Optional.ofNullable(knownTargets.get(id)));

    BddLogger.then("the resolved targets and the unresolved ids should keep their order");
    assertEquals(List.of("first", "second"), resolution.resolved());
    assertEquals(List.of(firstUnknown, secondUnknown), resolution.unresolved());
  }

  @Test
  void shouldCallTheResolverOncePerId() {
    BddLogger.given("several ids to resolve");
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    List<UUID> calls = new ArrayList<>();

    BddLogger.when("resolving them");
    TargetResolutionData.resolve(
        List.of(first, second),
        id -> {
          calls.add(id);
          return Optional.empty();
        });

    BddLogger.then("the resolver should be called once per id, in their order");
    assertEquals(List.of(first, second), calls);
  }

  @Test
  void shouldNotCallTheResolverWithoutAnyId() {
    BddLogger.given("no id to resolve");

    BddLogger.when("resolving them");
    TargetResolutionData<String> resolution =
        TargetResolutionData.resolve(
            List.of(),
            id -> {
              throw new AssertionError("the resolver should not be called");
            });

    BddLogger.then("the resolution should be empty");
    assertEquals(TargetResolutionData.empty(), resolution);
  }
}
