package ru.yandex.practicum.order.client.dto;

public record StockRequest(

        Long productId,

        Integer quantity
) {
}
