package dev.ccgcm.platform.orcanexus.domain.service;

import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;
import dev.ccgcm.platform.orcanexus.domain.model.PageRequest;
import dev.ccgcm.platform.orcanexus.domain.model.PageResult;

public interface FindLimsRecordsUseCase {

  PageResult<LimsRow> getLims(PageRequest pageRequest);
}
