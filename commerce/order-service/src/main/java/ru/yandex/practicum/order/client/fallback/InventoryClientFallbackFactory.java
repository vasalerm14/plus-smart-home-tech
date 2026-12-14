package ru.yandex.practicum.order.client.fallback;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.order.client.InventoryClient;
import ru.yandex.practicum.order.client.dto.StockRequest;
import ru.yandex.practicum.order.client.dto.StockResponse;

@Component
public class InventoryClientFallbackFactory implements FallbackFactory<InventoryClient> {

    private static final String SERVICE_NAME = "inventory-service";

    @Override
    public InventoryClient create(Throwable cause) {
        return new InventoryClient() {

            @Override
            public StockResponse reserve(StockRequest request) {
                throw ClientFailure.toException(SERVICE_NAME, cause);
            }

            @Override
            public StockResponse release(StockRequest request) {
                throw ClientFailure.toException(SERVICE_NAME, cause);
            }
        };
    }
}
