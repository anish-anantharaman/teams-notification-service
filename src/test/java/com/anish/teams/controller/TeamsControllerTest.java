package com.anish.teams.controller;

import com.anish.teams.dto.NotificationRequestDto;
import com.anish.teams.service.TeamsService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TeamsController.class)
class TeamsControllerTest {

    private static final String URL = "/api/v1/notifications";
    private static final String VALID = """
            {"title":"T","subtitle":"S","content":"C","buttonTitle":"B","url":"https://example.com"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TeamsService teamsService;

    @Test
    void validRequestReturns202AndDelegates() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isAccepted())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.statusCode").value(202))
                .andExpect(jsonPath("$.statusMessage").value("Accepted"))
                .andExpect(jsonPath("$.message").value("Notification queued successfully"))
                .andExpect(jsonPath("$.data").value(true));

        var captor = ArgumentCaptor.forClass(NotificationRequestDto.class);
        verify(teamsService).sendChannelNotification(captor.capture());
        assertEquals(new NotificationRequestDto("T", "S", "C", "B", "https://example.com"), captor.getValue());
    }

    @Test
    void echoesProvidedRequestId() throws Exception {
        mvc.perform(post(URL).header("X-Request-Id", "my-id")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(header().string("X-Request-Id", "my-id"));
    }

    @Test
    void invalidFieldsReturn400WithFieldMessages() throws Exception {
        String body = """
                {"title":"","subtitle":"S","content":"C","buttonTitle":"B","url":"nope"}
                """;
        String json = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode").value(400))
                .andExpect(jsonPath("$.data").value(false))
                .andReturn().getResponse().getContentAsString();
        assertTrue(json.contains("title : must not be blank;"));
        assertTrue(json.contains("url : must be a valid URL;"));
        verify(teamsService, never()).sendChannelNotification(any());
    }

    @Test
    void missingFieldsReturn400() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data").value(false));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or unreadable JSON request body"));
    }

    @Test
    void serviceFailureReturns500() throws Exception {
        doThrow(new RuntimeException("boom")).when(teamsService).sendChannelNotification(any());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.statusCode").value(500))
                .andExpect(jsonPath("$.message").value("Failed to queue the notification"))
                .andExpect(jsonPath("$.data").value(false));
    }
}
