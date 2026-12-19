package com.anish.teams.handler;

import com.anish.teams.dto.ApiResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void validationErrorListsFieldsAndReturns400() throws Exception {
        var binding = new BeanPropertyBindingResult(new Target(), "dto");
        binding.rejectValue("title", "blank", "must not be blank");
        binding.rejectValue("url", "url", "must be a valid URL");
        MethodParameter param = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("dummy", Target.class), 0);

        ResponseEntity<Object> res = handler.handleValidationError(
                new MethodArgumentNotValidException(param, binding));

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        ApiResponseDto body = (ApiResponseDto) res.getBody();
        assertEquals(400, body.statusCode());
        assertEquals("Bad Request", body.statusMessage());
        assertTrue(body.message().contains("title : must not be blank;"));
        assertTrue(body.message().contains("url : must be a valid URL;"));
        assertEquals(false, body.data());
    }

    @Test
    void malformedJsonReturns400() {
        var ex = new HttpMessageNotReadableException("bad", new MockHttpInputMessage(new byte[0]));

        ResponseEntity<Object> res = handler.handleMalformedJson(ex);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        ApiResponseDto body = (ApiResponseDto) res.getBody();
        assertEquals("Malformed or unreadable JSON request body", body.message());
        assertEquals(false, body.data());
    }

    @Test
    void unexpectedExceptionReturns500() {
        ResponseEntity<Object> res = handler.handleServerError(new RuntimeException("boom"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, res.getStatusCode());
        ApiResponseDto body = (ApiResponseDto) res.getBody();
        assertEquals(500, body.statusCode());
        assertEquals("Failed to queue the notification", body.message());
        assertEquals(false, body.data());
    }

    @SuppressWarnings("unused")
    void dummy(Target t) { }

    public static class Target {
        private String title;
        private String url;
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }
}
