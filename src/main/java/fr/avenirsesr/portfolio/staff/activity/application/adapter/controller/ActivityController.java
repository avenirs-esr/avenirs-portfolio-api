package fr.avenirsesr.portfolio.staff.activity.application.adapter.controller;

import static fr.avenirsesr.portfolio.shared.application.adapter.Utils.extractOrigin;

import fr.avenirsesr.portfolio.common.data.application.adapter.dto.PageInfoDTO;
import fr.avenirsesr.portfolio.common.data.application.adapter.response.PagedResponse;
import fr.avenirsesr.portfolio.common.data.domain.model.PageCriteria;
import fr.avenirsesr.portfolio.common.data.domain.model.PagedResult;
import fr.avenirsesr.portfolio.shared.application.adapter.dto.CreationResponse;
import fr.avenirsesr.portfolio.shared.application.adapter.dto.FileDTO;
import fr.avenirsesr.portfolio.shared.application.adapter.mapper.FileDTOMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityAuthorizationDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityContentDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityDashboardDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityFeedbacksPreviewDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityNavigationDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityOverviewDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityPresentationDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityStaffLibraryDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.ActivityStaffOverviewDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.InactiveStudentDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.dto.StaffCandidateDTO;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityAuthorizationDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityContentDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityFeedbacksPreviewMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityNavigationMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityOverviewDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityPresentationDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityStaffLibraryDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.ActivityStaffOverviewDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.InactiveStudentDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.mapper.StaffInfoDtoMapper;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityAuthorizationsRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDraftCreationRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDraftUpdateRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.request.ActivityDuplicationRequest;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.response.ActivityDraftCreationResponse;
import fr.avenirsesr.portfolio.staff.activity.application.adapter.response.ActivityDraftUpdateResponse;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityPresentationData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffLibraryData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityStaffOverviewData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.ActivityWithStudentStatusData;
import fr.avenirsesr.portfolio.staff.activity.domain.data.InactiveStudentData;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.staff.activity.domain.model.DraftFileUpload;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityAssessmentType;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityStatus;
import fr.avenirsesr.portfolio.staff.activity.domain.model.enums.EActivityThematic;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityAuthorizationService;
import fr.avenirsesr.portfolio.staff.activity.domain.port.input.ActivityService;
import fr.avenirsesr.portfolio.student.activity.application.adapter.dto.DeclaredActivityToAssessDTO;
import fr.avenirsesr.portfolio.student.activity.application.adapter.mapper.DeclaredActivityToAssessDTOMapper;
import fr.avenirsesr.portfolio.student.activity.domain.data.DeclaredActivityToAssessData;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EActivityAssessmentStatus;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.user.domain.model.Staff;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@AllArgsConstructor
@RestController
@RequestMapping("/me/activities")
public class ActivityController {
  private final ActivityService activityService;
  private final ActivityAuthorizationService activityAuthorizationService;
  private final ActivityPresentationDtoMapper activityPresentationDtoMapper;
  private final ActivityContentDtoMapper activityContentDtoMapper;
  private final ActivityNavigationMapper activityNavigationMapper;
  private final ActivityOverviewDtoMapper activityOverviewDtoMapper;
  private final ActivityStaffOverviewDtoMapper activityStaffOverviewDtoMapper;
  private final ActivityStaffLibraryDtoMapper activityStaffLibraryDtoMapper;
  private final ActivityFeedbacksPreviewMapper activityFeedbacksPreviewMapper;
  private final InactiveStudentDtoMapper inactiveStudentDtoMapper;
  private final ActivityAuthorizationDtoMapper activityAuthorizationDtoMapper;
  private final StaffInfoDtoMapper staffInfoDtoMapper;
  private final DeclaredActivityToAssessDTOMapper declaredActivityToAssessDTOMapper;
  private final FileDTOMapper fileDTOMapper;

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/{activityStatus}/{activityId}/presentation")
  public ResponseEntity<ActivityPresentationDTO> getActivityPresentation(
      HttpServletRequest request,
      @PathVariable
          @Parameter(
              name = "activityStatus",
              in = ParameterIn.PATH,
              required = true,
              schema = @Schema(ref = "#/components/schemas/EActivityStatus"))
          EActivityStatus activityStatus,
      @PathVariable UUID activityId) {
    log.debug("Received request to get activity [{}] presentation", activityId);

    String baseUrl = extractOrigin(request);
    ActivityPresentationData activityPresentation =
        activityService.getActivityPresentation(activityStatus, activityId);
    var dto = activityPresentationDtoMapper.toDTO(activityPresentation, baseUrl);
    return ResponseEntity.ok(dto);
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/{activityId}/dashboard")
  public ResponseEntity<ActivityDashboardDTO> getActivityDashboard(
      Principal principal, @PathVariable UUID activityId) {
    log.debug(
        "Received request to get activity [{}] dashboard by user [{}]",
        activityId,
        principal.getName());

    var dashboard = activityService.getActivityDashboard(activityId);
    return ResponseEntity.ok(
        new ActivityDashboardDTO(
            dashboard.uniqueStudentViews(),
            dashboard.enrolledStudents(),
            dashboard.unsubscriptionsLast30Days(),
            dashboard.inactiveStudentsLast30Days()));
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/{activityId}/dashboard/inactive-students")
  public ResponseEntity<List<InactiveStudentDTO>> getActivityInactiveStudents(
      Principal principal, @PathVariable UUID activityId) {
    log.debug(
        "Received request to get the inactive students of activity [{}] by user [{}]",
        activityId,
        principal.getName());

    List<InactiveStudentData> inactiveStudents = activityService.getInactiveStudents(activityId);
    return ResponseEntity.ok(
        inactiveStudents.stream().map(inactiveStudentDtoMapper::toDTO).toList());
  }

  @PreAuthorize("hasAuthority('activity:document:read:contextual')")
  @GetMapping("/{activityStatus}/{activityId}/content")
  public ResponseEntity<ActivityContentDTO> getActivityContent(
      HttpServletRequest request,
      @PathVariable
          @Parameter(
              name = "activityStatus",
              in = ParameterIn.PATH,
              required = true,
              schema = @Schema(ref = "#/components/schemas/EActivityStatus"))
          EActivityStatus activityStatus,
      @PathVariable UUID activityId) {
    log.debug("Received request to get activity [{}] content", activityId);

    String baseUrl = extractOrigin(request);
    ActivityContentDTO dto =
        switch (activityStatus) {
          case PUBLISHED, UNPUBLISHED -> {
            var activity = activityService.getActivityById(activityId);
            var mainActivity = activityService.getMainActivityOf(activity);
            yield activityContentDtoMapper.toDTO(
                activity,
                mainActivity.getStatus(),
                activityService.hasDraftForActivity(mainActivity.getId()),
                activityService.hasEnrolledStudents(mainActivity.getId()),
                activityAuthorizationService.getLoggedInStaffRights(mainActivity.getId()),
                fileDTOMapper.toFileDTOs(activity.getFiles(), baseUrl),
                activityService.getSubActivityOverviews(activity.getId()),
                activityService.resolveTargets(
                    activity.getTargetInstitutionIds(), activity.getTargetGroupIds()));
          }
          case DRAFT -> {
            var draft = activityService.getActivityDraftById(activityId);
            var mainActivityId = draft.getMainActivityId().orElse(draft.getId());
            yield activityContentDtoMapper.toDTO(
                draft,
                activityService.hasEnrolledStudents(mainActivityId),
                activityAuthorizationService.getLoggedInStaffDraftRights(mainActivityId),
                fileDTOMapper.toFileDTOs(draft.getFiles(), baseUrl),
                activityService.getDraftSubActivityOverviews(draft.getId()),
                activityService.resolveTargets(
                    draft.getTargetInstitutionIds(), draft.getTargetGroupIds()));
          }
        };
    return ResponseEntity.ok(dto);
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/staff/working-space")
  public ResponseEntity<PagedResponse<ActivityStaffOverviewDTO>> getStaffActivityWorkingSpace(
      Principal principal,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize,
      @Parameter(schema = @Schema(ref = "#/components/schemas/EActivityStatus"))
          @RequestParam(required = false)
          EActivityStatus status) {
    var pageCriteria = new PageCriteria(page, pageSize);
    log.debug(
        "Received request to get activity working space view of user [{}] (page= {}, fileSize= {})",
        principal.getName(),
        pageCriteria.page(),
        pageCriteria.pageSize());

    PagedResult<ActivityStaffOverviewData> pagedResult =
        activityService.staffActivityWorkingSpace(pageCriteria, status);

    var viewResponse =
        new PagedResponse<>(
            pagedResult.content().stream().map(activityStaffOverviewDtoMapper::toDTO).toList(),
            PageInfoDTO.fromDomain(pagedResult.pageInfo()));

    return ResponseEntity.ok(viewResponse);
  }

  @PreAuthorize("hasAuthority('activity:library:staff:read')")
  @GetMapping("/staff/library")
  public ResponseEntity<PagedResponse<ActivityStaffLibraryDTO>> getStaffActivityLibrary(
      Principal principal,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize,
      @Parameter(schema = @Schema(ref = "#/components/schemas/EActivityThematic"))
          @RequestParam(required = false)
          EActivityThematic thematic) {
    var pageCriteria = new PageCriteria(page, pageSize);
    log.debug(
        "Received request to get activity library view of user [{}] (page= {}, fileSize= {})",
        principal.getName(),
        pageCriteria.page(),
        pageCriteria.pageSize());

    PagedResult<ActivityStaffLibraryData> pagedResult =
        activityService.staffActivityLibrary(thematic, pageCriteria);

    var viewResponse =
        new PagedResponse<>(
            pagedResult.content().stream().map(activityStaffLibraryDtoMapper::toDTO).toList(),
            PageInfoDTO.fromDomain(pagedResult.pageInfo()));

    return ResponseEntity.ok(viewResponse);
  }

  @PreAuthorize("hasAuthority('activity:catalog:read:contextual')")
  @GetMapping
  public ResponseEntity<PagedResponse<ActivityOverviewDTO>> getActivitiesView(
      Principal principal,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize,
      @Parameter(schema = @Schema(ref = "#/components/schemas/EActivityThematic"))
          @RequestParam(required = false)
          EActivityThematic thematic) {
    var pageCriteria = new PageCriteria(page, pageSize);
    log.debug(
        "Received request to activities view of user [{}] (page= {}, pageSize= {})",
        principal.getName(),
        pageCriteria.page(),
        pageCriteria.pageSize());

    PagedResult<ActivityWithStudentStatusData> pagedResult =
        activityService.activitiesView(thematic, pageCriteria);

    var viewResponse =
        new PagedResponse<>(
            pagedResult.content().stream().map(activityOverviewDtoMapper::toDTO).toList(),
            PageInfoDTO.fromDomain(pagedResult.pageInfo()));

    return ResponseEntity.ok(viewResponse);
  }

  @PreAuthorize("hasAuthority('activity:catalog:read:contextual')")
  @GetMapping("/latest")
  public ResponseEntity<PagedResponse<ActivityOverviewDTO>> getLatestActivitiesView(
      Principal principal,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize) {
    var pageCriteria = new PageCriteria(page, pageSize);
    log.debug(
        "Received request to latest activities view by user [{}] (page= {}, pageSize= {})",
        principal.getName(),
        pageCriteria.page(),
        pageCriteria.pageSize());

    PagedResult<ActivityWithStudentStatusData> pagedResult =
        activityService.latestActivitiesView(pageCriteria);

    var viewResponse =
        new PagedResponse<>(
            pagedResult.content().stream().map(activityOverviewDtoMapper::toDTO).toList(),
            PageInfoDTO.fromDomain(pagedResult.pageInfo()));

    return ResponseEntity.ok(viewResponse);
  }

  @PreAuthorize("hasAuthority('activity:catalog:read:contextual')")
  @GetMapping("/navigation")
  public ResponseEntity<List<ActivityNavigationDTO>> getActivityNavigation() {
    return ResponseEntity.ok(
        activityNavigationMapper.toDTO(activityService.getActivityNavigation()));
  }

  @PreAuthorize("hasAuthority('activity:create')")
  @PostMapping("/create-draft/{activityId}")
  public ResponseEntity<ActivityDraftCreationResponse> createDraftFromActivity(
      Principal principal, @PathVariable UUID activityId) {
    log.debug(
        "Received request to create draft from activity [{}] by user [{}]",
        activityId,
        principal.getName());

    var draft = activityService.createDraftFromActivity(activityId);
    return ResponseEntity.ok(new ActivityDraftCreationResponse(draft.getId()));
  }

  @PreAuthorize("hasAuthority('activity:duplicate')")
  @PostMapping("/duplicate/{activityId}")
  public ResponseEntity<ActivityDraftCreationResponse> duplicateActivity(
      Principal principal,
      @PathVariable UUID activityId,
      @RequestBody ActivityDuplicationRequest body) {
    log.debug(
        "Received request to duplicate activity [{}] as [{}] by user [{}]",
        activityId,
        body.title(),
        principal.getName());

    var duplicate = activityService.duplicateActivity(activityId, body.title());
    return ResponseEntity.ok(new ActivityDraftCreationResponse(duplicate.getId()));
  }

  @PreAuthorize("hasAuthority('activity:create')")
  @PostMapping("/draft")
  public ResponseEntity<ActivityDraftCreationResponse> createActivityDraft(
      Principal principal, @RequestBody ActivityDraftCreationRequest body) {
    log.debug(
        "Received request to create activity draft by user [{}] body : {}",
        principal.getName(),
        body);

    var draft = activityService.createActivityDraft(body.title());
    return ResponseEntity.ok(new ActivityDraftCreationResponse(draft.getId()));
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @PostMapping("/draft/{activityDraftId}/sub-activities")
  public ResponseEntity<ActivityDraftCreationResponse> createSubActivityDraft(
      Principal principal,
      @PathVariable UUID activityDraftId,
      @RequestBody ActivityDraftCreationRequest body) {
    log.debug(
        "Received request to add a sub-activity to activity draft [{}] by user [{}] body : {}",
        activityDraftId,
        principal.getName(),
        body);

    var subActivity = activityService.createSubActivityDraft(activityDraftId, body.title());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new ActivityDraftCreationResponse(subActivity.getId()));
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @PutMapping("/draft/{activityDraftId}/sub-activities/order")
  public ResponseEntity<Void> updateSubActivityDraftsOrder(
      Principal principal,
      @PathVariable UUID activityDraftId,
      @RequestBody List<UUID> subActivityIds) {
    log.debug(
        "Received request to reorder the sub-activities of activity draft [{}] by user [{}] body :"
            + " {}",
        activityDraftId,
        principal.getName(),
        subActivityIds);

    activityService.updateSubActivityDraftsOrder(activityDraftId, subActivityIds);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @DeleteMapping("/draft/{activityDraftId}/sub-activities/{subActivityId}")
  public ResponseEntity<Void> deleteSubActivityDraft(
      Principal principal, @PathVariable UUID activityDraftId, @PathVariable UUID subActivityId) {
    log.debug(
        "Received request to delete sub-activity [{}] of activity draft [{}] by user [{}]",
        subActivityId,
        activityDraftId,
        principal.getName());

    activityService.deleteSubActivityDraft(activityDraftId, subActivityId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('activity:create')")
  @PostMapping("/publish/{activityDraftId}")
  public ResponseEntity<CreationResponse> publishActivityDraft(
      Principal principal, @PathVariable UUID activityDraftId) {
    log.debug(
        "Received request to publish activity draft {} by user [{}]",
        activityDraftId,
        principal.getName());

    var activity = activityService.publish(activityDraftId);
    return ResponseEntity.ok(new CreationResponse(activity.getId()));
  }

  @PreAuthorize("hasAuthority('activity:published:update:contextual')")
  @PostMapping("/unpublish/{activityId}")
  public ResponseEntity<Void> unpublishActivity(
      Principal principal, @PathVariable UUID activityId) {
    log.debug(
        "Received request to unpublish activity {} by user [{}]", activityId, principal.getName());

    activityService.unpublish(activityId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('activity:delete')")
  @DeleteMapping("/draft/{activityDraftId}")
  public ResponseEntity<String> deleteActivityDraft(
      Principal principal, @PathVariable UUID activityDraftId) {
    log.debug(
        "Received request to delete activity draft {} by user [{}]",
        activityDraftId,
        principal.getName());

    activityService.deleteDraft(activityDraftId);

    return ResponseEntity.ok("Activity draft successfully deleted");
  }

  @PreAuthorize("hasAuthority('activity:admin:management')")
  @DeleteMapping("/{activityId}")
  public ResponseEntity<Void> deleteActivityDefinitively(
      Principal principal, @PathVariable UUID activityId) {
    log.debug(
        "Received request to definitively delete activity {} by user [{}]",
        activityId,
        principal.getName());

    activityService.deleteActivityDefinitively(activityId);

    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @PatchMapping("/{activityDraftId}")
  public ResponseEntity<ActivityDraftUpdateResponse> updateActivityDraft(
      Principal principal,
      @PathVariable UUID activityDraftId,
      @RequestBody ActivityDraftUpdateRequest body) {
    log.debug(
        "Received request to update activity draft by user [{}] for draft {} body : {}",
        principal.getName(),
        activityDraftId,
        body);

    var draft =
        activityService.updateActivityDraft(
            activityDraftId,
            body.title(),
            body.thematic(),
            body.summary(),
            body.description(),
            body.recommendedCompletionContexts(),
            body.startDate(),
            body.endDate(),
            body.traceAllowedAssociations(),
            body.feedbackAllowedIterations(),
            body.enableReflection(),
            body.links(),
            body.enableCompletionPeriod(),
            body.targetInstitutionIds(),
            body.targetGroupIds(),
            body.national(),
            body.assessment() == null ? null : body.assessment().toDomain());
    return ResponseEntity.ok(new ActivityDraftUpdateResponse(draft.getId()));
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @PostMapping(
      value = "/draft/{activityDraftId}/banner",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<FileDTO> uploadDraftBanner(
      HttpServletRequest request,
      Principal principal,
      @PathVariable UUID activityDraftId,
      @RequestParam("file") MultipartFile file) {
    log.debug(
        "Received request to upload banner for activity draft [{}] by user [{}]",
        activityDraftId,
        principal.getName());
    var uploaded =
        activityService.uploadDraftBanner(
            activityDraftId,
            file.getOriginalFilename(),
            file.getContentType(),
            file.getSize(),
            file::getInputStream);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(fileDTOMapper.toFileDTO(uploaded, extractOrigin(request)));
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @DeleteMapping("/draft/{activityDraftId}/banner")
  public ResponseEntity<Void> deleteDraftBanner(
      Principal principal, @PathVariable UUID activityDraftId) {
    log.debug(
        "Received request to delete banner of activity draft [{}] by user [{}]",
        activityDraftId,
        principal.getName());
    activityService.deleteDraftBanner(activityDraftId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @PostMapping(
      value = "/draft/{activityDraftId}/files",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<List<FileDTO>> addDraftFiles(
      HttpServletRequest request,
      Principal principal,
      @PathVariable UUID activityDraftId,
      @RequestParam("files") List<MultipartFile> files) {
    log.debug(
        "Received request to add {} file(s) to activity draft [{}] by user [{}]",
        files.size(),
        activityDraftId,
        principal.getName());
    var uploads =
        files.stream()
            .map(
                file ->
                    new DraftFileUpload(
                        file.getOriginalFilename(),
                        file.getContentType(),
                        file.getSize(),
                        file::getInputStream))
            .toList();

    var uploaded = activityService.addDraftFiles(activityDraftId, uploads);

    var origin = extractOrigin(request);

    var body = uploaded.stream().map(file -> fileDTOMapper.toFileDTO(file, origin)).toList();
    return ResponseEntity.status(HttpStatus.CREATED).body(body);
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @PostMapping(
      value = "/draft/{activityDraftId}/file",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<FileDTO> addDraftFile(
      HttpServletRequest request,
      Principal principal,
      @PathVariable UUID activityDraftId,
      @RequestParam("file") MultipartFile file) {
    log.debug(
        "Received request to add file to activity draft [{}] by user [{}]",
        activityDraftId,
        principal.getName());
    var uploaded =
        activityService.addDraftFile(
            activityDraftId,
            file.getOriginalFilename(),
            file.getContentType(),
            file.getSize(),
            file::getInputStream);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(fileDTOMapper.toFileDTO(uploaded, extractOrigin(request)));
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @DeleteMapping("/draft/{activityDraftId}/files/{fileId}")
  public ResponseEntity<Void> deleteDraftFile(
      Principal principal, @PathVariable UUID activityDraftId, @PathVariable UUID fileId) {
    log.debug(
        "Received request to delete file [{}] of activity draft [{}] by user [{}]",
        fileId,
        activityDraftId,
        principal.getName());
    activityService.deleteDraftFile(activityDraftId, fileId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @DeleteMapping("/draft/{activityDraftId}/files")
  public ResponseEntity<Void> deleteDraftFiles(
      Principal principal,
      @PathVariable UUID activityDraftId,
      @RequestParam("ids") Set<UUID> fileIds) {
    log.debug(
        "Delete files {} of activity draft [{}] by user [{}]",
        fileIds,
        activityDraftId,
        principal.getName());
    activityService.deleteDraftFiles(activityDraftId, fileIds);
    return ResponseEntity.noContent().build();
  }

  @GetMapping(
      value = "/draft/{activityDraftId}/files/{fileId}/download",
      produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
  @PreAuthorize("hasAuthority('activity:document:download:contextual')")
  public ResponseEntity<Resource> downloadDraftFile(
      Principal principal, @PathVariable UUID activityDraftId, @PathVariable UUID fileId)
      throws IOException {
    log.debug(
        "Received request to download file [{}] of activity draft [{}] by user [{}]",
        fileId,
        activityDraftId,
        principal.getName());
    var downloadedFile = activityService.downloadDraftFile(activityDraftId, fileId);
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"" + downloadedFile.fileName() + "\"")
        .contentLength(downloadedFile.size())
        .body(new InputStreamResource(downloadedFile.content().open()));
  }

  @GetMapping(
      value = "/{activityId}/files/{fileId}/download",
      produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
  @PreAuthorize("hasAuthority('activity:document:download:contextual')")
  public ResponseEntity<Resource> downloadActivityFile(
      Principal principal, @PathVariable UUID activityId, @PathVariable UUID fileId)
      throws IOException {
    log.debug(
        "Received request to download file [{}] of activity [{}] by user [{}]",
        fileId,
        activityId,
        principal.getName());
    var downloadedFile = activityService.downloadActivityFile(activityId, fileId);
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"" + downloadedFile.fileName() + "\"")
        .contentLength(downloadedFile.size())
        .body(new InputStreamResource(downloadedFile.content().open()));
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/{activityStatus}/{activityId}/authorizations")
  public ResponseEntity<List<ActivityAuthorizationDTO>> getActivityAuthorizations(
      Principal principal,
      @PathVariable
          @Parameter(
              name = "activityStatus",
              in = ParameterIn.PATH,
              required = true,
              schema = @Schema(ref = "#/components/schemas/EActivityStatus"))
          EActivityStatus activityStatus,
      @PathVariable UUID activityId) {
    log.debug(
        "Received request to get the {} authorizations of activity [{}] by user [{}]",
        activityStatus,
        activityId,
        principal.getName());

    var authorizations =
        activityStatus == EActivityStatus.DRAFT
            ? activityAuthorizationService.getDraftAuthorizations(activityId)
            : activityAuthorizationService.getActivityAuthorizations(activityId);
    return ResponseEntity.ok(activityAuthorizationDtoMapper.toDTOs(authorizations));
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/{activityStatus}/{activityId}/authorizations/candidates")
  public ResponseEntity<PagedResponse<StaffCandidateDTO>> searchActivityAuthorizationCandidates(
      Principal principal,
      @PathVariable
          @Parameter(
              name = "activityStatus",
              in = ParameterIn.PATH,
              required = true,
              schema = @Schema(ref = "#/components/schemas/EActivityStatus"))
          EActivityStatus activityStatus,
      @PathVariable UUID activityId,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize) {
    var pageCriteria = new PageCriteria(page, pageSize);
    log.debug(
        "Received request to search the {} authorization candidates of activity [{}] by user [{}]"
            + " (page= {}, pageSize= {})",
        activityStatus,
        activityId,
        principal.getName(),
        pageCriteria.page(),
        pageCriteria.pageSize());

    PagedResult<Staff> candidates =
        activityStatus == EActivityStatus.DRAFT
            ? activityAuthorizationService.searchDraftAuthorizationCandidates(
                activityId, keyword, pageCriteria)
            : activityAuthorizationService.searchAuthorizationCandidates(
                activityId, keyword, pageCriteria);
    return ResponseEntity.ok(
        new PagedResponse<>(
            candidates.content().stream().map(staffInfoDtoMapper::toCandidateDTO).toList(),
            PageInfoDTO.fromDomain(candidates.pageInfo())));
  }

  @PreAuthorize("hasAuthority('activity:update')")
  @PutMapping("/{activityStatus}/{activityId}/authorizations")
  public ResponseEntity<List<ActivityAuthorizationDTO>> defineActivityAuthorizations(
      Principal principal,
      @PathVariable
          @Parameter(
              name = "activityStatus",
              in = ParameterIn.PATH,
              required = true,
              schema = @Schema(ref = "#/components/schemas/EActivityStatus"))
          EActivityStatus activityStatus,
      @PathVariable UUID activityId,
      @RequestBody ActivityAuthorizationsRequest body) {
    log.debug(
        "Received request to define the {} authorizations of activity [{}] by user [{}] body : {}",
        activityStatus,
        activityId,
        principal.getName(),
        body);

    var definitions = activityAuthorizationDtoMapper.toDefinitions(body);
    var authorizations =
        activityStatus == EActivityStatus.DRAFT
            ? activityAuthorizationService.defineDraftAuthorizations(activityId, definitions)
            : activityAuthorizationService.defineActivityAuthorizations(activityId, definitions);
    return ResponseEntity.ok(activityAuthorizationDtoMapper.toDTOs(authorizations));
  }

  @PreAuthorize("hasAuthority('feedback:request:read:assigned')")
  @GetMapping("/with-feedbacks")
  public ResponseEntity<PagedResponse<ActivityFeedbacksPreviewDTO>> getActivitiesWithFeedbacks(
      Principal principal,
      @Parameter(
              array = @ArraySchema(schema = @Schema(ref = "#/components/schemas/EFeedbackStatus")))
          @RequestParam(required = false)
          List<EFeedbackStatus> statuses,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize) {
    var pageCriteria = new PageCriteria(page, pageSize);
    log.debug(
        "Received request to get activities with feedbacks for user [{}] (statuses={}, page={},"
            + " pageSize={})",
        principal.getName(),
        statuses,
        pageCriteria.page(),
        pageCriteria.pageSize());

    PagedResult<Activity> pagedResult =
        activityService.getActivitiesWithFeedbacks(statuses, pageCriteria);

    var response =
        new PagedResponse<>(
            pagedResult.content().stream().map(activityFeedbacksPreviewMapper::toDTO).toList(),
            PageInfoDTO.fromDomain(pagedResult.pageInfo()));

    return ResponseEntity.ok(response);
  }

  @PreAuthorize("hasAuthority('activity:read:contextual')")
  @GetMapping("/assessments")
  public ResponseEntity<PagedResponse<DeclaredActivityToAssessDTO>> getDeclaredActivitiesToAssess(
      Principal principal,
      @Parameter(
              array =
                  @ArraySchema(
                      schema = @Schema(ref = "#/components/schemas/EActivityAssessmentStatus")))
          @RequestParam(required = false)
          List<EActivityAssessmentStatus> statuses,
      @Parameter(
              array =
                  @ArraySchema(
                      schema = @Schema(ref = "#/components/schemas/EActivityAssessmentType")))
          @RequestParam(required = false)
          List<EActivityAssessmentType> types,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize) {
    var pageCriteria = new PageCriteria(page, pageSize);
    log.debug(
        "Received request to get the declared activities to assess by user [{}] (statuses={},"
            + " types={}, page={}, pageSize={})",
        principal.getName(),
        statuses,
        types,
        pageCriteria.page(),
        pageCriteria.pageSize());

    PagedResult<DeclaredActivityToAssessData> pagedResult =
        activityService.getDeclaredActivitiesToAssess(statuses, types, pageCriteria);

    var response =
        new PagedResponse<>(
            pagedResult.content().stream().map(declaredActivityToAssessDTOMapper::toDTO).toList(),
            PageInfoDTO.fromDomain(pagedResult.pageInfo()));

    return ResponseEntity.ok(response);
  }
}
