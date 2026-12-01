package fr.avenirsesr.portfolio.student.activity.domain.service;

import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.shared.domain.port.input.LoggedInUserService;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityAssociationData;
import fr.avenirsesr.portfolio.student.activity.domain.data.SubDeclaredActivityAssociationData;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityAlreadyFinishedException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityNotFoundException;
import fr.avenirsesr.portfolio.student.activity.domain.exception.DeclaredActivityUnsubscribedException;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.DeclaredActivityService;
import fr.avenirsesr.portfolio.student.association.domain.data.AssociatedElementsData;
import fr.avenirsesr.portfolio.student.association.domain.data.AssociationSearchResultData;
import fr.avenirsesr.portfolio.student.association.domain.filter.AssociationSearchFilter;
import fr.avenirsesr.portfolio.student.association.domain.model.Association;
import fr.avenirsesr.portfolio.student.association.domain.model.EAssociationContextType;
import fr.avenirsesr.portfolio.student.association.domain.model.EAssociationType;
import fr.avenirsesr.portfolio.student.association.domain.port.output.strategy.AssociationStrategy;
import fr.avenirsesr.portfolio.student.association.domain.utils.AssociationUtils;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeclaredActivityAssociationStrategy implements AssociationStrategy {
  private static final int TRACE_UNLIMITED_ITERATIONS = -1;

  private final DeclaredActivityService declaredActivityService;
  private final LoggedInUserService loggedInUserService;

  @Override
  public EAssociationContextType getContextType() {
    return EAssociationContextType.DECLARED_ACTIVITY;
  }

  @Override
  public void checkLoggedInStudentOwns(List<UUID> elementIds) {
    fetchAndCheckOwnership(elementIds);
  }

  @Override
  public void checkLoggedInStudentCanAssociate(
      UUID elementId, EAssociationType associationType, int associationsToAdd) {
    if (mainDeclaredActivitiesOf(fetchAndCheckOwnership(List.of(elementId))).stream()
        .anyMatch(DeclaredActivity::isUnsubscribed)) {
      throw new DeclaredActivityUnsubscribedException();
    }
  }

  @Override
  public void checkLoggedInStudentCanUnassociate(List<UUID> elementIds) {
    if (mainDeclaredActivitiesOf(fetchAndCheckOwnership(elementIds)).stream()
        .anyMatch(declaredActivity -> declaredActivity.getFinishedAt().isPresent())) {
      throw new DeclaredActivityAlreadyFinishedException();
    }
  }

  @Override
  public Map<UUID, Integer> getAssociationLimits(
      List<UUID> elementIds, EAssociationType associationType) {
    if (associationType != EAssociationType.DECLARED_ACTIVITY_TRACE) {
      return Map.of();
    }

    return declaredActivityService.findAllDeclaredActivitiesByIds(elementIds).stream()
        .filter(declaredActivity -> traceLimitOf(declaredActivity) != TRACE_UNLIMITED_ITERATIONS)
        .collect(Collectors.toMap(DeclaredActivity::getId, this::traceLimitOf));
  }

  @Override
  public PagedResult<AssociationSearchResultData> search(
      String keyword, AssociationSearchFilter filter, PageCriteria pageCriteria) {
    var declaredActivities = declaredActivityService.searchDeclaredActivity(keyword, pageCriteria);
    var subDeclaredActivitiesById =
        declaredActivityService.getSubDeclaredActivitiesOf(declaredActivities.content());

    return new PagedResult<>(
        declaredActivities.content().stream()
            .map(
                declaredActivity ->
                    toSearchResult(
                        declaredActivity, subDeclaredActivitiesById.get(declaredActivity.getId())))
            .toList(),
        declaredActivities.pageInfo());
  }

  private static AssociationSearchResultData toSearchResult(
      DeclaredActivity declaredActivity, List<DeclaredActivity> subDeclaredActivities) {
    var activity = declaredActivity.getActivity();
    var finished = declaredActivity.getFinishedAt().isPresent();

    return new AssociationSearchResultData(
        declaredActivity.getId(),
        activity.getTitle(),
        activity.getThematic().name(),
        finished,
        false,
        null,
        subDeclaredActivities.stream()
            .map(
                subDeclaredActivity ->
                    new AssociationSearchResultData(
                        subDeclaredActivity.getId(),
                        subDeclaredActivity.getActivity().getTitle(),
                        null,
                        finished))
            .toList());
  }

  @Override
  public AssociatedElementsData toAssociatedElements(
      List<Association> associations, Class<?> subjectClass, boolean isEditable) {
    var declaredActivities =
        declaredActivityService.findAllDeclaredActivitiesByIds(
            associations.stream()
                .map(association -> association.associatedIdOf(subjectClass))
                .toList());
    var mainDeclaredActivityById =
        declaredActivityService.getMainDeclaredActivitiesOf(declaredActivities);
    var statuses =
        declaredActivityService.getDeclaredActivityStatus(
            declaredActivities.stream()
                .map(declaredActivity -> mainOf(declaredActivity, mainDeclaredActivityById))
                .distinct()
                .toList());

    return AssociatedElementsData.ofDeclaredActivities(
        associations.stream()
            .map(
                association -> {
                  var declaredActivity =
                      AssociationUtils.elementOf(
                          declaredActivities,
                          association.associatedIdOf(subjectClass),
                          DeclaredActivityNotFoundException::new);
                  return new AssociatedDeclaredActivity(
                      association.getId(),
                      declaredActivity,
                      mainOf(declaredActivity, mainDeclaredActivityById));
                })
            .filter(
                associated ->
                    !isEditable || statuses.get(associated.mainDeclaredActivity()).isOngoing())
            .collect(
                Collectors.groupingBy(
                    associated -> associated.mainDeclaredActivity().getId(),
                    LinkedHashMap::new,
                    Collectors.toList()))
            .values()
            .stream()
            .map(group -> toAssociationData(group, statuses))
            .toList());
  }

  private DeclaredActivityAssociationData toAssociationData(
      List<AssociatedDeclaredActivity> group,
      Map<DeclaredActivity, EDeclaredActivityStatus> statuses) {
    var mainDeclaredActivity = group.getFirst().mainDeclaredActivity();

    return new DeclaredActivityAssociationData(
        group.stream()
            .filter(associated -> !associated.declaredActivity().isSubDeclaredActivity())
            .map(AssociatedDeclaredActivity::associationId)
            .findFirst()
            .orElse(null),
        mainDeclaredActivity,
        statuses.get(mainDeclaredActivity),
        group.stream()
            .filter(associated -> associated.declaredActivity().isSubDeclaredActivity())
            .map(
                associated ->
                    new SubDeclaredActivityAssociationData(
                        associated.associationId(), associated.declaredActivity()))
            .toList());
  }

  private List<DeclaredActivity> fetchAndCheckOwnership(List<UUID> elementIds) {
    var declaredActivities = declaredActivityService.findAllDeclaredActivitiesByIds(elementIds);

    AssociationUtils.checkOwnership(
        elementIds,
        declaredActivities,
        DeclaredActivity::getStudent,
        loggedInUserService.getLoggedInStudent(),
        DeclaredActivityNotFoundException::new);

    return declaredActivities;
  }

  private List<DeclaredActivity> mainDeclaredActivitiesOf(
      List<DeclaredActivity> declaredActivities) {
    var mainDeclaredActivityById =
        declaredActivityService.getMainDeclaredActivitiesOf(declaredActivities);

    return declaredActivities.stream()
        .map(declaredActivity -> mainOf(declaredActivity, mainDeclaredActivityById))
        .toList();
  }

  private static DeclaredActivity mainOf(
      DeclaredActivity declaredActivity, Map<UUID, DeclaredActivity> mainDeclaredActivityById) {
    return mainDeclaredActivityById.getOrDefault(declaredActivity.getId(), declaredActivity);
  }

  private int traceLimitOf(DeclaredActivity declaredActivity) {
    return declaredActivity.getActivity().getTraceAllowedAssociations();
  }

  private record AssociatedDeclaredActivity(
      UUID associationId,
      DeclaredActivity declaredActivity,
      DeclaredActivity mainDeclaredActivity) {}
}
