package com.wsyska.kmichalak.routegenerator.config;

import com.wsyska.kmichalak.routegenerator.exceptions.RequestTooLargeException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestSizeLimitFilterTest {

    private static final long LIMIT = 16;

    private final List<Exception> resolved = new ArrayList<>();
    private final HandlerExceptionResolver resolver = (request, response, handler, error) -> {
        resolved.add(error);
        return null;
    };
    private final RequestSizeLimitFilter filter = new RequestSizeLimitFilter(LIMIT, resolver);

    @Test
    void passesBodyWithinLimit() throws Exception {
        AtomicInteger bytesSeen = new AtomicInteger();
        FilterChain chain = (request, response) -> bytesSeen.set(request.getInputStream().readAllBytes().length);

        filter.doFilter(requestWithBody(new byte[(int) LIMIT], true), new MockHttpServletResponse(), chain);

        assertEquals((int) LIMIT, bytesSeen.get());
        assertTrue(resolved.isEmpty());
    }

    @Test
    void rejectsDeclaredContentLengthAboveLimitWithoutCallingChain() throws Exception {
        AtomicInteger chainCalls = new AtomicInteger();
        FilterChain chain = (request, response) -> chainCalls.incrementAndGet();

        filter.doFilter(requestWithBody(new byte[(int) LIMIT + 1], true), new MockHttpServletResponse(), chain);

        assertEquals(0, chainCalls.get());
        assertEquals(1, resolved.size());
        assertInstanceOf(RequestTooLargeException.class, resolved.getFirst());
    }

    @Test
    void stopsReadingBodyWithoutContentLengthOnceLimitIsExceeded() {
        FilterChain chain = (request, response) -> request.getInputStream().readAllBytes();

        assertThrows(RequestTooLargeException.class, () ->
                filter.doFilter(requestWithBody(new byte[(int) LIMIT * 4], false), new MockHttpServletResponse(), chain));
    }

    private static MockHttpServletRequest requestWithBody(byte[] body, boolean declareLength) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/me/routes") {
            @Override
            public long getContentLengthLong() {
                return declareLength ? super.getContentLengthLong() : -1;
            }
        };
        request.setContent(body);
        return request;
    }
}
