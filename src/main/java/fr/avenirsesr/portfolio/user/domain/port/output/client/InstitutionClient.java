package fr.avenirsesr.portfolio.user.domain.port.output.client;

import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import java.util.Optional;
import java.util.UUID;

public interface InstitutionClient {
  Optional<InstitutionReadModel> getById(UUID id);
}
