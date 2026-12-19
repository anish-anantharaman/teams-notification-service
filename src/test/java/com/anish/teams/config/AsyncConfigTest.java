package com.anish.teams.config;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AsyncConfigTest {

    @Test
    void propagatesMdcToWorkerThreadAndClearsIt() throws Exception {
        ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) new AsyncConfig().asyncExecutor();
        try {
            MDC.put("requestId", "rid-1");
            CompletableFuture<String> inside = new CompletableFuture<>();
            executor.execute(() -> inside.complete(MDC.get("requestId")));
            assertEquals("rid-1", inside.get(5, TimeUnit.SECONDS));

            CompletableFuture<String> after = new CompletableFuture<>();
            MDC.clear();
            executor.execute(() -> after.complete(MDC.get("requestId")));
            assertNull(after.get(5, TimeUnit.SECONDS));
        } finally {
            MDC.clear();
            executor.shutdown();
        }
    }

    @Test
    void configuresPool() {
        ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) new AsyncConfig().asyncExecutor();
        try {
            assertEquals(5, executor.getCorePoolSize());
            assertEquals(10, executor.getMaxPoolSize());
            assertEquals("Async-", executor.getThreadNamePrefix());
        } finally {
            executor.shutdown();
        }
    }
}
