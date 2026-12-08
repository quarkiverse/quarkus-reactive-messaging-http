package io.quarkiverse.reactivemessaging.http.quickstart;

import static io.restassured.RestAssured.get;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.comparesEqualTo;
import static org.junit.jupiter.api.Assertions.fail;

import java.net.URI;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.WebSocket;
import io.vertx.core.http.WebSocketClient;

@QuarkusTest
public class CostAppTest {

    @TestHTTPResource("/costs")
    URI testUri;

    @Test
    public void testCostPassingThrough() {
        Vertx testVertx = Vertx.vertx();

        // keep a reference to the client until the end of the test: with Vert.x 5, a client that is no longer
        // referenced gets closed, together with its connections, when it is garbage collected
        WebSocketClient client = testVertx.createWebSocketClient();
        client.connect(testUri.getPort(), testUri.getHost(), testUri.getPath())
                .onComplete(
                        result -> {
                            if (result.succeeded()) {
                                WebSocket webSocket = result.result();
                                webSocket.writeBinaryMessage(Buffer.buffer("{\"value\": 100, \"currency\": \"PLN\"}"));
                                webSocket.writeBinaryMessage(Buffer.buffer("{\"value\": 10, \"currency\": \"CHF\"}"));
                            } else {
                                fail("Failed to establish a WebSocket connection", result.cause());
                            }
                        });

        await("cost added")
                .atMost(10, TimeUnit.SECONDS)
                .until(() -> {
                    String resultAsString = get("/collected-costs").getBody().asString();
                    return Double.valueOf(resultAsString);
                }, comparesEqualTo(31.3));

        client.close();
    }
}
