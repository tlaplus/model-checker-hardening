package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.corpus.CheckerSet;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.ShallowPattern;
import io.github.tlaplus.hardening.gen.ExpressionCategory;
import io.github.tlaplus.hardening.corpus.Technique;
import io.github.tlaplus.hardening.gen.InputKind;
import io.github.tlaplus.hardening.gen.IntegerLiteralMode;
import io.github.tlaplus.hardening.gen.engine.CustomExpressionKind;
import io.github.tlaplus.hardening.gen.engine.ExpressionKind;
import io.github.tlaplus.hardening.gen.library.LibraryLinkage;
import io.github.tlaplus.hardening.gen.library.ModuleLink;
import io.github.tlaplus.hardening.gen.library.OperatorId;
import io.github.tlaplus.hardening.mutation.MutationOperator;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.tomlj.TomlArray;
import org.tomlj.TomlTable;

/**
 * How the value of one configuration key is read from TOML and written back as TOML syntax.
 *
 * <p>A key declares its type once, in {@link ConfigSchema}, and reading and rendering both follow
 * from that declaration. Supporting a new kind of value is a new constant here.
 */
record ConfigValueType<T>(Reader<T> reader, Function<T, String> format) {
    /** Reads one value, naming it by its full document path in any diagnostic. */
    @FunctionalInterface
    interface Reader<T> {
        T read(TomlTable table, String path, String key) throws ConfigException;
    }

    private static final String MODULE = "module";
    private static final String OPERATORS = "operators";
    private static final String LINK = "link";
    private static final String TLC_MODULE = "tlc_module";
    private static final String CLASSPATH = "classpath";

    private static final Map<String, ExpressionKind> KINDS_BY_CONFIG_NAME =
            ExpressionKind.all().stream()
                    .collect(Collectors.toUnmodifiableMap(
                            ExpressionKind::configName, kind -> kind));

    static final ConfigValueType<Integer> INTEGER =
            new ConfigValueType<>(ConfigValueType::readInt, String::valueOf);

    static final ConfigValueType<Long> LONG =
            new ConfigValueType<>(ConfigValueType::readLong, String::valueOf);

    static final ConfigValueType<IntegerLiteralMode> INTEGER_LITERAL_MODE =
            name(IntegerLiteralMode.class, IntegerLiteralMode::configName, "integer literal mode");

    static final ConfigValueType<Double> NUMBER =
            new ConfigValueType<>(ConfigValueType::readDouble, Object::toString);

    static final ConfigValueType<Boolean> BOOLEAN =
            new ConfigValueType<>(ConfigValueType::readBoolean, String::valueOf);

    static final ConfigValueType<Set<ExpressionCategory>> CATEGORIES =
            names(ExpressionCategory.class, ExpressionCategory::configName, "expression category");

    static final ConfigValueType<Set<ShallowPattern>> SHALLOW_PATTERNS =
            names(ShallowPattern.class, ShallowPattern::configName, "shallow pattern");

    static final ConfigValueType<Map<MutationOperator, Integer>> OPERATOR_WEIGHTS =
            weights(MutationOperator.class, MutationOperator::encodedName, "mutation operator", MutationOperator::isByteEdit);

    static final ConfigValueType<Map<ExpressionKind, Integer>> WEIGHTS = new ConfigValueType<>(
            ConfigValueType::readWeights, ConfigValueType::formatWeights);

    static final ConfigValueType<CheckerSet> CHECKERS = checkers();

    /** The example a configuration without a rule module shows, commented out. */
    static final RuleLibraryConfig.RuleModule EXAMPLE_RULES =
            new RuleLibraryConfig.RuleModule("Rewrites", List.of(Path.of("../libraries/rewrites")));

    /** The example a configuration without a temporal rule module shows, commented out. */
    static final RuleLibraryConfig.RuleModule EXAMPLE_TEMPORAL_RULES =
            new RuleLibraryConfig.RuleModule("TemporalRewrites", List.of(Path.of("../libraries/rewrites")));

    /** Returns the type of an optional rule module, which a configuration without it shows as {@code example}. */
    static ConfigValueType<Optional<RuleLibraryConfig.RuleModule>> ruleModule(RuleLibraryConfig.RuleModule example) {
        Objects.requireNonNull(example, "example");
        return new ConfigValueType<>(ConfigValueType::readRuleModule, rules -> formatRuleModule(rules.orElse(example)));
    }

    /** The example a configuration without a base corpus shows, commented out. */
    static final Path EXAMPLE_BASE_CORPUS = Path.of("../corpus-conf");

    /** A nonempty string. */
    static final ConfigValueType<String> STRING = new ConfigValueType<>(
            (table, path, key) -> {
                if (!table.isString(key) || table.getString(key).isBlank()) {
                    throw new ConfigException("expected '" + path + "' to be a nonempty string");
                }
                return table.getString(key);
            },
            ConfigValueType::quote);

    static final ConfigValueType<Path> PATH = new ConfigValueType<>(
            (table, path, key) -> Path.of(STRING.reader().read(table, path, key)), value -> quote(value.toString()));

    /** An array of nonempty strings, in order. */
    static final ConfigValueType<List<String>> STRINGS = new ConfigValueType<>(
            (table, path, key) -> strings(array(table, path, key), path), ConfigValueType::formatList);

    static final ConfigValueType<GenericCompatibility> GENERIC_COMPATIBILITY =
            name(GenericCompatibility.class, GenericCompatibility::configName, "compatibility");

    static final ConfigValueType<GenericParallelism> GENERIC_PARALLELISM =
            name(GenericParallelism.class, GenericParallelism::configName, "parallelism");

    static final ConfigValueType<GenericErrors> GENERIC_ERRORS =
            name(GenericErrors.class, GenericErrors::configName, "errors mode");

    static final ConfigValueType<Optional<Path>> OPTIONAL_PATH = optionalPath(EXAMPLE_BASE_CORPUS);

    /** Returns the type of an optional path, which a configuration without it shows as {@code example}. */
    static ConfigValueType<Optional<Path>> optionalPath(Path example) {
        return optional(PATH, example);
    }

    /**
     * Returns the type of an optional value of {@code type}, which a configuration without it shows
     * as {@code example}.
     */
    static <T> ConfigValueType<Optional<T>> optional(ConfigValueType<T> type, T example) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(example, "example");
        return new ConfigValueType<>(
                (table, path, key) -> Optional.of(type.reader().read(table, path, key)),
                value -> type.format().apply(value.orElse(example)));
    }

    static final ConfigValueType<Map<String, Integer>> RULE_WEIGHTS = new ConfigValueType<>(
            ConfigValueType::readRuleWeights,
            weights -> weights.isEmpty() ? "{}" : new TreeMap<>(weights).entrySet().stream()
                    .map(entry -> entry.getKey() + " = " + entry.getValue())
                    .collect(Collectors.joining(", ", "{ ", " }")));

    static final ConfigValueType<Technique> TECHNIQUE = name(Technique.class, Technique::encodedName, "technique");

    static final ConfigValueType<InputKind> INPUT_KIND = new ConfigValueType<>(
            ConfigValueType::readInputKind, kind -> quote(kind.encodedName()));

    static final ConfigValueType<List<Path>> PATHS = new ConfigValueType<>(
            (table, path, key) -> strings(array(table, path, key), path).stream()
                    .map(Path::of).toList(),
            paths -> formatList(paths.stream().map(Path::toString).toList()));

    static final ConfigValueType<List<OperatorLibraryConfig.Module>> MODULES = new ConfigValueType<>(
            ConfigValueType::readModules,
            modules -> modules.stream()
                    .map(ConfigValueType::formatModule)
                    .collect(Collectors.joining(", ", "[", "]")));

    /** Reads one TOML integer and narrows it only when it fits in a Java {@code int}. */
    private static int readInt(TomlTable table, String path, String key) throws ConfigException {
        try {
            return Math.toIntExact(readLong(table, path, key));
        } catch (ArithmeticException exception) {
            throw new ConfigException(
                    "'" + path + "' is outside the supported integer range", exception);
        }
    }

    /** Reads one TOML integer, which TOML bounds to a signed 64-bit value. */
    private static long readLong(TomlTable table, String path, String key) throws ConfigException {
        var literalKey = List.of(key);
        if (!table.isLong(literalKey)) {
            throw new ConfigException("expected '" + path + "' to be an integer");
        }
        return table.getLong(literalKey);
    }

    /** Reads a number, accepting an integer where a fractional value is allowed. */
    private static double readDouble(TomlTable table, String path, String key)
            throws ConfigException {
        if (table.isDouble(key)) {
            return table.getDouble(key);
        }
        if (table.isLong(key)) {
            return table.getLong(key);
        }
        throw new ConfigException("expected '" + path + "' to be a number");
    }

    private static boolean readBoolean(TomlTable table, String path, String key) throws ConfigException {
        if (!table.isBoolean(key)) {
            throw new ConfigException("expected '" + path + "' to be a boolean");
        }
        return table.getBoolean(key);
    }

    /** Reads one TOML array, naming it by its document path in any diagnostic. */
    private static TomlArray array(TomlTable table, String path, String key) throws ConfigException {
        if (!table.isArray(key)) {
            throw new ConfigException("expected '" + path + "' to be an array");
        }
        return table.getArray(key);
    }

    /** Reads the elements of an array as nonempty strings. */
    private static List<String> strings(TomlArray array, String path) throws ConfigException {
        var result = new ArrayList<String>(array.size());
        for (var index = 0; index < array.size(); index++) {
            if (!(array.get(index) instanceof String text) || text.isBlank()) {
                throw new ConfigException(
                        "expected '" + path + "[" + index + "]' to be a nonempty string");
            }
            result.add(text);
        }
        return result;
    }

    /** Reads the ordered module selections, each an inline table of a name and its operators. */
    private static Optional<RuleLibraryConfig.RuleModule> readRuleModule(TomlTable table, String path, String key)
            throws ConfigException {
        if (!(table.get(List.of(key)) instanceof TomlTable rules)
                || !Set.of(MODULE, CLASSPATH).equals(rules.keySet()) || !rules.isString(MODULE)) {
            throw new ConfigException("expected '" + path + "' to contain module (string) and classpath (array)");
        }
        return Optional.of(new RuleLibraryConfig.RuleModule(rules.getString(MODULE),
                strings(array(rules, path + "." + CLASSPATH, CLASSPATH), path).stream().map(Path::of).toList()));
    }

    private static String formatRuleModule(RuleLibraryConfig.RuleModule rules) {
        return "{ module = " + quote(rules.module()) + ", classpath = "
                + formatList(rules.classpath().stream().map(Path::toString).toList()) + " }";
    }

    /** Reads rule weights keyed by rule name; which names exist is known only once the rules are loaded. */
    private static Map<String, Integer> readRuleWeights(TomlTable table, String path, String key)
            throws ConfigException {
        if (!table.isTable(key)) {
            throw new ConfigException("expected '" + path + "' to be a table");
        }
        var entries = table.getTable(key);
        var weights = new TreeMap<String, Integer>();
        for (var name : entries.keySet()) {
            weights.put(name, readInt(entries, path + "." + name, name));
        }
        return Collections.unmodifiableMap(weights);
    }

    private static List<OperatorLibraryConfig.Module> readModules(
            TomlTable table, String path, String key) throws ConfigException {
        var array = array(table, path, key);
        var result = new ArrayList<OperatorLibraryConfig.Module>(array.size());
        for (var index = 0; index < array.size(); index++) {
            var location = path + "[" + index + "]";
            if (!(array.get(index) instanceof TomlTable module)
                    || !module.keySet().containsAll(Set.of(MODULE, OPERATORS))
                    || !Set.of(MODULE, OPERATORS, LINK, TLC_MODULE).containsAll(module.keySet())
                    || !module.isString(MODULE)) {
                throw new ConfigException("expected '" + location + "' to contain module (string), "
                        + "operators (array) and optionally link (string) and tlc_module (string)");
            }
            var name = module.getString(MODULE);
            result.add(new OperatorLibraryConfig.Module(name,
                    strings(array(module, location + "." + OPERATORS, OPERATORS), location),
                    readLink(module, name, location)));
        }
        return List.copyOf(result);
    }

    /** Reads the linkage and, exactly for a linkage that names one, the separate TLC module. */
    private static ModuleLink readLink(TomlTable module, String name, String path) throws ConfigException {
        var linkage = readLinkage(module, path + "." + LINK);
        var tlcModulePath = path + "." + TLC_MODULE;
        if (linkage.namesTlcModule() != module.contains(TLC_MODULE)) {
            throw new ConfigException("'" + tlcModulePath + "' is required with, and only with, link = "
                    + Arrays.stream(LibraryLinkage.values()).filter(LibraryLinkage::namesTlcModule)
                            .map(value -> quote(value.encodedName())).collect(Collectors.joining(" or ")));
        }
        if (!linkage.namesTlcModule()) return ModuleLink.of(name, linkage);
        if (!module.isString(TLC_MODULE)) throw new ConfigException("expected '" + tlcModulePath + "' to be a string");
        return new ModuleLink(linkage, module.getString(TLC_MODULE));
    }

    private static LibraryLinkage readLinkage(TomlTable module, String path) throws ConfigException {
        if (!module.contains(LINK)) return LibraryLinkage.INLINE;
        if (!module.isString(LINK)) throw new ConfigException("expected '" + path + "' to be a string");
        var name = module.getString(LINK);
        return LibraryLinkage.fromEncodedName(name).orElseThrow(() -> new ConfigException(
                "unknown linkage '" + name + "' in '" + path + "'; expected one of "
                        + Arrays.stream(LibraryLinkage.values()).map(LibraryLinkage::encodedName)
                                .collect(Collectors.joining(", "))));
    }

    /** Omits the default linkage, so inline-only configurations render as before. */
    private static String formatModule(OperatorLibraryConfig.Module module) {
        var text = new StringBuilder("{ ").append(MODULE).append(" = ").append(quote(module.module()))
                .append(", ").append(OPERATORS).append(" = ").append(formatList(module.operators()));
        if (module.linkage() != LibraryLinkage.INLINE) {
            text.append(", ").append(LINK).append(" = ").append(quote(module.linkage().encodedName()));
        }
        if (module.linkage().namesTlcModule()) {
            text.append(", ").append(TLC_MODULE).append(" = ").append(quote(module.link().sourceModule()));
        }
        return text.append(" }").toString();
    }

    /**
     * Reads a table of form names to slot counts. An absent form keeps the default weight, so
     * only the forms a corpus actually biases need to appear.
     */
    private static Map<ExpressionKind, Integer> readWeights(
            TomlTable table, String path, String key) throws ConfigException {
        if (!table.isTable(key)) {
            throw new ConfigException("expected '" + path + "' to be a table");
        }

        var weights = new HashMap<ExpressionKind, Integer>();
        var entries = table.getTable(key);
        for (var name : entries.keySet()) {
            var kind = KINDS_BY_CONFIG_NAME.get(name);
            if (kind == null && name.contains("!")) {
                kind = new CustomExpressionKind(OperatorId.parse(name));
            }
            if (kind == null) {
                throw new ConfigException(
                        "unknown expression kind '" + name + "' in '" + path + "'");
            }
            weights.put(kind, readInt(entries, path + "." + name, name));
        }
        return Map.copyOf(weights);
    }

    /**
     * Renders the weights in the order {@code IrGenerationConfig} normalizes them into: catalog
     * order, then custom operators. A custom name is not a bare TOML key, so it is quoted.
     */
    private static String formatWeights(Map<ExpressionKind, Integer> weights) {
        if (weights.isEmpty()) {
            return "{}";
        }
        return weights.entrySet().stream()
                .map(entry -> (entry.getKey() instanceof CustomExpressionKind
                                ? quote(entry.getKey().configName())
                                : entry.getKey().configName())
                        + " = " + entry.getValue())
                .collect(Collectors.joining(", ", "{ ", " }"));
    }

    /** Reads the kind of input a run generates, by the same name the corpus stores. */
    private static InputKind readInputKind(TomlTable table, String path, String key)
            throws ConfigException {
        if (!table.isString(key)) {
            throw new ConfigException("expected '" + path + "' to be a string");
        }
        var name = table.getString(key);
        return InputKind.fromEncodedName(name)
                .filter(kind -> !kind.derived())
                .orElseThrow(() -> new ConfigException(
                        "unknown input kind '"
                                + name
                                + "' in '"
                                + path
                                + "'; expected one of "
                                + Arrays.stream(InputKind.values())
                                        .filter(kind -> !kind.derived())
                                        .map(InputKind::encodedName)
                                        .collect(Collectors.joining(", "))));
    }

    /**
     * Returns the type of a checker set written as an array of checker names, such as {@code
     * ["tlc"]}, rendered in stage order.
     */
    private static ConfigValueType<CheckerSet> checkers() {
        var byName = CorpusStage.checkerBranches().stream()
                .collect(Collectors.toUnmodifiableMap(CorpusStage::metadataName, stage -> stage));
        return new ConfigValueType<>(
                (table, path, key) -> {
                    var stages = new ArrayList<CorpusStage>();
                    for (var text : strings(array(table, path, key), path)) {
                        var stage = constant(byName, text, path, "checker");
                        if (stages.contains(stage)) {
                            throw new ConfigException("checker '" + text + "' is listed twice in '" + path + "'");
                        }
                        stages.add(stage);
                    }
                    if (stages.isEmpty()) {
                        throw new ConfigException("expected '" + path + "' to name at least one checker");
                    }
                    return new CheckerSet(stages);
                },
                checkers -> formatList(checkers.stages().stream().map(CorpusStage::metadataName).toList()));
    }

    /** Returns the type of one enum constant written as its name. */
    private static <E extends Enum<E>> ConfigValueType<E> name(
            Class<E> type, Function<E, String> name, String description) {
        var byName = byName(type, name);
        return new ConfigValueType<>(
                (table, path, key) -> {
                    if (!table.isString(key)) {
                        throw new ConfigException("expected '" + path + "' to be a string");
                    }
                    return constant(byName, table.getString(key), path, description);
                },
                constant -> quote(name.apply(constant)));
    }

    /**
     * Returns the type of a set of enum constants written as an array of their names, rendered in
     * declaration order.
     */
    private static <E extends Enum<E>> ConfigValueType<Set<E>> names(
            Class<E> type, Function<E, String> name, String description) {
        var byName = byName(type, name);
        return new ConfigValueType<>(
                (table, path, key) -> {
                    var values = EnumSet.noneOf(type);
                    for (var text : strings(array(table, path, key), path)) {
                        values.add(constant(byName, text, path, description));
                    }
                    return Collections.unmodifiableSet(values);
                },
                values -> formatList(EnumSet.allOf(type).stream()
                        .filter(values::contains)
                        .map(name)
                        .toList()));
    }

    /**
     * Returns the type of a table of enum constant names to integer weights,
     * rendered in declaration order with every constant present. A constant the table omits is
     * absent from the map; the record the map belongs to decides what that means.
     */
    private static <E extends Enum<E>> ConfigValueType<Map<E, Integer>> weights(
            Class<E> type, Function<E, String> name, String description, Predicate<E> weighed) {
        var byName = byName(type, name, weighed);
        return new ConfigValueType<>(
                (table, path, key) -> {
                    if (!table.isTable(key)) {
                        throw new ConfigException("expected '" + path + "' to be a table");
                    }
                    var entries = table.getTable(key);
                    var weights = new EnumMap<E, Integer>(type);
                    for (var text : entries.keySet()) {
                        weights.put(
                                constant(byName, text, path, description),
                                readInt(entries, path + "." + text, text));
                    }
                    return Collections.unmodifiableMap(weights);
                },
                weights -> EnumSet.allOf(type).stream()
                        .filter(weighed)
                        .map(constant -> name.apply(constant) + " = " + weights.getOrDefault(constant, 0))
                        .collect(Collectors.joining(", ", "{ ", " }")));
    }

    private static <E extends Enum<E>> Map<String, E> byName(Class<E> type, Function<E, String> name) {
        return byName(type, name, constant -> true);
    }

    private static <E extends Enum<E>> Map<String, E> byName(
            Class<E> type, Function<E, String> name, Predicate<E> selected) {
        return EnumSet.allOf(type).stream().filter(selected)
                .collect(Collectors.toUnmodifiableMap(name, constant -> constant));
    }

    private static <E> E constant(Map<String, E> byName, String text, String path, String description)
            throws ConfigException {
        var constant = byName.get(text);
        if (constant == null) {
            throw new ConfigException("unknown " + description + " '" + text + "' in '" + path + "'");
        }
        return constant;
    }

    private static String formatList(List<String> values) {
        return values.stream().map(ConfigValueType::quote)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    /**
     * Renders one TOML basic string. Every value written back is an identifier, an encoded name or
     * a path, so escaping the two characters a basic string reserves is enough.
     */
    private static String quote(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
