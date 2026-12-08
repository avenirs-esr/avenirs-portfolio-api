package fr.avenirsesr.portfolio.staff.activity.domain.port.output.client;

import fr.avenirsesr.portfolio.common.group.domain.data.GroupData;
import fr.avenirsesr.portfolio.common.institution.domain.data.InstitutionData;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ActivityTargetClient {
  Map<UUID, InstitutionData> getInstitutionsByIds(List<UUID> ids);

  Map<UUID, GroupData> getGroupsByIds(List<UUID> ids);
}
