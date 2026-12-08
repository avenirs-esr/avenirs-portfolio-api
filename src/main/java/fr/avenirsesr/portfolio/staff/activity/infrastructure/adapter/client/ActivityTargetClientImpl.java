package fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.client;

import fr.avenirsesr.portfolio.common.group.application.adapter.mapper.GroupDTOMapper;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import fr.avenirsesr.portfolio.common.institution.application.adapter.mapper.InstitutionDTOMapper;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.client.ActivityTargetClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.GroupClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.InstitutionClient;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ActivityTargetClientImpl implements ActivityTargetClient {

  private final InstitutionClient institutionClient;
  private final GroupClient groupClient;

  @Override
  public Map<UUID, InstitutionReadModel> getInstitutionsByIds(List<UUID> ids) {
    return fetchEachOnce(ids, institutionClient::getById, InstitutionDTOMapper::toReadModel);
  }

  @Override
  public Map<UUID, GroupReadModel> getGroupsByIds(List<UUID> ids) {
    return fetchEachOnce(ids, groupClient::getById, GroupDTOMapper::toReadModel);
  }

  private static <D, T> Map<UUID, T> fetchEachOnce(
      List<UUID> ids, Function<UUID, Optional<D>> fetcher, Function<D, T> mapper) {
    var found = new HashMap<UUID, T>();
    for (UUID id : new HashSet<>(ids)) {
      fetcher.apply(id).map(mapper).ifPresent(target -> found.put(id, target));
    }
    return found;
  }
}
