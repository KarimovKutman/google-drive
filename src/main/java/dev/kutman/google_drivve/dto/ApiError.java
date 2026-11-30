package dev.kutman.google_drivve.dto;

import java.time.Instant;
import java.util.Map;

// рекорд это такая хуйня которая заменяет собой все поля и гетеры и сетеры. ну типа можно их не писать. ну кароче. этот гибрид конструктор-класс это просто синтаксический сахар. просто совместили тут хуйу и получилась залупа. ну типа что бы дахуя кода не писать гетеры сетеры поля и т д
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> validationErrors
) {
}
