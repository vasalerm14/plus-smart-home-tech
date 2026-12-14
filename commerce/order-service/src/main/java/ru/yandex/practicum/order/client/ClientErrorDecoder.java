package ru.yandex.practicum.order.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.order.exception.ConflictException;
import ru.yandex.practicum.order.exception.NotFoundException;

import java.io.IOException;
import java.io.InputStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClientErrorDecoder implements ErrorDecoder {

    private final ObjectMapper objectMapper;
    private final ErrorDecoder defaultDecoder = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        if (response.status() == HttpStatus.NOT_FOUND.value()) {
            return new NotFoundException(readMessage(response, "Ресурс не найден"));
        }
        if (response.status() == HttpStatus.CONFLICT.value()) {
            return new ConflictException(readMessage(response, "Конфликт данных"));
        }
        return defaultDecoder.decode(methodKey, response);
    }

    private String readMessage(Response response, String defaultMessage) {
        if (response.body() == null) {
            return defaultMessage;
        }
        try (InputStream body = response.body().asInputStream()) {
            return objectMapper.readTree(body).path("message").asText(defaultMessage);
        } catch (IOException e) {
            log.warn("Не удалось прочитать тело ошибки: {}", e.getMessage());
            return defaultMessage;
        }
    }
}
