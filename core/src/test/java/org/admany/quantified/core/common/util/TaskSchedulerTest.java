package org.admany.quantified.core.common.util;

import org.admany.quantified.core.common.async.core.AsyncManager;
import org.admany.quantified.core.common.async.core.AsyncManagerBootstrap;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@Execution(ExecutionMode.SAME_THREAD)
class TaskSchedulerTest {

    private static final String TEST_MOD_ID = "test_mod";
    private static final String TEST_TASK_NAME = "test_task";
    private static final AtomicLong NEXT_TASK_KEY = new AtomicLong(0x1_0000L);
    private long taskKey;

    private static ScheduledExecutorService testExecutor;

    @BeforeAll
    static void setUpAll() {
        testExecutor = Executors.newScheduledThreadPool(2);
        AsyncManagerBootstrap bootstrap = AsyncManagerBootstrap.defaults(Runtime.getRuntime().availableProcessors());
        AsyncManager.initialise(bootstrap, testExecutor);
    }

    @AfterAll
    static void tearDownAll() {
        AsyncManager.shutdown();
        if (testExecutor != null) {
            testExecutor.shutdownNow();
        }
    }

    @BeforeEach
    void setUp() {
        taskKey = NEXT_TASK_KEY.getAndIncrement();
        TaskScheduler.resetStats();
    }

    @AfterEach
    void tearDown() {
        TaskScheduler.resetStats();
    }

    @Test
    void testSubmitCpuOnlyTask() throws ExecutionException, InterruptedException {
        Supplier<String> cpuTask = () -> "CPU result";

        CompletableFuture<String> future = TaskScheduler.submitCpuTask(
            TEST_MOD_ID, TEST_TASK_NAME, taskKey, cpuTask, Duration.ofSeconds(30));

        assertThat(future).isNotNull();
        assertThat(future.get()).isEqualTo("CPU result");

        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.totalTasks()).isEqualTo(1);
        assertThat(stats.cpuTasks()).isEqualTo(1);
    }

    @Test
    void testSubmitComputeTask() throws ExecutionException, InterruptedException {
        Supplier<String> cpuTask = () -> "CPU result";

        CompletableFuture<String> future = TaskScheduler.submitComputeTask(
            TEST_MOD_ID, TEST_TASK_NAME, taskKey,
            cpuTask,
            1024L, 100, TaskScheduler.TaskComplexity.MODERATE, TaskScheduler.TaskType.GENERAL, null, true);

        assertThat(future).isNotNull();
        assertThat(future.get()).isEqualTo("CPU result");

        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.totalTasks()).isEqualTo(1);
        assertThat(stats.cpuTasks()).isEqualTo(1);
    }

    @Test
    void testSubmitComputeTaskLargeDataSize() throws ExecutionException, InterruptedException {
        Supplier<String> cpuTask = () -> "CPU result";

        CompletableFuture<String> future = TaskScheduler.submitComputeTask(
            TEST_MOD_ID, TEST_TASK_NAME, taskKey,
            cpuTask,
            1024L * 1024L * 200,
            10000, TaskScheduler.TaskComplexity.COMPLEX, TaskScheduler.TaskType.VECTOR_MATH, null, true);

        assertThat(future.get()).isEqualTo("CPU result");

        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.totalTasks()).isEqualTo(1);
        assertThat(stats.cpuTasks()).isEqualTo(1);
    }

    @Test
    void testSubmitSpatialAnalysisTask() throws ExecutionException, InterruptedException {
        Supplier<String> cpuTask = () -> "CPU result";

        CompletableFuture<String> future = TaskScheduler.submitSpatialAnalysisTask(
            TEST_MOD_ID, TEST_TASK_NAME, taskKey,
            cpuTask,
            1024L * 1024L * 50,
            5000);

        assertThat(future.get()).isEqualTo("CPU result");

        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.totalTasks()).isEqualTo(1);
        assertThat(stats.cpuTasks()).isEqualTo(1);
    }

    @Test
    void testSubmitMassiveDataTask() throws ExecutionException, InterruptedException {
        Supplier<String> cpuTask = () -> "CPU result";

        CompletableFuture<String> future = TaskScheduler.submitMassiveDataTask(
            TEST_MOD_ID, TEST_TASK_NAME, taskKey,
            cpuTask,
            1024L * 1024L * 500,
            50000);

        assertThat(future.get()).isEqualTo("CPU result");

        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.totalTasks()).isEqualTo(1);
        assertThat(stats.cpuTasks()).isEqualTo(1);
    }

    @Test
    void testStatisticsTracking() {
        Supplier<String> cpuTask = () -> "CPU result";

        TaskScheduler.submitCpuTask(TEST_MOD_ID, "cpu1", 1L, cpuTask, null);
        TaskScheduler.submitCpuTask(TEST_MOD_ID, "cpu2", 2L, cpuTask, null);
        TaskScheduler.submitComputeTask(TEST_MOD_ID, "compute1", 3L, cpuTask,
            1024L * 1024L * 200, 10000, TaskScheduler.TaskComplexity.COMPLEX,
            TaskScheduler.TaskType.VECTOR_MATH, null, true);
        TaskScheduler.submitComputeTask(TEST_MOD_ID, "compute2", 4L, cpuTask,
            1024L * 1024L * 200, 10000, TaskScheduler.TaskComplexity.COMPLEX,
            TaskScheduler.TaskType.VECTOR_MATH, null, true);

        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.totalTasks()).isEqualTo(4);
        assertThat(stats.cpuTasks()).isEqualTo(4);
    }

    @Test
    void testResetStats() {
        Supplier<String> cpuTask = () -> "CPU result";
        TaskScheduler.submitCpuTask(TEST_MOD_ID, "cpu1", 1L, cpuTask, null);

        TaskScheduler.resetStats();

        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.totalTasks()).isEqualTo(0);
        assertThat(stats.cpuTasks()).isEqualTo(0);
    }

    @Test
    void testSimplifiedSubmitComputeTask() throws ExecutionException, InterruptedException {
        Supplier<String> cpuTask = () -> "CPU result";

        CompletableFuture<String> future = TaskScheduler.submitComputeTask(
            TEST_MOD_ID, TEST_TASK_NAME, taskKey,
            cpuTask,
            1024L * 1024L * 200,
            10000);

        assertThat(future.get()).isEqualTo("CPU result");
        TaskScheduler.SchedulingStats stats = TaskScheduler.getStats();
        assertThat(stats.cpuTasks()).isEqualTo(1);
    }
}
