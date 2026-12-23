package io.github.tlaplus.hardening.workflow.suite;

import com.fasterxml.jackson.core.io.JsonStringEncoder;
import java.util.Collection;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Writes maps as YAML: a line per entry of the top map, a line per item of a list of maps in it, and
 * everything below in flow style. Numbers and strings are the only scalars. A string that YAML might
 * read as something else is quoted as in JSON, which YAML includes.
 */
final class Yaml {
    private static final Pattern PLAIN = Pattern.compile("[A-Za-z](?:[\\w./!() -]*[\\w)])?");
    private static final Pattern RESERVED = Pattern.compile("(?i)true|false|null|yes|no|on|off|y|n");

    private Yaml() {}

    static String document(Map<String, ?> fields) {
        var text = new StringBuilder();
        fields.forEach((key, value) -> {
            text.append(key).append(':');
            if (value instanceof Collection<?> items && items.stream().allMatch(Map.class::isInstance)) {
                items.forEach(item -> text.append("\n  - ").append(flow(item)));
            } else {
                text.append(' ').append(flow(value));
            }
            text.append('\n');
        });
        return text.toString();
    }

    private static String flow(Object value) {
        return switch (value) {
            case Map<?, ?> map -> map.entrySet().stream()
                    .map(entry -> entry.getKey() + ": " + flow(entry.getValue()))
                    .collect(Collectors.joining(", ", "{", "}"));
            case Collection<?> items -> items.stream().map(Yaml::flow).collect(Collectors.joining(", ", "[", "]"));
            case Number number -> number.toString();
            case String string -> scalar(string);
            default -> throw new IllegalArgumentException("not a YAML value: " + value.getClass());
        };
    }

    private static String scalar(String string) {
        return PLAIN.matcher(string).matches() && !RESERVED.matcher(string).matches()
                ? string
                : '"' + new String(JsonStringEncoder.getInstance().quoteAsString(string)) + '"';
    }
}
