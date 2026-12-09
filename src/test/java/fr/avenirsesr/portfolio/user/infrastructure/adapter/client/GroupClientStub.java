package fr.avenirsesr.portfolio.user.infrastructure.adapter.client;

import fr.avenirsesr.portfolio.common.group.application.adapter.dto.GroupDTO;
import fr.avenirsesr.portfolio.user.domain.port.output.client.GroupClient;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
@Primary
public class GroupClientStub implements GroupClient {

  private final Map<UUID, GroupDTO> groupsById = new ConcurrentHashMap<>();

  public void register(GroupDTO group) {
    groupsById.put(group.id(), group);
  }

  @Override
  public Optional<GroupDTO> getById(UUID id) {
    return id == null ? Optional.empty() : Optional.ofNullable(groupsById.get(id));
  }

  @Override
  public Optional<GroupDTO> getProgramOfGroup(UUID groupId) {
    return Optional.empty();
  }
}
