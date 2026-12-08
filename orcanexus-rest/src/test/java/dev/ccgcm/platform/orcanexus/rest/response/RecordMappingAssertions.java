package dev.ccgcm.platform.orcanexus.rest.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Catches swapped arguments in a positional record-to-record mapping. The compiler cannot tell two
 * {@code String} components apart, so the source gets a distinct value per component (its own
 * snake-case name for text) and every target component must carry the value of the source component
 * with the same name.
 */
final class RecordMappingAssertions {

  private RecordMappingAssertions() {}

  /** Builds a record whose text components hold their own snake-case name. */
  static <T extends Record> T sample(Class<T> type) {
    var components = type.getRecordComponents();
    var types = Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new);
    var values = new Object[components.length];
    for (int i = 0; i < components.length; i++) {
      values[i] = sampleValue(components[i], i);
    }
    try {
      return type.getDeclaredConstructor(types).newInstance(values);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Cannot build a sample " + type.getSimpleName(), e);
    }
  }

  /** Asserts each target component equals the same-named source component, text by its name. */
  static void assertMappedByName(Record source, Record target) {
    var sourceValues = valuesByName(source);
    for (var component : target.getClass().getRecordComponents()) {
      var name = component.getName();
      var value = read(target, component);
      assertThat(sourceValues).as("source component %s", name).containsKey(name);
      assertThat(value).as("component %s", name).isEqualTo(sourceValues.get(name));
      if (value instanceof String text) {
        assertThat(text).as("component %s", name).isEqualTo(snakeCase(name));
      }
    }
  }

  static String snakeCase(String camelCase) {
    return camelCase.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
  }

  private static Object sampleValue(RecordComponent component, int index) {
    var type = component.getType();
    if (type == String.class) {
      return snakeCase(component.getName());
    }
    if (type == LocalDate.class) {
      return LocalDate.of(2000, 1, 1).plusDays(index);
    }
    if (type == OffsetDateTime.class) {
      return OffsetDateTime.of(2000, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC).plusDays(index);
    }
    throw new IllegalArgumentException(
        "No sample value for " + type.getName() + " in component " + component.getName());
  }

  private static Map<String, Object> valuesByName(Record source) {
    var values = new HashMap<String, Object>();
    for (var component : source.getClass().getRecordComponents()) {
      values.put(component.getName(), read(source, component));
    }
    return values;
  }

  private static Object read(Record record, RecordComponent component) {
    try {
      return component.getAccessor().invoke(record);
    } catch (IllegalAccessException | InvocationTargetException e) {
      throw new IllegalStateException("Cannot read component " + component.getName(), e);
    }
  }
}
