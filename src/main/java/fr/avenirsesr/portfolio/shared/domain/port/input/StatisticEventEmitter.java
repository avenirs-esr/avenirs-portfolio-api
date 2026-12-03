package fr.avenirsesr.portfolio.shared.domain.port.input;

import fr.avenirsesr.portfolio.common.data.domain.model.User;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.EUserCategory;
import fr.avenirsesr.portfolio.common.statistic.domain.model.enums.EStatisticEventType;
import java.util.UUID;

public interface StatisticEventEmitter {
  void emit(
      EStatisticEventType eventType,
      User actor,
      EUserCategory actorCategory,
      String objectType,
      UUID objectId);
}
