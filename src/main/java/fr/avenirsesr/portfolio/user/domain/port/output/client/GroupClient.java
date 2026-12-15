package fr.avenirsesr.portfolio.user.domain.port.output.client;

import fr.avenirsesr.portfolio.common.group.application.adapter.dto.GroupDTO;
import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import java.util.Optional;
import java.util.UUID;

public interface GroupClient {
  Optional<GroupReadModel> getById(UUID id);

  Optional<GroupDTO> getProgramOfGroup(UUID groupId);
}
