package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.checker.CheckerFailure;
import io.github.tlaplus.hardening.checker.CheckerFailureCode;
import io.github.tlaplus.hardening.checker.ExplorationPhase;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An error of TLC without what varies between modules (ADR 0037 §2).
 *
 * @param code TLC's failure code
 * @param message TLC's message with {@code N} for every number and {@code x} for every generated
 *     name; empty if TLC gave none
 * @param phase how far TLC got
 */
record ErrorKind(CheckerFailureCode code, String message, ExplorationPhase phase) {
    /** Names the generators number, such as {@code var0} and {@code Op12}, and the step counter. */
    private static final Pattern GENERATED_NAME = Pattern.compile("\\b(?:step|[A-Za-z]+\\d+)\\b");

    private static final Pattern NUMBER = Pattern.compile("-?\\d+");
    private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[\\s.:…]+$");

    ErrorKind {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(phase, "phase");
    }

    static ErrorKind of(CheckerFailure failure, ExplorationPhase phase) {
        var message = GENERATED_NAME.matcher(failure.detail().orElse("")).replaceAll("x");
        message = NUMBER.matcher(message).replaceAll("N");
        return new ErrorKind(failure.code(), TRAILING_PUNCTUATION.matcher(message).replaceAll(""), phase);
    }

    /** Names the error in a sentence. */
    String describe() {
        var what = message.isEmpty() ? "an error of kind " + code.symbol() : '"' + message + '"';
        return what + (phase == ExplorationPhase.INIT ? " before the first step" : " after the initial states");
    }
}
