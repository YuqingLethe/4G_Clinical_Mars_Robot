package com.yoki.marsrobot.web;

import com.yoki.marsrobot.command.Outcome;
import com.yoki.marsrobot.simulation.Simulator;
import com.yoki.marsrobot.web.dto.CommandRequest;
import com.yoki.marsrobot.web.dto.StateResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

/**
 * Step-by-step API: each request runs one command against the caller's robot.
 * <p>
 * Each browser session holds its own {@link Simulator}, so state survives between requests
 * without a database. All rules live in the core; this class only maps HTTP to it.
 */
@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    static final String SESSION_KEY = "simulator";

    @GetMapping
    public StateResponse state(HttpSession session) {
        Simulator simulator = simulator(session);
        synchronized (simulator) {
            return StateResponse.of(simulator);
        }
    }

    @PostMapping("/commands")
    public ResponseEntity<?> execute(@RequestBody CommandRequest request, HttpSession session) {
        String command = request.command();
        if (command == null || command.isBlank()) {
            return badRequest("command is required, e.g. {\"command\": \"MOVE\"}");
        }
        if (command.contains("\n") || command.contains("\r")) {
            return badRequest("send one command per request");
        }
        Simulator simulator = simulator(session);
        synchronized (simulator) {
            Optional<Outcome> outcome = simulator.execute(command);
            return ResponseEntity.ok(StateResponse.of(simulator, outcome));
        }
    }

    @PostMapping("/reset")
    public StateResponse reset(HttpSession session) {
        Simulator simulator = new Simulator();
        session.setAttribute(SESSION_KEY, simulator);
        return StateResponse.of(simulator);
    }

    /** The caller's simulator, created on first use. Not thread-safe, so callers lock on it. */
    private static Simulator simulator(HttpSession session) {
        Simulator simulator = (Simulator) session.getAttribute(SESSION_KEY);
        if (simulator == null) {
            simulator = new Simulator();
            session.setAttribute(SESSION_KEY, simulator);
        }
        return simulator;
    }

    private static ResponseEntity<Map<String, String>> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}
