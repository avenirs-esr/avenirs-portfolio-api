package fr.avenirsesr.portfolio.student.activity.application.adapter.controller;

import static fr.avenirsesr.portfolio.shared.application.adapter.Utils.extractOrigin;

import fr.avenirsesr.portfolio.common.data.application.adapter.dto.PageInfoDTO;
import fr.avenirsesr.portfolio.common.data.application.adapter.response.PagedResponse;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.common.data.domain.model.SortCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.ESortField;
import fr.avenirsesr.portfolio.common.data.domain.model.enums.ESortOrder;
import fr.avenirsesr.portfolio.shared.application.adapter.dto.CreationResponse;
import fr.avenirsesr.portfolio.shared.application.adapter.mapper.FileDTOMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityContentDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityAssessmentDetailsDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityAssessmentRequest;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityDetailsDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityPeriodDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityUpdateRequest;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityViewDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.SubDeclaredActivityDetailsDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.SubscribeDeclaredActivityRequest;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.UpdateReflectionRequest;
import fr.avenirsesr.portfolio.student.activity.application.adapter.mapper.DeclaredActivityAssessmentDetailsDTOMapper;
import fr.avenirsesr.portfolio.student.activity.application.adapter.mapper.DeclaredActivityDetailsDTOMapper;
import fr.avenirsesr.portfolio.student.activity.application.adapter.mapper.DeclaredActivityViewDTOMapper;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EDeclaredActivityStatus;
import fr.avenirsesr.portfolio.student.activity.domain.port.input.DeclaredActivityService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Slf4j
@AllArgsConstructor
@RequestMapping("/me/activity-progress")
public class DeclaredActivityController {
  private final DeclaredActivityService declaredActivityService;
  private final DeclaredActivityViewDTOMapper declaredActivityViewDTOMapper;
  private final DeclaredActivityDetailsDTOMapper declaredActivityDetailsDTOMapper;
  private final DeclaredActivityAssessmentDetailsDTOMapper
      declaredActivityAssessmentDetailsDTOMapper;
  private final ActivityContentDtoMapper activityContentDtoMapper;
  private final FileDTOMapper fileDTOMapper;

  @PreAuthorize("hasAuthority('declared-activity:list:own')")
  @GetMapping
  public ResponseEntity<PagedResponse<DeclaredActivityViewDTO>> getDeclaredActivitiesView(
      Principal principal,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize,
      @RequestParam(required = false) Boolean isValorized,
      @RequestParam(required = false) String keyword,
      @Parameter(
              array =
                  @ArraySchema(schema = @Schema(ref = "#/components/schemas/EActivityThematic")))
          @RequestParam(required = false)
          List<EActivityThematic> thematics,
      @Parameter(
              array =
                  @ArraySchema(
                      schema = @Schema(ref = "#/components/schemas/EDeclaredActivityStatus")))
          @RequestParam(required = false)
          List<EDeclaredActivityStatus> statuses,
      @Parameter(schema = @Schema(ref = "#/components/schemas/ESortField"))
          @RequestParam(required = false)
          ESortField sortField,
      @Parameter(schema = @Schema(ref = "#/components/schemas/ESortOrder"))
          @RequestParam(required = false)
          ESortOrder sortOrder) {
    var pageCriteria = new PageCriteria(page, pageSize);

    SortCriteria sortCriteria =
        (sortField != null && sortOrder != null)
            ? new SortCriteria(sortField, sortOrder)
            : new SortCriteria(ESortField.DATE, ESortOrder.DESC);

    log.debug(
        "Received request to get declared activities view of user [{}] (page= {}, fileSize= {},"
            + " isValorized= {})",
        principal.getName(),
        pageCriteria.page(),
        pageCriteria.pageSize(),
        isValorized);

    PagedResult<DeclaredActivity> pagedResult =
        declaredActivityService.getDeclaredActivities(
            pageCriteria, keyword, thematics, statuses, sortCriteria, isValorized);

    var statusByDeclaredActivity =
        declaredActivityService.getDeclaredActivityStatus(pagedResult.content());

    var viewResponse =
        new PagedResponse<>(
            pagedResult.content().stream()
                .map(
                    declaredActivity ->
                        declaredActivityViewDTOMapper.toDTO(
                            declaredActivity, statusByDeclaredActivity.get(declaredActivity)))
                .toList(),
            PageInfoDTO.fromDomain(pagedResult.pageInfo()));

    return ResponseEntity.ok(viewResponse);
  }

  @PreAuthorize("hasAuthority('activity:register:own')")
  @PostMapping("/subscribe/{activityId}")
  public ResponseEntity<CreationResponse> subscribeActivity(
      @Valid @PathVariable UUID activityId,
      @Valid @RequestBody SubscribeDeclaredActivityRequest subscribeDeclaredActivityRequest) {
    LocalDate startDate =
        subscribeDeclaredActivityRequest.period() != null
            ? subscribeDeclaredActivityRequest.period().startDate()
            : null;
    LocalDate endDate =
        subscribeDeclaredActivityRequest.period() != null
            ? subscribeDeclaredActivityRequest.period().endDate()
            : null;
    DeclaredActivity declaredActivity =
        declaredActivityService.subscribe(activityId, startDate, endDate);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new CreationResponse(declaredActivity.getId()));
  }

  @PreAuthorize("hasAuthority('activity:register:own')")
  @DeleteMapping("/unsubscribe")
  public ResponseEntity<String> unsubscribeActivitiesProgresses(
      @RequestBody List<UUID> activityIds) {

    declaredActivityService.unsubscribeMultiple(activityIds);

    return ResponseEntity.ok("Declared activities successfully unsubscribed");
  }

  @PreAuthorize("hasAuthority('declared-activity:delete:own')")
  @DeleteMapping("/{declaredActivityId}")
  public ResponseEntity<Void> deleteActivity(@PathVariable UUID declaredActivityId) {
    declaredActivityService.delete(declaredActivityId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('declared-activity:update:own')")
  @PutMapping("/finish/{declaredActivityId}")
  public ResponseEntity<Void> finish(
      Principal principal, @Valid @PathVariable UUID declaredActivityId) {
    log.debug(
        "Received request to finish declared activity [{}] for student [{}]",
        declaredActivityId,
        principal.getName());
    declaredActivityService.finish(declaredActivityId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('declared-activity:update:own')")
  @PutMapping("/{declaredActivityId}/submit-for-assessment")
  public ResponseEntity<Void> submitForAssessment(
      Principal principal, @Valid @PathVariable UUID declaredActivityId) {
    log.debug(
        "Received request to submit declared activity [{}] for assessment for student [{}]",
        declaredActivityId,
        principal.getName());
    declaredActivityService.submitForAssessment(declaredActivityId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('declared-activity:update:own')")
  @PutMapping("/{activityId}/reflection")
  public ResponseEntity<String> updateReflection(
      @PathVariable("activityId") UUID activityId,
      @Valid @RequestBody UpdateReflectionRequest request) {

    declaredActivityService.updateReflection(activityId, request.reflection());
    return ResponseEntity.ok("Declared activities successfully updated");
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @PutMapping("/{declaredActivityId}/assessment")
  public ResponseEntity<Void> sendAssessment(
      Principal principal,
      @Valid @PathVariable UUID declaredActivityId,
      @Valid @RequestBody DeclaredActivityAssessmentRequest request) {
    log.debug(
        "Received request to send the assessment of declared activity [{}] by user [{}]",
        declaredActivityId,
        principal.getName());
    declaredActivityService.sendAssessment(
        declaredActivityId, request.comment(), request.grade(), request.validation());
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/{declaredActivityId}")
  public ResponseEntity<DeclaredActivityDetailsDTO> getDeclaredActivityDetails(
      HttpServletRequest request,
      Principal principal,
      @Valid @PathVariable UUID declaredActivityId) {
    log.debug(
        "Received request to get declared activity [{}] details for student [{}]",
        declaredActivityId,
        principal.getName());
    String baseUrl = extractOrigin(request);
    var details = declaredActivityService.getDeclaredActivityDetails(declaredActivityId);
    var status = declaredActivityService.getDeclaredActivityStatus(details.declaredActivity());

    return ResponseEntity.ok(
        declaredActivityDetailsDTOMapper.toDTO(
            details,
            status,
            fileDTOMapper.toFileDTOs(
                details.declaredActivity().getActivity().getFiles(), baseUrl)));
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/{declaredActivityId}/sub-activities/{subActivityId}")
  public ResponseEntity<SubDeclaredActivityDetailsDTO> getSubActivityDetails(
      HttpServletRequest request,
      Principal principal,
      @Valid @PathVariable UUID declaredActivityId,
      @Valid @PathVariable UUID subActivityId) {
    log.debug(
        "Received request to get sub-activity [{}] of declared activity [{}] for student [{}]",
        subActivityId,
        declaredActivityId,
        principal.getName());
    String baseUrl = extractOrigin(request);
    var details = declaredActivityService.getSubActivityDetails(declaredActivityId, subActivityId);
    var subActivity = details.subActivity();
    var content =
        activityContentDtoMapper.toDTO(
            subActivity, fileDTOMapper.toFileDTOs(subActivity.getFiles(), baseUrl));

    return ResponseEntity.ok(
        new SubDeclaredActivityDetailsDTO(details.subDeclaredActivityId(), content));
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/assessments/{declaredActivityId}")
  public ResponseEntity<DeclaredActivityAssessmentDetailsDTO> getAssessmentDetails(
      HttpServletRequest request,
      Principal principal,
      @Valid @PathVariable UUID declaredActivityId) {
    log.debug(
        "Received request to get the assessment details of declared activity [{}] for staff [{}]",
        declaredActivityId,
        principal.getName());
    String baseUrl = extractOrigin(request);
    var details = declaredActivityService.getAssessmentDetails(declaredActivityId);
    var activity = details.declaredActivity().getActivity();

    return ResponseEntity.ok(
        declaredActivityAssessmentDetailsDTOMapper.toDTO(
            details,
            activityContentDtoMapper.toDTOWithSubActivities(
                activity,
                fileDTOMapper.toFileDTOs(activity.getFiles(), baseUrl),
                details.subActivities())));
  }

  @PreAuthorize("hasAuthority('declared-activity:update:own')")
  @PatchMapping("/{declaredActivityId}")
  public ResponseEntity<String> updateDeclaredActivity(
      @Valid @RequestBody DeclaredActivityUpdateRequest declaredActivityUpdateRequest,
      @PathVariable UUID declaredActivityId) {
    var optionalPeriod = Optional.ofNullable(declaredActivityUpdateRequest.period());
    LocalDate startDate = optionalPeriod.map(DeclaredActivityPeriodDTO::startDate).orElse(null);
    LocalDate endDate = optionalPeriod.map(DeclaredActivityPeriodDTO::endDate).orElse(null);
    declaredActivityService.updateDeclaredActivity(
        declaredActivityId, startDate, endDate, declaredActivityUpdateRequest.valorized());
    return ResponseEntity.ok("Declared activity successfully updated");
  }
}
