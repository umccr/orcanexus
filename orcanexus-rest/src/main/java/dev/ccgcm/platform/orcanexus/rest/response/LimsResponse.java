package dev.ccgcm.platform.orcanexus.rest.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * A LIMS record in the API response. JSON keys are the physical column names, in column order.
 * Names are set per component with {@link JsonProperty}, which both the serialiser and the OpenAPI
 * generator read, so the paging envelope keeps its own names.
 */
public record LimsResponse(
    @JsonProperty("sequencing_run_id") String sequencingRunId,
    @JsonProperty("sequencing_run_date") LocalDate sequencingRunDate,
    @JsonProperty("library_id") String libraryId,
    @JsonProperty("alias_library_id") String aliasLibraryId,
    @JsonProperty("internal_subject_id") String internalSubjectId,
    @JsonProperty("external_subject_id") String externalSubjectId,
    @JsonProperty("sample_id") String sampleId,
    @JsonProperty("external_sample_id") String externalSampleId,
    @JsonProperty("experiment_id") String experimentId,
    @JsonProperty("project_id") String projectId,
    @JsonProperty("owner_id") String ownerId,
    @JsonProperty("workflow") String workflow,
    @JsonProperty("phenotype") String phenotype,
    @JsonProperty("type") String type,
    @JsonProperty("assay") String assay,
    @JsonProperty("quality") String quality,
    @JsonProperty("source") String source,
    @JsonProperty("truseq_index") String truseqIndex,
    @JsonProperty("load_datetime") OffsetDateTime loadDatetime) {

  public static LimsResponse from(LimsRow row) {
    return new LimsResponse(
        row.sequencingRunId(),
        row.sequencingRunDate(),
        row.libraryId(),
        row.aliasLibraryId(),
        row.internalSubjectId(),
        row.externalSubjectId(),
        row.sampleId(),
        row.externalSampleId(),
        row.experimentId(),
        row.projectId(),
        row.ownerId(),
        row.workflow(),
        row.phenotype(),
        row.type(),
        row.assay(),
        row.quality(),
        row.source(),
        row.truseqIndex(),
        row.loadDatetime());
  }
}
