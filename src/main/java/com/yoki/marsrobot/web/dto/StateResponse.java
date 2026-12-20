package com.yoki.marsrobot.web.dto;

import com.yoki.marsrobot.command.Outcome;
import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;
import com.yoki.marsrobot.simulation.Simulator;

import java.util.Optional;

/**
 * The simulation as the UI sees it. Domain objects are mapped to these views so the JSON shape
 * is an explicit contract, independent of how the domain is modelled.
 *
 * @param robot   null while the robot is not on the table
 * @param outcome result of the command just executed; null for GET and reset
 */
public record StateResponse(TableView table, RobotView robot, OutcomeView outcome) {

    public record TableView(int width, int height) {
        static TableView from(Table table) {
            return new TableView(table.width(), table.height());
        }
    }

    public record RobotView(int x, int y, String facing) {
        static RobotView from(Robot robot) {
            return new RobotView(robot.position().x(), robot.position().y(), robot.facing().name());
        }
    }

    /**
     * @param type    UPDATED, REPORTED, IGNORED, or SKIPPED (blank line or comment)
     * @param message the report for REPORTED, the reason for IGNORED, otherwise null
     */
    public record OutcomeView(String type, String message) {
        static OutcomeView from(Optional<Outcome> outcome) {
            if (outcome.isEmpty()) {
                return new OutcomeView("SKIPPED", null);
            }
            return switch (outcome.get()) {
                case Outcome.Updated updated -> new OutcomeView("UPDATED", null);
                case Outcome.Reported reported -> new OutcomeView("REPORTED", reported.report());
                case Outcome.Ignored ignored -> new OutcomeView("IGNORED", ignored.reason());
            };
        }
    }

    public static StateResponse of(Simulator simulator) {
        return new StateResponse(TableView.from(simulator.table()),
                simulator.robot().map(RobotView::from).orElse(null), null);
    }

    public static StateResponse of(Simulator simulator, Optional<Outcome> outcome) {
        return new StateResponse(TableView.from(simulator.table()),
                simulator.robot().map(RobotView::from).orElse(null), OutcomeView.from(outcome));
    }
}
