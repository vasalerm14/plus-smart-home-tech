package ru.yandex.practicum.order.mapper;

import ru.yandex.practicum.order.client.dto.ProductResponse;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.dto.OrderItemDto;
import ru.yandex.practicum.order.dto.OrderItemRequest;
import ru.yandex.practicum.order.entity.Order;
import ru.yandex.practicum.order.entity.OrderItem;

import java.math.BigDecimal;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderItem toItemEntity(OrderItemRequest request, ProductResponse product) {
        OrderItem item = new OrderItem();
        item.setProductId(request.productId());
        item.setProductName(product.name());
        item.setQuantity(request.quantity());
        item.setPrice(product.price());
        return item;
    }

    public static OrderItem toUnverifiedItemEntity(OrderItemRequest request) {
        OrderItem item = new OrderItem();
        item.setProductId(request.productId());
        item.setProductName("Товар с id=" + request.productId());
        item.setQuantity(request.quantity());
        item.setPrice(BigDecimal.ZERO);
        return item;
    }

    public static OrderDto toDto(Order order) {
        return new OrderDto(
                order.getId(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getStatus().name(),
                order.getTotalPrice(),
                order.getStatusDetails(),
                order.getCreatedAt(),
                order.getItems().stream()
                        .map(OrderMapper::toItemDto)
                        .toList()
        );
    }

    private static OrderItemDto toItemDto(OrderItem item) {
        return new OrderItemDto(
                item.getId(),
                item.getProductId(),
                item.getProductName(),
                item.getQuantity(),
                item.getPrice()
        );
    }
}
