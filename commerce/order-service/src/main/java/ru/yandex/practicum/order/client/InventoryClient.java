package ru.yandex.practicum.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import ru.yandex.practicum.order.client.dto.StockRequest;
import ru.yandex.practicum.order.client.dto.StockResponse;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @PostMapping("/api/inventory/reserve")
    StockResponse reserve(@RequestBody StockRequest request);

    @PostMapping("/api/inventory/release")
    StockResponse release(@RequestBody StockRequest request);
}
