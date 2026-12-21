package fr.avenirsesr.portfolio.shared.application.adapter.controller;

import fr.avenirsesr.portfolio.common.dataset.DatasetService;
import fr.avenirsesr.portfolio.staff.activity.infrastructure.adapter.referencedata.DiscoveryActivity;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/seeding")
@RequiredArgsConstructor
public class SeedingAdminController {

  private static final String SYSTEM_ACTIVITIES = "system-activities";

  private final DatasetService datasetService;
  private final DiscoveryActivity discoveryActivity;

  @Value("${admin.token:}")
  private String adminToken;

  @PostMapping("/run")
  public ResponseEntity<String> run(@RequestHeader(name = "X-ADMIN-TOKEN") String token) {
    if (adminToken == null || adminToken.isBlank()) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    if (!token.equals(adminToken)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }
    try {
      datasetService.reset();
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Failed to reset the database: " + e.getMessage());
    }
    return ResponseEntity.ok("Seeding is completed.");
  }

  @PostMapping("/{table}/run")
  public ResponseEntity<String> runTable(
      @PathVariable String table,
      @RequestParam(defaultValue = "false") boolean overwrite,
      @RequestHeader(name = "X-ADMIN-TOKEN") String token) {

    if (adminToken == null || adminToken.isBlank()) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    if (!token.equals(adminToken)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    if (!table.equals(SYSTEM_ACTIVITIES)) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body("Only " + SYSTEM_ACTIVITIES + " can be written alone, not " + table);
    }

    try {
      if (overwrite) {
        discoveryActivity.refresh();
      } else {
        discoveryActivity.initialize();
      }
      return ResponseEntity.ok("Seeding completed for table: " + table);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Seeding failed for table " + table + ": " + e.getMessage());
    }
  }
}
