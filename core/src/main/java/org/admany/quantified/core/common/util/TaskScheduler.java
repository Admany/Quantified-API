package org.admany.quantified.core.common.util;

import org.admany.quantified.core.common.async.core.AsyncManager;
import org.admany.quantified.core.common.async.task.PriorityTaskType;
import org.admany.quantified.core.common.async.task.TaskMetadata;
import org.admany.quantified.api.QuantifiedAPI;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.logging.Logger;

public final class TaskScheduler {

    private static final Logger LOGGER = Logger.getLogger(TaskScheduler.class.getName());

    private static final AtomicLong totalTasksScheduled = new AtomicLong(0);
    private static final AtomicLong cpuTasksExecuted = new AtomicLong(0);

    private TaskScheduler() {}

    public enum TaskComplexity {
        SIMPLE,
        MODERATE,
        COMPLEX,
        MASSIVE
    }

    public enum TaskType {
        VECTOR_MATH,
        MATRIX_MATH,
        STATISTICAL,
        SIMULATION,
        SIGNAL_PROCESSING,
        SPATIAL_ANALYSIS,
        GENERAL
    }

    public static <T> CompletableFuture<T> submitComputeTask(
            String modId,
            String taskName,
            long taskKey,
            Supplier<T> cpuImplementation,
            long dataSizeBytes,
            int parallelUnits,
            TaskComplexity complexity,
            TaskType type,
            Duration timeout,
            boolean allowMainThreadRerouting) {
        return submitComputeTask(modId, taskName, taskKey, cpuImplementation, dataSizeBytes,
            parallelUnits, complexity, type, timeout, allowMainThreadRerouting, true);
    }

    public static <T> CompletableFuture<T> submitComputeTask(
            String modId,
            String taskName,
            long taskKey,
            Supplier<T> cpuImplementation,
            long dataSizeBytes,
            int parallelUnits,
            TaskComplexity complexity,
            TaskType type,
            Duration timeout,
            boolean allowMainThreadRerouting,
            boolean threadSafe) {

        LOGGER.fine(() -> String.format("Task '%s' scheduled for CPU (data: %d bytes, parallel: %d, complexity: %s)",
            taskName, dataSizeBytes, parallelUnits, complexity));

        recordCpuTaskScheduled();

        TaskMetadata metadata = buildMetadata(modId, taskName, dataSizeBytes, parallelUnits, type);

        if (QuantifiedAPI.isPrintDebugLogs()) {
            LOGGER.fine("[DEBUG] TaskScheduler: Routing task " + taskKey + " via AsyncManager");
        }

        return AsyncManager.submitSync(
            taskKey,
            PriorityTaskType.BUILDING,
            PriorityTaskType.BUILDING.defaultScore(),
            cpuImplementation,
            timeout,
            threadSafe,
            modId,
            metadata
        );
    }

    public static <T> CompletableFuture<T> submitComputeTask(
            String modId,
            String taskName,
            long taskKey,
            Supplier<T> cpuImplementation,
            long dataSizeBytes,
            int parallelUnits) {

        return submitComputeTask(modId, taskName, taskKey, cpuImplementation,
            dataSizeBytes, parallelUnits, TaskComplexity.MODERATE, TaskType.GENERAL, null, true);
    }

    public static <T> CompletableFuture<T> submitCpuTask(
            String modId,
            String taskName,
            long taskKey,
            Supplier<T> implementation,
            Duration timeout) {

        recordCpuTaskScheduled();

        return AsyncManager.submitSync(
            taskKey,
            PriorityTaskType.BUILDING,
            PriorityTaskType.BUILDING.defaultScore(),
            implementation,
            timeout,
            true,
            modId
        );
    }

    public static <T> CompletableFuture<T> submitSpatialAnalysisTask(
            String modId,
            String taskName,
            long taskKey,
            Supplier<T> cpuImplementation,
            long dataSizeBytes,
            int parallelUnits) {

        return submitComputeTask(modId, taskName, taskKey, cpuImplementation,
            dataSizeBytes, parallelUnits, TaskComplexity.COMPLEX, TaskType.SPATIAL_ANALYSIS, null, true);
    }

    public static <T> CompletableFuture<T> submitMassiveDataTask(
            String modId,
            String taskName,
            long taskKey,
            Supplier<T> cpuImplementation,
            long dataSizeBytes,
            int parallelUnits) {

        return submitComputeTask(modId, taskName, taskKey, cpuImplementation,
            dataSizeBytes, parallelUnits, TaskComplexity.MASSIVE, TaskType.GENERAL, null, true);
    }

    private static TaskMetadata buildMetadata(String modId,
                                              String taskName,
                                              long dataSizeBytes,
                                              int parallelUnits,
                                              TaskType type) {
        TaskMetadata.Builder builder = TaskMetadata.builder();
        double estimatedCost = Math.max(1.0, dataSizeBytes / 4096.0);
        builder.estimatedCost(estimatedCost);
        if (taskName != null && !taskName.isBlank()) {
            builder.affinityKey(taskName);
        } else {
            builder.affinityKey(modId + ":" + type.name());
        }
        int preferredBatch = Math.max(4, Math.min(64, Math.max(1, parallelUnits / 64)));
        int preferred = Math.max(1, preferredBatch);
        builder.preferredBatchSize(preferred);
        builder.maximumBatchSize(Math.max(preferred, preferred * 2));
        builder.batchable(false);
        return builder.build();
    }

    public static SchedulingStats getStats() {
        return new SchedulingStats(totalTasksScheduled.get(), cpuTasksExecuted.get());
    }

    public record SchedulingStats(
        long totalTasks,
        long cpuTasks
    ) {}

    public static void resetStats() {
        totalTasksScheduled.set(0);
        cpuTasksExecuted.set(0);
    }

    public static void recordExternalCpuTask() {
        recordCpuTasksScheduled(1L);
    }

    public static void recordExternalCpuTasks(long count) {
        recordCpuTasksScheduled(count);
    }

    private static void recordCpuTaskScheduled() {
        recordCpuTasksScheduled(1L);
    }

    private static void recordCpuTasksScheduled(long count) {
        if (count <= 0L) {
            return;
        }
        totalTasksScheduled.addAndGet(count);
        cpuTasksExecuted.addAndGet(count);
    }
}
