package fr.avenirsesr.portfolio.staff.activity.domain.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

public record TargetResolutionData<T>(List<T> resolved, List<UUID> unresolved) {

  public static <T> TargetResolutionData<T> empty() {
    return new TargetResolutionData<>(List.of(), List.of());
  }

  public static <T> TargetResolutionData<T> resolve(
      List<UUID> ids, Function<List<UUID>, Map<UUID, T>> resolver) {
    if (ids.isEmpty()) {
      return empty();
    }

    Map<UUID, T> found = resolver.apply(ids);
    var resolved = new ArrayList<T>();
    var unresolved = new ArrayList<UUID>();

    for (UUID id : ids) {
      T target = found.get(id);
      if (target != null) {
        resolved.add(target);
      } else {
        unresolved.add(id);
      }
    }

    return new TargetResolutionData<>(List.copyOf(resolved), List.copyOf(unresolved));
  }
}
