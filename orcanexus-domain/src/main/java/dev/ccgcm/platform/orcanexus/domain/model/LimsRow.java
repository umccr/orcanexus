package dev.ccgcm.platform.orcanexus.domain.model;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * One LIMS row as exposed by the API. The components are the exposed columns, in the warehouse
 * table's column order; a column not listed here is not exposed.
 */
public record LimsRow(
    String sequencingRunId,
    LocalDate sequencingRunDate,
    String libraryId,
    String aliasLibraryId,
    String internalSubjectId,
    String externalSubjectId,
    String sampleId,
    String externalSampleId,
    String experimentId,
    String projectId,
    String ownerId,
    String workflow,
    String phenotype,
    String type,
    String assay,
    String quality,
    String source,
    String truseqIndex,
    OffsetDateTime loadDatetime) {}
