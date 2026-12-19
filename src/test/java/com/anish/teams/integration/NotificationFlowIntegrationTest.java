package com.anish.teams.integration;

import com.anish.teams.support.FakeWebhookServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full application context: controller -> async service -> real WebClient -> fake Teams webhook. */
@SpringBootTest
@AutoConfigureMockMvc
class NotificationFlowIntegrationTest {

    private static final FakeWebhookServer WEBHOOK = new FakeWebhookServer();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("teams.channel.webhook-url", WEBHOOK::url);
    }

    @AfterAll
    static void stop() {
        WEBHOOK.close();
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void acceptedRequestIsForwardedToTeamsWebhookAsAdaptiveCard() throws Exception {
        String body = """
                {"title":"Server Down","subtitle":"Prod","content":"Down","buttonTitle":"Open","url":"https://example.com"}
                """;

        mvc.perform(post("/api/v1/notifications").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data").value(true));

        String forwarded = WEBHOOK.awaitBody(1);

        JsonNode card = JsonMapper.builder().build().readTree(forwarded)
                .get("attachments").get(0).get("content");
        assertEquals("Server Down", card.get("body").get(0).get("text").asString());
        assertEquals("https://example.com", card.get("actions").get(0).get("url").asString());
    }

    @Test
    void invalidRequestIsRejectedAndNeverReachesWebhook() throws Exception {
        int before = WEBHOOK.received();

        mvc.perform(post("/api/v1/notifications").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"url\":\"bad\"}"))
                .andExpect(status().isBadRequest());

        assertEquals(before, WEBHOOK.received());
    }

    @Test
    void openApiDocsAreServed() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Teams Notification API"))
                .andExpect(jsonPath("$.paths['/api/v1/notifications'].post").exists());
    }
}
