package fr.avenirsesr.portfolio.shared.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.avenirsesr.portfolio.common.data.domain.model.User;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.EUserCategory;
import fr.avenirsesr.portfolio.common.statistic.domain.model.StatisticEventPayload;
import fr.avenirsesr.portfolio.common.statistic.domain.model.enums.EStatisticEventType;
import fr.avenirsesr.portfolio.common.statistic.domain.port.output.StatisticEventPublisher;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.UserPrincipalRepository;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.UserFixture;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatisticEventEmitterImplTest {
  private static final String EPPN = "jane.doe@univ.fr";
  private static final String OBJECT_TYPE = "OBJECT";
  private static final UUID OBJECT_ID = UUID.randomUUID();

  @Mock private StatisticEventPublisher statisticEventPublisher;
  @Mock private UserPrincipalRepository userPrincipalRepository;
  @InjectMocks private StatisticEventEmitterImpl emitter;

  private final User actor = UserFixture.create().toModel();

  @Nested
  class GivenAnActorWithAnEppn {

    @BeforeEach
    void setupGiven() {
      BddLogger.given("an actor with an eppn");
      when(userPrincipalRepository.findEppnByUserId(actor.getId())).thenReturn(Optional.of(EPPN));
    }

    @ParameterizedTest
    @EnumSource(EStatisticEventType.class)
    void thenEveryEventShouldBePublishedWithTheEppnOfTheActor(EStatisticEventType eventType) {
      BddLogger.when("emitting a " + eventType + " event");
      emitter.emit(eventType, actor, EUserCategory.STUDENT, OBJECT_TYPE, OBJECT_ID);

      BddLogger.then("the event is published as is, with the eppn of the actor");
      ArgumentCaptor<StatisticEventPayload> captor =
          ArgumentCaptor.forClass(StatisticEventPayload.class);
      verify(statisticEventPublisher).publish(eq(EPPN), captor.capture());
      StatisticEventPayload payload = captor.getValue();
      assertThat(payload.eventType()).isEqualTo(eventType);
      assertThat(payload.actorCategory()).isEqualTo(EUserCategory.STUDENT);
      assertThat(payload.objectType()).isEqualTo(OBJECT_TYPE);
      assertThat(payload.objectId()).isEqualTo(OBJECT_ID);
    }
  }

  @Nested
  class GivenAnActorWithoutEppn {

    @BeforeEach
    void setupGiven() {
      BddLogger.given("an actor without eppn");
      when(userPrincipalRepository.findEppnByUserId(actor.getId())).thenReturn(Optional.empty());
    }

    @Nested
    class WhenEmittingAnEvent {

      @BeforeEach
      void setupWhen() {
        BddLogger.when("emitting a trace creation");
        emitter.emit(
            EStatisticEventType.TRACE_CREATED,
            actor,
            EUserCategory.STUDENT,
            OBJECT_TYPE,
            OBJECT_ID);
      }

      @Test
      void thenNothingShouldBePublished() {
        BddLogger.then("nothing is published");
        verify(statisticEventPublisher, never()).publish(anyString(), any());
      }
    }
  }
}
