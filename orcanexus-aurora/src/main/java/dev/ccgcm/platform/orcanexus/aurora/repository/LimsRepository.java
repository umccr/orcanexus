package dev.ccgcm.platform.orcanexus.aurora.repository;

import dev.ccgcm.platform.orcanexus.domain.model.InvalidSortFieldException;
import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;
import dev.ccgcm.platform.orcanexus.domain.model.PageRequest;
import dev.ccgcm.platform.orcanexus.domain.model.PageResult;
import dev.ccgcm.platform.orcanexus.domain.model.SortDirection;
import dev.ccgcm.platform.orcanexus.domain.model.SortOrder;
import dev.ccgcm.platform.orcanexus.domain.port.LimsQueryPort;
import dev.ccgcm.platform.orcanexus.jooq.tables.Lims;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record19;
import org.jooq.RecordMapper;
import org.jooq.Records;
import org.jooq.SelectSelectStep;
import org.jooq.SortField;
import org.springframework.stereotype.Repository;

@Repository
public class LimsRepository implements LimsQueryPort {

  private final DSLContext dsl;

  @SuppressFBWarnings(
      value = "EI_EXPOSE_REP2",
      justification =
          "DSLContext is a framework-managed jOOQ dependency intentionally shared by the repository")
  public LimsRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  /**
   * Maps a selected row to {@link LimsRow}. The arity and every type position are checked against
   * the {@link LimsRow} constructor at compile time.
   */
  static final RecordMapper<
          Record19<
              String,
              LocalDate,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              OffsetDateTime>,
          LimsRow>
      TO_ROW = Records.mapping(LimsRow::new);

  /**
   * Selects the exposed LIMS columns. This list is the exposure contract: a table column not listed
   * here is neither returned nor sortable.
   */
  static SelectSelectStep<
          Record19<
              String,
              LocalDate,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              String,
              OffsetDateTime>>
      selectExposed(DSLContext dsl) {
    var lims = Lims.LIMS;
    return dsl.select(
        lims.SEQUENCING_RUN_ID,
        lims.SEQUENCING_RUN_DATE,
        lims.LIBRARY_ID,
        lims.ALIAS_LIBRARY_ID,
        lims.INTERNAL_SUBJECT_ID,
        lims.EXTERNAL_SUBJECT_ID,
        lims.SAMPLE_ID,
        lims.EXTERNAL_SAMPLE_ID,
        lims.EXPERIMENT_ID,
        lims.PROJECT_ID,
        lims.OWNER_ID,
        lims.WORKFLOW,
        lims.PHENOTYPE,
        lims.TYPE,
        lims.ASSAY,
        lims.QUALITY,
        lims.SOURCE,
        lims.TRUSEQ_INDEX,
        lims.LOAD_DATETIME);
  }

  @Override
  public PageResult<LimsRow> getLims(PageRequest pageRequest) {
    var table = Lims.LIMS;

    var select = selectExposed(dsl);

    var content =
        select
            .from(table)
            .orderBy(orderBy(select.getSelect(), pageRequest.sort()))
            .limit(pageRequest.size())
            .offset(pageRequest.offset())
            .fetch(TO_ROW);

    var totalElements = dsl.selectCount().from(table).fetchOne(0, Long.class);

    return new PageResult<>(
        content,
        pageRequest.page(),
        pageRequest.size(),
        totalElements == null ? 0L : totalElements);
  }

  /**
   * Translates the requested sort orders into jOOQ sort fields.
   *
   * <p>The names of the selected (exposed) fields are the whitelist: a requested field must match
   * one exactly, otherwise {@link InvalidSortFieldException} is thrown before any SQL is built. A
   * table column that is not selected cannot be sorted on, so its values cannot leak through the
   * order. When a field is requested more than once, the first request wins. The first selected
   * field ascending is appended as a tiebreaker unless it is already part of the ordering, which
   * also keeps the default ordering when no sort is requested and makes paging deterministic.
   */
  static List<SortField<?>> orderBy(List<? extends Field<?>> fields, List<SortOrder> sort) {
    var orderBy = new ArrayList<SortField<?>>();
    var used = new HashSet<String>();

    for (var order : sort) {
      var field = findField(fields, order.field());

      if (used.add(field.getName())) {
        orderBy.add(order.direction() == SortDirection.DESC ? field.desc() : field.asc());
      }
    }

    var tiebreaker = fields.get(0);
    if (used.add(tiebreaker.getName())) {
      orderBy.add(tiebreaker.asc());
    }

    return orderBy;
  }

  private static Field<?> findField(List<? extends Field<?>> fields, String name) {
    for (var field : fields) {
      if (field.getName().equals(name)) {
        return field;
      }
    }

    throw new InvalidSortFieldException(name);
  }
}
