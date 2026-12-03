package fr.avenirsesr.portfolio.shared.infrastructure.configuration;

import fr.avenirsesr.portfolio.common.statistic.domain.port.output.StatisticEventPublisher;
import fr.avenirsesr.portfolio.shared.domain.port.input.StatisticEventEmitter;
import fr.avenirsesr.portfolio.shared.domain.service.StatisticEventEmitterImpl;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.UserPrincipalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class StatisticEventEmitterConfig {
  private final StatisticEventPublisher statisticEventPublisher;
  private final UserPrincipalRepository userPrincipalRepository;

  @Bean
  public StatisticEventEmitter statisticEventEmitter() {
    return new StatisticEventEmitterImpl(statisticEventPublisher, userPrincipalRepository);
  }
}
