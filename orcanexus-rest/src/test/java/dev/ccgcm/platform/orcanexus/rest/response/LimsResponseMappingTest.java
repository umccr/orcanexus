package dev.ccgcm.platform.orcanexus.rest.response;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;
import org.junit.jupiter.api.Test;

class LimsResponseMappingTest {

  @Test
  void everyFieldComesFromTheSameNamedRowComponent() {
    var row = RecordMappingAssertions.sample(LimsRow.class);

    RecordMappingAssertions.assertMappedByName(row, LimsResponse.from(row));
  }

  @Test
  void responseExposesExactlyTheRowComponents() {
    assertThat(LimsResponse.class.getRecordComponents())
        .extracting(c -> c.getName())
        .containsExactly(
            java.util.Arrays.stream(LimsRow.class.getRecordComponents())
                .map(c -> c.getName())
                .toArray(String[]::new));
  }
}
