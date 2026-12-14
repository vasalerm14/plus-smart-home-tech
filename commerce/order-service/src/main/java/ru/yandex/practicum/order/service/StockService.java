package ru.yandex.practicum.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.order.client.InventoryClient;
import ru.yandex.practicum.order.client.dto.StockRequest;
import ru.yandex.practicum.order.entity.OrderItem;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {

    private final InventoryClient inventoryClient;

    public void reserve(List<OrderItem> items) {
        List<OrderItem> reserved = new ArrayList<>();
        try {
            for (OrderItem item : items) {
                inventoryClient.reserve(toRequest(item));
                reserved.add(item);
            }
        } catch (RuntimeException e) {
            release(reserved);
            throw e;
        }
    }

    public void release(List<OrderItem> items) {
        for (OrderItem item : items) {
            try {
                inventoryClient.release(toRequest(item));
            } catch (RuntimeException e) {
                log.error("Не удалось снять резерв товара с id={}, количество {}",
                        item.getProductId(), item.getQuantity(), e);
            }
        }
    }

    private StockRequest toRequest(OrderItem item) {
        return new StockRequest(item.getProductId(), item.getQuantity());
    }
}
