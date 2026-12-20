package com.yoki.marsrobot.web;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimulationControllerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new SimulationController()).build();
    private final MockHttpSession session = new MockHttpSession();

    private ResultActions send(String command) throws Exception {
        return send(command, session);
    }

    private ResultActions send(String command, MockHttpSession inSession) throws Exception {
        String body = "{\"command\": \"" + command.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n") + "\"}";
        return mvc.perform(post("/api/simulation/commands").session(inSession)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Nested
    class State {

        @Test
        void startsWithEmptyStandardTable() throws Exception {
            mvc.perform(get("/api/simulation").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.table.width").value(5))
                    .andExpect(jsonPath("$.table.height").value(5))
                    .andExpect(jsonPath("$.robot").value(nullValue()))
                    .andExpect(jsonPath("$.outcome").value(nullValue()));
        }

        @Test
        void reflectsCommandsFromEarlierRequests() throws Exception {
            send("PLACE 2,3,WEST");

            mvc.perform(get("/api/simulation").session(session))
                    .andExpect(jsonPath("$.robot.x").value(2))
                    .andExpect(jsonPath("$.robot.y").value(3))
                    .andExpect(jsonPath("$.robot.facing").value("WEST"));
        }
    }

    @Nested
    class Execute {

        @Test
        void keepsRobotBetweenRequestsInTheSameSession() throws Exception {
            send("PLACE 0,0,NORTH").andExpect(jsonPath("$.outcome.type").value("UPDATED"));

            send("MOVE")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.robot.x").value(0))
                    .andExpect(jsonPath("$.robot.y").value(1))
                    .andExpect(jsonPath("$.robot.facing").value("NORTH"))
                    .andExpect(jsonPath("$.outcome.type").value("UPDATED"))
                    .andExpect(jsonPath("$.outcome.message").value(nullValue()));
        }

        @Test
        void returnsReport() throws Exception {
            send("PLACE 1,2,EAST");

            send("REPORT")
                    .andExpect(jsonPath("$.outcome.type").value("REPORTED"))
                    .andExpect(jsonPath("$.outcome.message").value("1,2,EAST"));
        }

        @Test
        void ignoresCommandsBeforePlaceWithReason() throws Exception {
            send("MOVE")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.robot").value(nullValue()))
                    .andExpect(jsonPath("$.outcome.type").value("IGNORED"))
                    .andExpect(jsonPath("$.outcome.message").value("MOVE ignored: robot is not on the table yet"));
        }

        @Test
        void preventsFallAndKeepsPosition() throws Exception {
            send("PLACE 0,4,NORTH");

            send("MOVE")
                    .andExpect(jsonPath("$.robot.y").value(4))
                    .andExpect(jsonPath("$.outcome.type").value("IGNORED"))
                    .andExpect(jsonPath("$.outcome.message").value("MOVE ignored: robot would fall off the table"));
        }

        @Test
        void explainsInvalidCommandWithoutHttpError() throws Exception {
            send("PLACE 1,2,UP")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.outcome.type").value("IGNORED"))
                    .andExpect(jsonPath("$.outcome.message")
                            .value("invalid command ignored: 'UP' is not a direction (NORTH, EAST, SOUTH, WEST)"));
        }

        @Test
        void skipsCommentOnlyLine() throws Exception {
            send("# just a note").andExpect(jsonPath("$.outcome.type").value("SKIPPED"));
        }

        @Test
        void keepsSessionsIndependent() throws Exception {
            MockHttpSession other = new MockHttpSession();
            send("PLACE 4,4,SOUTH");

            send("REPORT", other)
                    .andExpect(jsonPath("$.robot").value(nullValue()))
                    .andExpect(jsonPath("$.outcome.type").value("IGNORED"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void rejectsBlankCommand(String command) throws Exception {
            send(command)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("command is required, e.g. {\"command\": \"MOVE\"}"));
        }

        @Test
        void rejectsMoreThanOneCommandPerRequest() throws Exception {
            send("PLACE 0,0,NORTH\nMOVE")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("send one command per request"));
        }

        @Test
        void rejectsMissingCommandField() throws Exception {
            mvc.perform(post("/api/simulation/commands").session(session)
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void rejectsMalformedJson() throws Exception {
            mvc.perform(post("/api/simulation/commands").session(session)
                            .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class Reset {

        @Test
        void removesRobotFromTable() throws Exception {
            send("PLACE 1,1,NORTH");

            mvc.perform(post("/api/simulation/reset").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.robot").value(nullValue()));
            send("REPORT").andExpect(jsonPath("$.outcome.type").value("IGNORED"));
        }
    }
}
