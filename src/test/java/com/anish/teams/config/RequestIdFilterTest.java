package com.anish.teams.config;

import com.anish.teams.util.Constants;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class RequestIdFilterTest {

    private static final String HEADER = Constants.CommonConstants.REQUEST_ID_HEADER;
    private static final String MDC_KEY = Constants.CommonConstants.REQUEST_ID;

    private final RequestIdFilter filter = new RequestIdFilter();

    private String run(MockHttpServletRequest req, MockHttpServletResponse res) throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();
        FilterChain chain = (rq, rs) -> seen.set(MDC.get(MDC_KEY));
        filter.doFilter(req, res, chain);
        return seen.get();
    }

    @Test
    void reusesIncomingRequestId() throws Exception {
        var req = new MockHttpServletRequest();
        req.addHeader(HEADER, "abc-123");
        var res = new MockHttpServletResponse();

        String inMdc = run(req, res);

        assertEquals("abc-123", inMdc);
        assertEquals("abc-123", res.getHeader(HEADER));
    }

    @Test
    void generatesUuidWhenHeaderMissing() throws Exception {
        var res = new MockHttpServletResponse();

        String inMdc = run(new MockHttpServletRequest(), res);

        assertDoesNotThrow(() -> UUID.fromString(inMdc));
        assertEquals(inMdc, res.getHeader(HEADER));
    }

    @Test
    void generatesUuidWhenHeaderBlank() throws Exception {
        var req = new MockHttpServletRequest();
        req.addHeader(HEADER, "  ");
        var res = new MockHttpServletResponse();

        String inMdc = run(req, res);

        assertFalse(inMdc.isBlank());
        assertEquals(inMdc, res.getHeader(HEADER));
    }

    @Test
    void clearsMdcAfterRequest() throws Exception {
        run(new MockHttpServletRequest(), new MockHttpServletResponse());
        assertNull(MDC.get(MDC_KEY));
    }
}
