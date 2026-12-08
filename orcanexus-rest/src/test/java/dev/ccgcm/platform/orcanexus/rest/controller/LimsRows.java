package dev.ccgcm.platform.orcanexus.rest.controller;

import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;

/** Synthetic LIMS rows for controller tests. */
final class LimsRows {

  private LimsRows() {}

  static LimsRow withLibraryId(String libraryId) {
    return new LimsRow(
        null, null, libraryId, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null);
  }
}
