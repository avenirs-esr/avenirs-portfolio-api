package fr.avenirsesr.portfolio.shared.infrastructure;

import fr.avenirsesr.portfolio.common.dataset.DatasetMaintenance;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Checks that the demo data follows the changelogs. Also the tool that updates it: see
 * scripts/dataset.sh.
 */
class DatasetIT {

  private static final String EMPTY_DATABASE =
      "jdbc:tc:postgresql:17-alpine:///empty?TC_INITSCRIPT=postgres-init.sql";

  @Test
  void demo_dataset_is_up_to_date() throws Exception {
    try (var connection = DriverManager.getConnection(EMPTY_DATABASE, "test", "test")) {
      new DatasetMaintenance(
              Path.of("src/main/resources/dataset"), "dev", Map.of("avenirs.admin.role", "test"))
          .run(connection);
    }
  }
}
