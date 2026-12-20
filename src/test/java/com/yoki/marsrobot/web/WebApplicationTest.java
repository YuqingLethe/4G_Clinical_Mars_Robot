package com.yoki.marsrobot.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts the real server on a random port and drives it like a browser: static page, JSON API,
 * and a session cookie that carries the robot between requests.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebApplicationTest {

    @Autowired
    private Environment environment;

    private final HttpClient browser = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return browser.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return browser.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + environment.getProperty("local.server.port") + path);
    }

    @Test
    void servesTheUserInterface() throws Exception {
        HttpResponse<String> page = get("/");

        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("<title>Mars Robot Simulator</title>"));
        assertEquals(200, get("/app.js").statusCode());
        assertEquals(200, get("/style.css").statusCode());
    }

    @Test
    void tellsBrowsersToRevalidateTheUserInterfaceFiles() throws Exception {
        for (String path : new String[] {"/", "/app.js", "/style.css"}) {
            HttpResponse<String> response = get(path);

            assertTrue(response.headers().firstValue("Cache-Control").orElse("").contains("no-cache"),
                    path + " must not be cached without revalidation");
            assertTrue(response.headers().firstValue("Last-Modified").isEmpty(),
                    path + " must not send the 1980 build timestamp");
        }
    }

    @Test
    void keepsTheRobotAcrossRequestsThroughTheSessionCookie() throws Exception {
        post("/api/simulation/commands", "{\"command\": \"PLACE 1,2,EAST\"}");
        post("/api/simulation/commands", "{\"command\": \"MOVE\"}");

        HttpResponse<String> report = post("/api/simulation/commands", "{\"command\": \"REPORT\"}");

        assertEquals(200, report.statusCode());
        assertTrue(report.body().contains("\"message\":\"2,2,EAST\""), report.body());
    }
}
