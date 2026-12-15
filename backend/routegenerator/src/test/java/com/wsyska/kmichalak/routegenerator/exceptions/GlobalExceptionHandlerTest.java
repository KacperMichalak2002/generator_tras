package com.wsyska.kmichalak.routegenerator.exceptions;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    @Test
    void unexpectedErrorBecomesInternalErrorWithoutLeakingItsMessage() {
        ResponseEntity<ProblemDetail> response =
                new GlobalExceptionHandler().handleOther(new IllegalStateException("tajny szczegół implementacji"));

        assertEquals(500, response.getStatusCode().value());
        ProblemDetail problem = response.getBody();
        assertEquals("INTERNAL_ERROR", problem.getProperties().get("code"));
        assertFalse(problem.getDetail().contains("tajny"));
    }
}
