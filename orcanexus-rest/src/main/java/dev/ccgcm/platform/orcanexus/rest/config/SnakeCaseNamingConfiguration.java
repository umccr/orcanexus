package dev.ccgcm.platform.orcanexus.rest.config;

import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.core.util.Json;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.PropertyNamingStrategies;

/**
 * Applies the snake_case response convention (ADR 0013) to both JSON mappers.
 *
 * <p>The application serialises responses with Jackson 3, while springdoc builds the OpenAPI
 * schemas through swagger-core's own Jackson 2 mapper. Each needs the naming strategy, or the
 * documented keys differ from the returned ones. Both are set here, rather than through {@code
 * spring.jackson.property-naming-strategy}, so that they cannot drift apart.
 *
 * <p>Explicit {@code @JsonProperty} names are not renamed by a naming strategy.
 */
@Configuration(proxyBeanMethods = false)
public class SnakeCaseNamingConfiguration {

  @Bean
  JsonMapperBuilderCustomizer snakeCaseJsonMapperCustomizer() {
    return builder -> builder.propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
  }

  @Bean
  ModelResolver snakeCaseModelResolver() {
    return new ModelResolver(
        Json.mapper()
            .copy()
            .setPropertyNamingStrategy(
                com.fasterxml.jackson.databind.PropertyNamingStrategies.SNAKE_CASE));
  }
}
