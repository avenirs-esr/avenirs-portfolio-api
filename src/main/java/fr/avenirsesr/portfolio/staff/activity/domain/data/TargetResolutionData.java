package fr.avenirsesr.portfolio.staff.activity.domain.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public record TargetResolutionData<T>(List<T> resolved, List<UUID> unresolved) {

  public static <T> TargetResolutionData<T> empty() {
    return new TargetResolutionData<>(List.of(), List.of());
  }

  public static <T> TargetResolutionData<T> resolve(
      List<UUID> ids, Function<UUID, Optional<T>> resolver) {
    var resolved = new ArrayList<T>();
    var unresolved = new ArrayList<UUID>();

    for (UUID id : ids) {
      resolver.apply(id).ifPresentOrElse(resolved::add, () -> unresolved.add(id));
    }

    return new TargetResolutionData<>(List.copyOf(resolved), List.copyOf(unresolved));
  }
}
