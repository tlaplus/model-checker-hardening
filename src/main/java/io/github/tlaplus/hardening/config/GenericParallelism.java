package io.github.tlaplus.hardening.config;

/** Whether stage workers count concurrent processes or threads within each invocation. */
public enum GenericParallelism {
    PROCESSES("processes") {
        @Override public int invocations(int workers, int maximumCpus) { return workers; }
        @Override public int permits(int workers) { return 1; }
    },
    THREADS("threads") {
        @Override public int invocations(int workers, int maximumCpus) { return maximumCpus / workers; }
        @Override public int permits(int workers) { return workers; }
    };

    private final String configName;
    GenericParallelism(String configName) { this.configName = configName; }
    public String configName() { return configName; }
    public abstract int invocations(int workers, int maximumCpus);
    public abstract int permits(int workers);
}
