package ru.yandex.practicum.order.client.dto;

public record StockResponse(

        boolean success,

        Integer availableQuantity,

        String message
) {
}
