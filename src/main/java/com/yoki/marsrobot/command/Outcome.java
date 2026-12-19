package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Robot;

import java.util.Objects;

/**
 * Result of executing a {@link Command}. Commands never print or mutate anything themselves;
 * the caller decides what to do with the outcome.
 */
public sealed interface Outcome {

    /** The robot is now in this state. */
    record Updated(Robot robot) implements Outcome {
        public Updated {
            Objects.requireNonNull(robot, "robot");
        }
    }

    /** The robot is unchanged and produced this report. */
    record Reported(String report) implements Outcome {
        public Reported {
            Objects.requireNonNull(report, "report");
        }
    }

    /** Nothing changed; {@code reason} explains why the command was discarded. */
    record Ignored(String reason) implements Outcome {
        public Ignored {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
