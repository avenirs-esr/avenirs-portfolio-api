package fr.avenirsesr.portfolio.user.infrastructure.adapter.client;

import fr.avenirsesr.portfolio.common.institution.application.adapter.dto.InstitutionDTO;
import fr.avenirsesr.portfolio.common.institution.application.adapter.mapper.InstitutionDTOMapper;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import fr.avenirsesr.portfolio.user.domain.port.output.client.InstitutionClient;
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
public class InstitutionClientStub implements InstitutionClient {

  private final Map<UUID, InstitutionDTO> institutionsById = new ConcurrentHashMap<>();

  public void register(InstitutionDTO institution) {
    institutionsById.put(institution.id(), institution);
  }

  @Override
  public Optional<InstitutionReadModel> getById(UUID id) {
    return id == null
        ? Optional.empty()
        : Optional.ofNullable(institutionsById.get(id)).map(InstitutionDTOMapper::toReadModel);
  }
}
