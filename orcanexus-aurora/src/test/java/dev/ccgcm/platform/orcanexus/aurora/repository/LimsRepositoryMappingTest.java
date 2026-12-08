package dev.ccgcm.platform.orcanexus.aurora.repository;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ccgcm.platform.orcanexus.domain.model.LimsRow;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Record19;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.Test;

/**
 * Catches swapped columns in the positional select-to-record mapping. The compiler checks types but
 * cannot tell two {@code String} columns apart, so every selected column gets a distinct value (its
 * own name for text) and every {@link LimsRow} component must carry the value of the column with
 * its snake-case name. No database connection is involved.
 */
class LimsRepositoryMappingTest {

  @Test
  void everyComponentComesFromTheSameNamedColumn() throws ReflectiveOperationException {
    var ctx = DSL.using(SQLDialect.POSTGRES);
    var fields = LimsRepository.selectExposed(ctx).getSelect();
    var record = ctx.newRecord(fields.toArray(Field<?>[]::new));
    var valuesByColumn = new HashMap<String, Object>();

    for (int i = 0; i < fields.size(); i++) {
      var field = fields.get(i);
      var value = sampleValue(field, i);
      set(record, field, value);
      valuesByColumn.put(field.getName(), value);
    }

    var row = LimsRepository.TO_ROW.map(asRecord19(record));

    assertComponentsMatchColumns(row, valuesByColumn);
  }

  private static void assertComponentsMatchColumns(LimsRow row, Map<String, Object> byColumn)
      throws IllegalAccessException, InvocationTargetException {
    for (var component : LimsRow.class.getRecordComponents()) {
      var column = snakeCase(component.getName());
      var value = component.getAccessor().invoke(row);

      assertThat(byColumn).as("column for component %s", component.getName()).containsKey(column);
      assertThat(value).as("component %s", component.getName()).isEqualTo(byColumn.get(column));
    }
  }

  private static Object sampleValue(Field<?> field, int index) {
    var type = field.getType();
    if (type == String.class) {
      return field.getName();
    }
    if (type == LocalDate.class) {
      return LocalDate.of(2000, 1, 1).plusDays(index);
    }
    if (type == OffsetDateTime.class) {
      return OffsetDateTime.of(2000, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC).plusDays(index);
    }
    throw new IllegalArgumentException("No sample value for " + type + " in " + field.getName());
  }

  @SuppressWarnings("unchecked")
  private static <T> void set(Record record, Field<T> field, Object value) {
    record.set(field, (T) value);
  }

  @SuppressWarnings("unchecked")
  private static <R extends Record19<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?>>
      R asRecord19(Record record) {
    return (R) record;
  }

  private static String snakeCase(String camelCase) {
    return camelCase.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
  }
}
