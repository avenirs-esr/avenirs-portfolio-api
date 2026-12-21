package fr.avenirsesr.portfolio.activity.infrastructure.adapter.referencedata;

import static org.junit.jupiter.api.Assertions.*;

import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.shared.infrastructure.ContainerConfigurationTest;
import fr.avenirsesr.portfolio.staff.activity.domain.model.SystemActivities;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.port.output.repository.ActivityRepository;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.referencedata.DiscoveryActivity;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.repository.ActivityJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class DiscoveryActivityIT extends ContainerConfigurationTest {

  @Autowired private DiscoveryActivity discoveryActivity;
  @Autowired private ActivityRepository activityRepository;
  @Autowired private ActivityJpaRepository activityJpaRepository;

  @BeforeEach
  void removeSystemActivity() {
    activityJpaRepository.deleteById(SystemActivities.DISCOVERY_COFOLIO_ID);
  }

  @Test
  void initialize_shouldCreatePublishedActivityWithAuthorBannerAndAttachment() {
    BddLogger.given("no discovery activity and the reference data");
    BddLogger.when("initializing it");
    discoveryActivity.initialize();

    BddLogger.then(
        "the activity exists with its stable id, cofadmin as author, banner, attachment and"
            + " status");
    var activity = activityRepository.findById(SystemActivities.DISCOVERY_COFOLIO_ID).orElseThrow();
    assertEquals(
        "Découvrir mon CoFolio, ajouter et associer mes premiers éléments", activity.getTitle());
    assertEquals("ADMIN", activity.getAuthor().getUser().getLastName());
    assertEquals(-1, activity.getTraceAllowedAssociations());
    assertEquals(0, activity.getFeedbackAllowedIterations());
    assertTrue(activity.isEnableReflection());
    assertEquals(1, activity.getFiles().size());
    assertEquals(EActivityStatus.PUBLISHED, activity.getStatus());
    assertTrue(activity.getBanner().isPresent());
  }

  @Test
  void initialize_shouldNotDuplicateNorReplaceBannerWhenAlreadyPresent() {
    BddLogger.given("an existing discovery activity");
    discoveryActivity.initialize();
    var bannerId =
        activityRepository
            .findById(SystemActivities.DISCOVERY_COFOLIO_ID)
            .orElseThrow()
            .getBanner()
            .orElseThrow()
            .getId();

    BddLogger.when("initializing it again");
    discoveryActivity.initialize();

    BddLogger.then("nothing is created and the banner is unchanged");
    var banner =
        activityRepository
            .findById(SystemActivities.DISCOVERY_COFOLIO_ID)
            .orElseThrow()
            .getBanner()
            .orElseThrow();
    assertEquals(bannerId, banner.getId());
  }
}
