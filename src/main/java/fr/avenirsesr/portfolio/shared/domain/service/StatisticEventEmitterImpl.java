package fr.avenirsesr.portfolio.shared.domain.service;

import fr.avenirsesr.portfolio.common.data.domain.model.User;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.EUserCategory;
import fr.avenirsesr.portfolio.common.statistic.domain.model.StatisticEventPayload;
import fr.avenirsesr.portfolio.common.statistic.domain.model.enums.EStatisticEventType;
import fr.avenirsesr.portfolio.common.statistic.domain.port.output.StatisticEventPublisher;
import fr.avenirsesr.portfolio.shared.domain.port.input.StatisticEventEmitter;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.UserPrincipalRepository;
import java.util.UUID;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class StatisticEventEmitterImpl implements StatisticEventEmitter {
  private final StatisticEventPublisher statisticEventPublisher;
  private final UserPrincipalRepository userPrincipalRepository;

  @Override
  public void emit(
      EStatisticEventType eventType,
      User actor,
      EUserCategory actorCategory,
      String objectType,
      UUID objectId) {
    userPrincipalRepository
        .findEppnByUserId(actor.getId())
        .ifPresent(
            eppn ->
                statisticEventPublisher.publish(
                    eppn,
                    StatisticEventPayload.of(
                        eventType, actorCategory, objectType, objectId, null)));
  }
}
