package fr.avenirsesr.portfolio.file.infrastructure.adapter.referencedata;

import fr.avenirsesr.portfolio.common.dataset.ReferenceData;
import fr.avenirsesr.portfolio.common.file.domain.model.FileResource;
import fr.avenirsesr.portfolio.common.file.domain.model.enums.EFileType;
import fr.avenirsesr.portfolio.common.file.domain.port.output.service.FileStorageService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Gives a content to the files of the dataset, whose uri is {@code sample}: a sample of their type
 * is written in the storage of the environment (local or S3).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SampleFiles implements ReferenceData {

  private final JdbcTemplate jdbcTemplate;
  private final FileStorageService fileStorageService;

  private record SampleFile(UUID id, String name, EFileType type) {}

  @Override
  public void initialize() {
    var files =
        jdbcTemplate.query(
            "SELECT id, file_name, file_type FROM file WHERE uri = 'sample'",
            (row, index) ->
                new SampleFile(
                    row.getObject("id", UUID.class),
                    row.getString("file_name"),
                    EFileType.valueOf(row.getString("file_type"))));
    files.forEach(this::store);
    if (!files.isEmpty()) {
      log.info("✔ {} sample files stored", files.size());
    }
  }

  private void store(SampleFile file) {
    var sample = sampleOf(file.type());
    try {
      var size = sample.contentLength();
      var uri =
          fileStorageService.upload(
              new FileResource(file.id(), file.name(), file.type(), size, sample::getInputStream));
      jdbcTemplate.update("UPDATE file SET uri = ?, size = ? WHERE id = ?", uri, size, file.id());
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read the sample of " + file.type(), e);
    }
  }

  private static Resource sampleOf(EFileType type) {
    var sample = new ClassPathResource("dataset/files/sample." + type.name().toLowerCase());
    return sample.exists()
        ? sample
        : new ByteArrayResource("placeholder".getBytes(StandardCharsets.UTF_8));
  }
}
