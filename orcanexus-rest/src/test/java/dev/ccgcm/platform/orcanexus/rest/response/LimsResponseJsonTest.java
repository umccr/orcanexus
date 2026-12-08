package dev.ccgcm.platform.orcanexus.rest.response;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import tools.jackson.databind.json.JsonMapper;

/** Pins the JSON form of a LIMS record to what the untyped pass-through response produced. */
@JsonTest
class LimsResponseJsonTest {

  /** The LIMS keys and their order as returned before the typed contract. */
  static final List<String> EXPECTED_KEYS =
      List.of(
          "sequencing_run_id",
          "sequencing_run_date",
          "library_id",
          "alias_library_id",
          "internal_subject_id",
          "external_subject_id",
          "sample_id",
          "external_sample_id",
          "experiment_id",
          "project_id",
          "owner_id",
          "workflow",
          "phenotype",
          "type",
          "assay",
          "quality",
          "source",
          "truseq_index",
          "load_datetime");

  @SpringBootConfiguration
  static class Config {}

  @Autowired private JsonMapper jsonMapper;

  @Test
  void keysAreTheColumnNamesInColumnOrder() {
    var json = toMap(LimsResponse.from(fullRow()));

    assertThat(json.keySet()).containsExactlyElementsOf(EXPECTED_KEYS);
    assertThat(json.get("library_id")).isEqualTo("L2400001");
  }

  @Test
  void dateAndPointInTimeKeepTheirFormats() {
    var json = toMap(LimsResponse.from(fullRow()));

    assertThat(json.get("sequencing_run_date")).isEqualTo("2024-01-15");
    assertThat(json.get("load_datetime")).isEqualTo("2024-01-15T10:00:00+11:00");
  }

  @Test
  void emptyColumnsArePresentAsNull() {
    var json = toMap(LimsResponse.from(emptyRow()));

    assertThat(json.keySet()).containsExactlyElementsOf(EXPECTED_KEYS);
    assertThat(json.values()).containsOnlyNulls();
  }

  @Test
  void pagingEnvelopeKeepsItsOwnNames() {
    var page =
        new PagedModel<>(
            new PageImpl<>(List.of(LimsResponse.from(fullRow())), PageRequest.of(0, 5), 12L));

    var json = toMap(page);

    assertThat(json.keySet()).containsExactly("content", "page");
    assertThat(((Map<?, ?>) json.get("page")).keySet().stream().map(String::valueOf).toList())
        .containsExactly("size", "number", "totalElements", "totalPages");
  }

  private Map<String, Object> toMap(Object value) {
    @SuppressWarnings("unchecked")
    Map<String, Object> map =
        jsonMapper.readValue(jsonMapper.writeValueAsString(value), LinkedHashMap.class);
    return map;
  }

  static LimsRow fullRow() {
    return new LimsRow(
        "240115_A00001_0001_SYNTHETIC",
        LocalDate.of(2024, 1, 15),
        "L2400001",
        "L2400001_alias",
        "SBJ00001",
        "EXT-SBJ-1",
        "PRJ240001",
        "EXT-SMP-1",
        "EXP-1",
        "PROJ-1",
        "OWNER-1",
        "clinical",
        "tumor",
        "WGS",
        "TSqNano",
        "good",
        "FFPE",
        "AAAAAAAA",
        OffsetDateTime.of(2024, 1, 15, 10, 0, 0, 0, ZoneOffset.ofHours(11)));
  }

  static LimsRow emptyRow() {
    return new LimsRow(
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null);
  }
}
