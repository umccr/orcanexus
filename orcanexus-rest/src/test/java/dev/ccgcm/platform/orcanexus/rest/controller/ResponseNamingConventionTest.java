package dev.ccgcm.platform.orcanexus.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ccgcm.platform.orcanexus.domain.service.FindLimsRecordsUseCase;
import dev.ccgcm.platform.orcanexus.rest.config.PageRequestMapper;
import dev.ccgcm.platform.orcanexus.rest.config.PaginationWebConfiguration;
import dev.ccgcm.platform.orcanexus.rest.config.SnakeCaseNamingConfiguration;
import dev.ccgcm.platform.orcanexus.rest.config.SystemProperties;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Every response property documented for {@code /api/v1} is snake_case (ADR 0013).
 *
 * <p>All controllers in this package are loaded, so a new resource is covered without changes here;
 * a new controller only needs its use case stubbed in {@link StubConfig}.
 */
@WebMvcTest
@ImportAutoConfiguration({
  org.springdoc.core.configuration.SpringDocConfiguration.class,
  org.springdoc.core.properties.SpringDocConfigProperties.class,
  org.springdoc.core.configuration.SpringDocPageableConfiguration.class,
  org.springdoc.core.configuration.SpringDocSortConfiguration.class,
  org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration.class
})
@Import({
  ResponseNamingConventionTest.StubConfig.class,
  PageRequestMapper.class,
  PaginationWebConfiguration.class,
  SnakeCaseNamingConfiguration.class,
  SystemProperties.class
})
class ResponseNamingConventionTest {

  private static final Pattern SNAKE_CASE = Pattern.compile("[a-z][a-z0-9]*(_[a-z0-9]+)*");
  private static final String API_PREFIX = "/api/v1/";

  @SpringBootApplication
  static class TestApplication {}

  static class StubConfig {
    @Bean
    FindLimsRecordsUseCase findLimsRecordsUseCase() {
      return pageRequest -> {
        throw new UnsupportedOperationException();
      };
    }
  }

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;

  @Test
  void everyDocumentedResponsePropertyIsSnakeCase() throws Exception {
    var docs = apiDocs();
    var schemas = docs.get("components").get("schemas");
    var keys = new ArrayList<String>();
    var visited = new HashSet<String>();

    for (var path : docs.get("paths").propertyNames()) {
      if (!path.startsWith(API_PREFIX)) {
        continue;
      }
      for (var operation : docs.get("paths").get(path)) {
        for (var response : operation.path("responses")) {
          for (var media : response.path("content")) {
            collectPropertyKeys(media.path("schema"), schemas, visited, keys);
          }
        }
      }
    }

    assertThat(keys).as("response properties found").isNotEmpty();
    assertThat(keys)
        .as("response property keys must be snake_case")
        .allMatch(key -> SNAKE_CASE.matcher(key).matches());
  }

  private static void collectPropertyKeys(
      JsonNode schema, JsonNode schemas, Set<String> visited, List<String> keys) {
    if (schema == null || !schema.isObject()) {
      return;
    }
    if (schema.has("$ref")) {
      var ref = schema.get("$ref").asString();
      var name = ref.substring(ref.lastIndexOf('/') + 1);
      if (visited.add(name)) {
        collectPropertyKeys(schemas.get(name), schemas, visited, keys);
      }
      return;
    }
    for (var name : schema.path("properties").propertyNames()) {
      keys.add(name);
      collectPropertyKeys(schema.get("properties").get(name), schemas, visited, keys);
    }
    collectPropertyKeys(schema.get("items"), schemas, visited, keys);
    collectPropertyKeys(schema.get("additionalProperties"), schemas, visited, keys);
    for (var combinator : List.of("allOf", "anyOf", "oneOf")) {
      for (var member : schema.path(combinator)) {
        collectPropertyKeys(member, schemas, visited, keys);
      }
    }
  }

  private JsonNode apiDocs() throws Exception {
    var body =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return jsonMapper.readTree(body);
  }
}
