package com.anish.teams.config.properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TeamsChannelPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class);

    @Test
    void exposesWebhookUrl() {
        assertEquals("https://example.com/hook", new TeamsChannelProperties("https://example.com/hook").webhookUrl());
    }

    @Test
    void bindsKebabCaseWebhookUrl() {
        runner.withPropertyValues("teams.channel.webhook-url=https://example.com/hook")
                .run(ctx -> assertEquals("https://example.com/hook",
                        ctx.getBean(TeamsChannelProperties.class).webhookUrl()));
    }

    @Test
    void webhookUrlIsNullWhenNotConfigured() {
        runner.run(ctx -> assertNull(ctx.getBean(TeamsChannelProperties.class).webhookUrl()));
    }

    @EnableConfigurationProperties(TeamsChannelProperties.class)
    static class Config { }
}
