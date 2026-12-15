package fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.service;

import fr.avenirsesr.portfolio.common.file.domain.port.input.FileResourceService;
import fr.avenirsesr.portfolio.notification.domain.port.input.NotificationService;
import fr.avenirsesr.portfolio.shared.domain.port.input.LoggedInUserService;
import fr.avenirsesr.portfolio.shared.domain.port.input.StatisticEventEmitter;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityAuthorizationService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityDraftRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityViewRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.StaffActivityOverviewRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.service.ActivityServiceImpl;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.DeclaredActivityService;
import fr.avenirsesr.portfolio.user.domain.port.output.client.AccessClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.GroupClient;
import fr.avenirsesr.portfolio.user.domain.port.output.client.InstitutionClient;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.StudentRepository;
import fr.avenirsesr.portfolio.user.domain.port.output.repository.UserPrincipalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class ActivityServiceConfig {
  private final ActivityRepository activityRepository;
  private final ActivityDraftRepository activityDraftRepository;
  private final DeclaredActivityService declaredActivityService;
  private final LoggedInUserService loggedInUserService;
  private final StaffActivityOverviewRepository staffActivityOverviewRepository;
  private final NotificationService notificationService;
  private final FileResourceService fileResourceService;
  private final StudentRepository studentRepository;
  private final ActivityViewRepository activityViewRepository;
  private final AccessClient accessClient;
  private final UserPrincipalRepository userPrincipalRepository;
  private final ActivityAuthorizationService activityAuthorizationService;
  private final StatisticEventEmitter statisticEventEmitter;
  private final InstitutionClient institutionClient;
  private final GroupClient groupClient;

  @Bean
  public ActivityService activityService() {
    return new TransactionalActivityService(
        new ActivityServiceImpl(
            activityRepository,
            activityDraftRepository,
            declaredActivityService,
            loggedInUserService,
            staffActivityOverviewRepository,
            notificationService,
            fileResourceService,
            studentRepository,
            activityViewRepository,
            accessClient,
            userPrincipalRepository,
            activityAuthorizationService,
            statisticEventEmitter,
            institutionClient,
            groupClient));
  }
}
