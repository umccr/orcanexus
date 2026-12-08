package dev.ccgcm.platform.orcanexus.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;
import dev.ccgcm.platform.orcanexus.domain.service.FindLimsRecordsUseCase;
import dev.ccgcm.platform.orcanexus.rest.config.PageRequestMapper;
import dev.ccgcm.platform.orcanexus.rest.config.PaginationWebConfiguration;
import java.util.Arrays;
import java.util.Locale;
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

/** The LIMS record is documented in OpenAPI as a closed list of typed fields, not a map. */
@WebMvcTest(controllers = LimsController.class)
@ImportAutoConfiguration({
  org.springdoc.core.configuration.SpringDocConfiguration.class,
  org.springdoc.core.properties.SpringDocConfigProperties.class,
  org.springdoc.core.configuration.SpringDocPageableConfiguration.class,
  org.springdoc.core.configuration.SpringDocSortConfiguration.class,
  org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration.class
})
@Import({
  LimsOpenApiSchemaTest.StubConfig.class,
  PageRequestMapper.class,
  PaginationWebConfiguration.class
})
class LimsOpenApiSchemaTest {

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
  void limsRecordSchemaListsEveryFieldWithItsType() throws Exception {
    var schema = limsRecordSchema();
    var properties = schema.get("properties");

    assertThat(properties.propertyNames()).containsExactlyInAnyOrder(expectedFieldNames());
    assertThat(properties.get("library_id").get("type").asString()).isEqualTo("string");
    assertThat(properties.get("sequencing_run_date").get("format").asString()).isEqualTo("date");
    assertThat(properties.get("load_datetime").get("format").asString()).isEqualTo("date-time");
  }

  @Test
  void limsRecordSchemaIsNotAMap() throws Exception {
    assertThat(limsRecordSchema().has("additionalProperties")).isFalse();
  }

  private JsonNode limsRecordSchema() throws Exception {
    var body =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    var docs = jsonMapper.readTree(body);
    var schemas = docs.get("components").get("schemas");
    var pageRef =
        docs.at("/paths/~1api~1v1~1lims/get/responses/200/content/*~1*/schema/$ref").asString();
    var page = schemas.get(simpleName(pageRef));
    var itemRef = page.at("/properties/content/items/$ref").asString();

    assertThat(itemRef).as("content items are a named schema").isNotBlank();
    return schemas.get(simpleName(itemRef));
  }

  private static String simpleName(String ref) {
    return ref.substring(ref.lastIndexOf('/') + 1);
  }

  private static String[] expectedFieldNames() {
    return Arrays.stream(LimsRow.class.getRecordComponents())
        .map(c -> c.getName().replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT))
        .toArray(String[]::new);
  }
}
