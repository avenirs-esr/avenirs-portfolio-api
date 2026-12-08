package fr.avenirsesr.portfolio.staff.activity.domain.port.output.client;

import fr.avenirsesr.portfolio.common.group.domain.data.GroupReadModel;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionReadModel;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ActivityTargetClient {
  Map<UUID, InstitutionReadModel> getInstitutionsByIds(List<UUID> ids);

  Map<UUID, GroupReadModel> getGroupsByIds(List<UUID> ids);
}
