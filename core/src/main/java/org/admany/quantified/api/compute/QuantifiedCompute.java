package org.admany.quantified.api.compute;

import org.admany.quantified.core.common.util.TaskScheduler;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class QuantifiedCompute {

    private QuantifiedCompute() {
    }

    public enum Complexity {
        SIMPLE,
        MODERATE,
        COMPLEX,
        MASSIVE
    }

    public enum WorkloadKind {
        GENERAL,
        VECTOR_MATH,
        MATRIX_MATH,
        STATISTICAL,
        SIMULATION,
        SIGNAL_PROCESSING,
        SPATIAL_ANALYSIS
    }

    public static <T> Builder<T> builder(String modId, String taskName, long taskKey) {
        return new Builder<>(modId, taskName, taskKey);
    }

    public static final class Builder<T> {
        private final String modId;
        private final String taskName;
        private final long taskKey;
        private Supplier<T> cpuFallback;
        private long dataSizeBytes = 4 * 1024L;
        private int parallelUnits = 256;
        private Complexity complexity = Complexity.MODERATE;
        private WorkloadKind kind = WorkloadKind.GENERAL;
        private Duration timeout;
        private boolean threadSafe = true;
        private boolean allowMainThreadRerouting = true;

        private Builder(String modId, String taskName, long taskKey) {
            this.modId = Objects.requireNonNull(modId, "modId");
            this.taskName = Objects.requireNonNull(taskName, "taskName");
            this.taskKey = taskKey;
        }

        public Builder<T> cpuFallback(Supplier<T> cpuFallback) {
            this.cpuFallback = Objects.requireNonNull(cpuFallback, "cpuFallback");
            return this;
        }

        public Builder<T> dataSizeBytes(long dataSizeBytes) {
            if (dataSizeBytes > 0L) {
                this.dataSizeBytes = dataSizeBytes;
            }
            return this;
        }

        public Builder<T> parallelUnits(int parallelUnits) {
            if (parallelUnits > 0) {
                this.parallelUnits = parallelUnits;
            }
            return this;
        }

        public Builder<T> complexity(Complexity complexity) {
            this.complexity = Objects.requireNonNull(complexity, "complexity");
            return this;
        }

        public Builder<T> kind(WorkloadKind kind) {
            this.kind = Objects.requireNonNull(kind, "kind");
            return this;
        }

        public Builder<T> timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder<T> threadSafe() {
            return threadSafe(true);
        }

        public Builder<T> notThreadSafe() {
            return threadSafe(false);
        }

        public Builder<T> threadSafe(boolean threadSafe) {
            this.threadSafe = threadSafe;
            return this;
        }

        public Builder<T> allowMainThreadRerouting(boolean allowMainThreadRerouting) {
            this.allowMainThreadRerouting = allowMainThreadRerouting;
            return this;
        }

        public CompletableFuture<T> submit() {
            validate();
            return TaskScheduler.submitComputeTask(
                modId,
                taskName,
                taskKey,
                cpuFallback,
                dataSizeBytes,
                parallelUnits,
                mapSchedulerComplexity(complexity),
                mapSchedulerKind(kind),
                timeout,
                allowMainThreadRerouting,
                threadSafe
            );
        }

        private void validate() {
            Objects.requireNonNull(cpuFallback, "cpuFallback");
        }
    }

    private static TaskScheduler.TaskComplexity mapSchedulerComplexity(Complexity complexity) {
        return switch (complexity) {
            case SIMPLE -> TaskScheduler.TaskComplexity.SIMPLE;
            case MODERATE -> TaskScheduler.TaskComplexity.MODERATE;
            case COMPLEX -> TaskScheduler.TaskComplexity.COMPLEX;
            case MASSIVE -> TaskScheduler.TaskComplexity.MASSIVE;
        };
    }

    private static TaskScheduler.TaskType mapSchedulerKind(WorkloadKind kind) {
        return switch (kind) {
            case GENERAL -> TaskScheduler.TaskType.GENERAL;
            case VECTOR_MATH -> TaskScheduler.TaskType.VECTOR_MATH;
            case MATRIX_MATH -> TaskScheduler.TaskType.MATRIX_MATH;
            case STATISTICAL -> TaskScheduler.TaskType.STATISTICAL;
            case SIMULATION -> TaskScheduler.TaskType.SIMULATION;
            case SIGNAL_PROCESSING -> TaskScheduler.TaskType.SIGNAL_PROCESSING;
            case SPATIAL_ANALYSIS -> TaskScheduler.TaskType.SPATIAL_ANALYSIS;
        };
    }

}
