package fr.avenirsesr.portfolio.shared.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webtestclient.autoconfigure.WebTestClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;
import reactor.netty.http.client.HttpClient;

@TestConfiguration(proxyBeanMethods = false)
public class ContainersConfig {

  @Value("${testing.valkey.internal-port:6379}")
  private int valkeyInternalPort;

  @Bean
  @ServiceConnection(name = "redis")
  public GenericContainer<?> valkeyContainer() {
    return new GenericContainer<>(DockerImageName.parse("valkey/valkey:8.0"))
        .withExposedPorts(valkeyInternalPort);
  }

  /**
   * One connection per request: many tests do not read the whole response, which never gives the
   * connection back to the pool. Once the pool is empty, every following request times out.
   */
  @Bean
  WebTestClientBuilderCustomizer connectionPerRequest() {
    return builder ->
        builder.clientConnector(new ReactorClientHttpConnector(HttpClient.newConnection()));
  }
}
