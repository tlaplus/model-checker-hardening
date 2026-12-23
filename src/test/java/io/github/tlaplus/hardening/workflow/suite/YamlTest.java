package io.github.tlaplus.hardening.workflow.suite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class YamlTest {
    @Test
    void writesAListOfMapsAsLinesAndTheRestInFlowStyle() {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("count", 3);
        fields.put("pair", List.of("A", "B"));
        fields.put("items", List.of(Map.of("a", 1L), Map.of("b", List.of("C"))));

        assertEquals("""
                count: 3
                pair: [A, B]
                items:
                  - {a: 1}
                  - {b: [C]}
                """, Yaml.document(fields));
    }

    @Test
    void quotesWhatYamlWouldReadDifferently() {
        assertEquals("Apalache!ApaFoldSeqLeft", scalar("Apalache!ApaFoldSeqLeft"));
        assertEquals("Attempted to apply f (twice)", scalar("Attempted to apply f (twice)"));
        for (var text : List.of("", "1", "12e5", "true", "NO", "~", "- a", "a: b", "a #b", "a, b", "{a}", " a", "a ")) {
            assertEquals('"' + text + '"', scalar(text));
        }
        assertEquals("\"S \\\\cup \\\"T\\\"\"", scalar("S \\cup \"T\""));
        assertThrows(IllegalArgumentException.class, () -> scalar(new Object()));
    }

    private static String scalar(Object value) {
        return Yaml.document(Map.of("k", value)).strip().substring("k: ".length());
    }
}
