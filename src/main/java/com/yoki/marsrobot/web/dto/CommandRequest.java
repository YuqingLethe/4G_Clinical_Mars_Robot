package com.yoki.marsrobot.web.dto;

/**
 * Body of {@code POST /api/simulation/commands}: one command line, e.g. {@code {"command": "MOVE"}}.
 */
public record CommandRequest(String command) {
}
