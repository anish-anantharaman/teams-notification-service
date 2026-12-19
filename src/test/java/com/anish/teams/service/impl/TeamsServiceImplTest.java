package com.anish.teams.service.impl;

import com.anish.teams.config.properties.TeamsChannelProperties;
import com.anish.teams.dto.NotificationRequestDto;
import com.anish.teams.support.FakeWebhookServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeamsServiceImplTest {

    private final JsonMapper mapper = JsonMapper.builder().build();
    private FakeWebhookServer webhook;
    private TeamsServiceImpl service;

    private final NotificationRequestDto request = new NotificationRequestDto(
            "Server Down", "Production Alert", "Down since 2 PM", "View Details", "https://example.com/x");

    @BeforeEach
    void setUp() {
        webhook = new FakeWebhookServer();
        service = new TeamsServiceImpl(new TeamsChannelProperties(webhook.url()), mapper, WebClient.builder().build());
    }

    @AfterEach
    void tearDown() {
        webhook.close();
    }

    @Test
    void postsAdaptiveCardToWebhook() throws Exception {
        service.sendChannelNotification(request);

        String raw = webhook.awaitBody(1);
        assertNotNull(raw);
        assertTrue(webhook.contentTypes().getFirst().startsWith("application/json"));

        JsonNode root = mapper.readTree(raw);
        assertEquals("message", root.get("type").asString());

        JsonNode attachment = root.get("attachments").get(0);
        assertEquals("application/vnd.microsoft.card.adaptive", attachment.get("contentType").asString());

        JsonNode card = attachment.get("content");
        assertEquals("AdaptiveCard", card.get("type").asString());

        JsonNode body = card.get("body");
        assertEquals(3, body.size());
        assertTextBlock(body.get(0), "Server Down", "ExtraLarge");
        assertTextBlock(body.get(1), "Production Alert", "Large");
        assertTextBlock(body.get(2), "Down since 2 PM", "Medium");

        JsonNode actions = card.get("actions");
        assertEquals(1, actions.size());
        assertEquals("Action.OpenUrl", actions.get(0).get("type").asString());
        assertEquals("View Details", actions.get(0).get("title").asString());
        assertEquals("https://example.com/x", actions.get(0).get("url").asString());
    }

    @Test
    void swallowsWebhookHttpErrors() {
        webhook.respondWith(500);

        assertDoesNotThrow(() -> service.sendChannelNotification(request));
    }

    private void assertTextBlock(JsonNode node, String text, String size) {
        assertEquals("TextBlock", node.get("type").asString());
        assertEquals(text, node.get("text").asString());
        assertEquals(size, node.get("size").asString());
        assertEquals("Bolder", node.get("weight").asString());
        assertTrue(node.get("wrap").asBoolean());
        assertEquals("heading", node.get("style").asString());
    }
}
