package fr.avenirsesr.portfolio.skill.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import fr.avenirsesr.portfolio.common.skill.application.adapter.dto.SkillCatalogDTO;
import fr.avenirsesr.portfolio.common.skill.application.adapter.dto.SkillNodeDTO;
import fr.avenirsesr.portfolio.common.skill.domain.model.enums.ESkillKind;
import fr.avenirsesr.portfolio.common.skill.domain.model.enums.ESkillReferentialType;
import fr.avenirsesr.portfolio.common.testutils.BddLogger;
import fr.avenirsesr.portfolio.shared.infrastructure.ContainerConfigurationTest;
import fr.avenirsesr.portfolio.skill.domain.model.Skill;
import fr.avenirsesr.portfolio.skill.domain.port.input.SkillSyncService;
import fr.avenirsesr.portfolio.skill.domain.port.output.repository.SkillReferentialRepository;
import fr.avenirsesr.portfolio.skill.domain.port.output.repository.SkillRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

class SkillSyncServiceIT extends ContainerConfigurationTest {

  @Autowired private SkillSyncService skillSyncService;
  @Autowired private SkillRepository skillRepository;
  @Autowired private SkillReferentialRepository skillReferentialRepository;
  @Autowired private EntityManager entityManager;

  @Test
  @Transactional
  void shouldKeepTheSkillsOfTheDatasetWhenInteroperabilityHasOtherIdentifiers() {
    BddLogger.given("the XXI catalog of the dataset, known to interoperability by other ids");
    List<Skill> stored = findXXI();
    Map<UUID, UUID> newIds =
        stored.stream().collect(Collectors.toMap(Skill::getId, skill -> UUID.randomUUID()));
    List<SkillNodeDTO> nodes =
        stored.stream()
            .map(
                skill ->
                    new SkillNodeDTO(
                        newIds.get(skill.getId()),
                        skill.getExternalCode(),
                        skill.getTitle(),
                        null,
                        skill.getParent().map(parent -> newIds.get(parent.getId())).orElse(null),
                        skill.isAssessable() ? null : ESkillKind.ISSUE,
                        skill.isAssessable()))
            .toList();

    BddLogger.when("synchronizing it");
    skillSyncService.applyCatalog(
        new SkillCatalogDTO(ESkillReferentialType.XXI, "XXI", "XXI", nodes));
    entityManager.flush();
    entityManager.clear();

    BddLogger.then("nothing is created nor archived, and the hierarchy is kept");
    Map<UUID, Skill> synced =
        findXXI().stream().collect(Collectors.toMap(Skill::getId, Function.identity()));
    assertThat(stored).isNotEmpty();
    assertThat(synced.keySet()).isEqualTo(newIds.keySet());
    assertThat(synced.values()).noneMatch(Skill::isArchived);
    assertThat(stored)
        .allSatisfy(
            skill ->
                assertThat(synced.get(skill.getId()).getPathSegments())
                    .isEqualTo(skill.getPathSegments()));
  }

  private List<Skill> findXXI() {
    return skillRepository.findAllByReferential(
        skillReferentialRepository.findNationalByType(ESkillReferentialType.XXI).orElseThrow());
  }
}
