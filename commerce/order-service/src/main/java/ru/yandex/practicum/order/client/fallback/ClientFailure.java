package ru.yandex.practicum.order.client.fallback;

import lombok.extern.slf4j.Slf4j;
import ru.yandex.practicum.order.exception.ConflictException;
import ru.yandex.practicum.order.exception.NotFoundException;
import ru.yandex.practicum.order.exception.ServiceUnavailableException;

@Slf4j
final class ClientFailure {

    private ClientFailure() {
    }

    static RuntimeException toException(String serviceName, Throwable cause) {
        if (cause instanceof NotFoundException || cause instanceof ConflictException) {
            return (RuntimeException) cause;
        }
        log.warn("Вызов {} не выполнен: {}", serviceName, cause.toString());
        return new ServiceUnavailableException(serviceName + " временно недоступен", cause);
    }
}
