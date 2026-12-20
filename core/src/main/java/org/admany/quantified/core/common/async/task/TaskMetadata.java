package org.admany.quantified.core.common.async.task;

import java.util.Objects;


public final class TaskMetadata {

    public static final TaskMetadata DEFAULT = builder().build();
    public static final TaskMetadata NON_BATCHABLE = builder().batchable(false).build();

    private final double estimatedCost;
    private final boolean batchable;
    private final int preferredBatchSize;
    private final int maximumBatchSize;
    private final String affinityKey;

    private TaskMetadata(Builder builder) {
        this.estimatedCost = Math.max(0.0, builder.estimatedCost);
        this.batchable = builder.batchable;
        if (builder.batchable) {
            int preferred = Math.max(1, builder.preferredBatchSize);
            int max = Math.max(preferred, builder.maximumBatchSize);
            this.preferredBatchSize = preferred;
            this.maximumBatchSize = max;
        } else {
            this.preferredBatchSize = 1;
            this.maximumBatchSize = 1;
        }
        this.affinityKey = Objects.requireNonNullElse(builder.affinityKey, "");
    }

    public double estimatedCost() {
        return estimatedCost;
    }

    public boolean batchable() {
        return batchable;
    }

    public int preferredBatchSize() {
        return preferredBatchSize;
    }

    public int maximumBatchSize() {
        return maximumBatchSize;
    }

    public String affinityKey() {
        return affinityKey;
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static TaskMetadata batchableAffinity(String affinityKey, int preferredBatchSize, int maximumBatchSize) {
        Builder builder = new Builder();
        builder.affinityKey(affinityKey);
        builder.batchable(true);
        builder.preferredBatchSize(preferredBatchSize);
        builder.maximumBatchSize(maximumBatchSize);
        return new TaskMetadata(builder);
    }

    public static TaskMetadata merge(TaskMetadata current, TaskMetadata incoming) {
        if (incoming == null) {
            return current;
        }
        if (current == null || current == DEFAULT) {
            return incoming;
        }
        if (incoming == DEFAULT) {
            return current;
        }
        Builder builder = current.toBuilder();
        builder.estimatedCost(Math.max(current.estimatedCost(), incoming.estimatedCost()));
        builder.batchable(current.batchable() && incoming.batchable());
        builder.preferredBatchSize(Math.max(current.preferredBatchSize(), incoming.preferredBatchSize()));
        builder.maximumBatchSize(Math.max(current.maximumBatchSize(), incoming.maximumBatchSize()));
        if (!incoming.affinityKey().isEmpty()) {
            builder.affinityKey(incoming.affinityKey());
        }
        return builder.build();
    }

    public static final class Builder {
        private double estimatedCost = 1.0;
        private boolean batchable = true;
        private int preferredBatchSize = 32;
        private int maximumBatchSize = 128;
        private String affinityKey = "";

        private Builder() {
        }

        private Builder(TaskMetadata metadata) {
            this.estimatedCost = metadata.estimatedCost;
            this.batchable = metadata.batchable;
            this.preferredBatchSize = metadata.preferredBatchSize;
            this.maximumBatchSize = metadata.maximumBatchSize;
            this.affinityKey = metadata.affinityKey;
        }

        public Builder estimatedCost(double estimatedCost) {
            this.estimatedCost = Math.max(0.0, estimatedCost);
            return this;
        }

        public Builder batchable(boolean batchable) {
            this.batchable = batchable;
            return this;
        }

        public Builder preferredBatchSize(int preferredBatchSize) {
            this.preferredBatchSize = preferredBatchSize;
            return this;
        }

        public Builder maximumBatchSize(int maximumBatchSize) {
            this.maximumBatchSize = maximumBatchSize;
            return this;
        }

        public Builder affinityKey(String affinityKey) {
            this.affinityKey = affinityKey;
            return this;
        }

        public TaskMetadata build() {
            return new TaskMetadata(this);
        }
    }
}
