package ru.mts.itmo.finalwork;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("api")
class ApiStudentTest {

    @Test
    @DisplayName("API01: Алиса создаёт заказ и получает его по ID")
    void API01_createOrderOverHttp() throws Exception {
        try (TestSupport t = new TestSupport()) {
            String body = """
                    {"title":"  Книга  ","quantity":3}
                    """;
            var created = t.request("POST", "/api/orders", "alice", body);
            assertEquals(201, created.statusCode(), created.body());

            Order order = App.JSON.readValue(created.body(), Order.class);
            assertEquals(order.id(), UUID.fromString(order.id()).toString());
            assertEquals("alice", order.owner());
            assertEquals("Книга", order.title());
            assertEquals(3, order.quantity());
            assertEquals(2700, order.totalRub());
            assertEquals("NEW", order.status());

            var response = t.request("GET", "/api/orders/" + order.id(), "alice", null);
            assertEquals(200, response.statusCode(), response.body());
            assertEquals(order, App.JSON.readValue(response.body(), Order.class));
        }
    }

    @Test
    @DisplayName("API02: Заказ на шесть единиц отклоняется и не попадает в список")
    void API02_invalidQuantityIsRejected() throws Exception {
        try (TestSupport t = new TestSupport()) {
            String body = """
                    {"title":"Книга","quantity":6}
                    """;
            var response = t.request("POST", "/api/orders", "alice", body);
            assertEquals(400, response.statusCode(), response.body());
            JsonNode error = App.JSON.readTree(response.body());
            assertEquals("VALIDATION", error.path("code").asText());
            assertFalse(error.path("message").asText("").isBlank());

            var list = t.request("GET", "/api/orders", "alice", null);
            assertEquals(200, list.statusCode(), list.body());
            assertEquals(App.JSON.createArrayNode(), App.JSON.readTree(list.body()));
        }
    }

    @Test
    @Tag("smoke")
    @DisplayName("API03: Борис не может прочитать заказ Алисы")
    void API03_anotherUserCannotRead() throws Exception {
        try (TestSupport t = new TestSupport()) {
            String body = """
                    {"title":"Личный заказ Алисы","quantity":4}
                    """;
            var created = t.request("POST", "/api/orders", "alice", body);
            assertEquals(201, created.statusCode(), created.body());
            Order order = App.JSON.readValue(created.body(), Order.class);
            assertEquals("alice", order.owner());
            assertEquals("Личный заказ Алисы", order.title());

            var response = t.request("GET", "/api/orders/" + order.id(), "bob", null);
            assertEquals(403, response.statusCode(), response.body());
            JsonNode error = App.JSON.readTree(response.body());
            assertEquals("FORBIDDEN", error.path("code").asText());
            assertFalse(error.path("message").asText("").isBlank());
            assertEquals(2, error.size(), "В ответе допустимы только code и message");
            assertFalse(error.toString().contains(order.title()));
            assertFalse(error.toString().contains(order.id()));
        }
    }
}
