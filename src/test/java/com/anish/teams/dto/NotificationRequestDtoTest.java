package com.anish.teams.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationRequestDtoTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private Set<String> invalidFields(NotificationRequestDto dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void validRequestHasNoViolations() {
        var dto = new NotificationRequestDto("t", "s", "c", "b", "https://www.google.com");
        assertTrue(validator.validate(dto).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void blankFieldsAreRejected(String value) {
        var dto = new NotificationRequestDto(value, value, value, value, "https://a.com");
        assertEquals(Set.of("title", "subtitle", "content", "buttonTitle"), invalidFields(dto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"not a url", "foo", "://missing-scheme"})
    void malformedUrlIsRejected(String url) {
        var dto = new NotificationRequestDto("t", "s", "c", "b", url);
        assertEquals(Set.of("url"), invalidFields(dto));
    }

    @Test
    void blankUrlIsRejected() {
        var dto = new NotificationRequestDto("t", "s", "c", "b", " ");
        assertTrue(invalidFields(dto).contains("url"));
    }
}
