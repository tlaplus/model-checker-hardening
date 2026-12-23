package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.checker.ExplorationCount;
import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.corpus.CorpusEnvelope;
import io.github.tlaplus.hardening.corpus.CorpusVerdict;
import io.github.tlaplus.hardening.corpus.StageRecord;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;

/**
 * The content of a test's {@code test.yaml}: TLC's result, why the test is in the suite, and where
 * it comes from (ADR 0037 §4).
 */
@ArchRole(Role.CODEC)
@Key
final class TestDescription {
    private TestDescription() {}

    static String render(SelectedTest test, CorpusEnvelope envelope, String corpus) {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("expected", expected(SuiteSelector.verdict(envelope).orElseThrow()));
        fields.put("why", why(test));
        fields.put("coverage", test.coverage().stream().map(CoverageItem::fields).toList());
        fields.put("size", size(test.size()));
        fields.put("origin", origin(test, envelope, corpus));
        return Yaml.document(fields);
    }

    private static Map<String, Object> expected(StageRecord tlc) {
        var expected = new LinkedHashMap<String, Object>();
        expected.put("verdict", tlc.verdict().encodedName());
        tlc.metrics().ifPresent(metrics -> {
            if (tlc.verdict() == CorpusVerdict.PASS) {
                put(expected, ExplorationCount.DISTINCT_STATES, metrics.count(ExplorationCount.DISTINCT_STATES));
            }
            put(expected, ExplorationCount.TRACE_LENGTH, metrics.count(ExplorationCount.TRACE_LENGTH));
        });
        tlc.failure().ifPresent(failure -> {
            expected.put("error", failure.code().symbol());
            failure.detail().ifPresent(detail -> expected.put("message", detail));
        });
        return expected;
    }

    private static void put(Map<String, Object> fields, ExplorationCount count, OptionalLong value) {
        value.ifPresent(measured -> fields.put(count.fieldName(), measured));
    }

    private static String why(SelectedTest test) {
        var others = test.coverage().size() - 1;
        return "Smallest " + test.coverage().first().describe() + (others == 0 ? "" : "; and " + others + " more");
    }

    private static Map<String, Object> size(TestSize size) {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("nodes", size.nodes());
        fields.put("bytes", size.bytes());
        return fields;
    }

    private static Map<String, Object> origin(SelectedTest test, CorpusEnvelope envelope, String corpus) {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("corpus", corpus);
        fields.put("digest", test.size().digest());
        envelope.generation().ifPresent(metadata -> {
            metadata.generation().ifPresent(generation -> fields.put("generation", generation));
            metadata.mutation().ifPresent(mutation -> {
                fields.put("parent", mutation.parent());
                fields.put("root", test.root());
            });
        });
        return fields;
    }
}
