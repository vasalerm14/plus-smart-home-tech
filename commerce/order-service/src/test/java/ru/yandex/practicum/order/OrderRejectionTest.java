package ru.yandex.practicum.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import ru.yandex.practicum.order.client.InventoryClient;
import ru.yandex.practicum.order.client.ProductClient;
import ru.yandex.practicum.order.client.dto.ProductResponse;
import ru.yandex.practicum.order.client.dto.StockRequest;
import ru.yandex.practicum.order.client.dto.StockResponse;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderItemRequest;
import ru.yandex.practicum.order.exception.ConflictException;
import ru.yandex.practicum.order.exception.NotFoundException;
import ru.yandex.practicum.order.repository.OrderRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderRejectionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private OrderRepository orderRepository;

    @MockBean
    private ProductClient productClient;

    @MockBean
    private InventoryClient inventoryClient;

    @Test
    void shouldReleaseReservedItemsWhenStockIsInsufficient() throws Exception {
        long ordersBefore = orderRepository.count();
        when(productClient.getById(1L)).thenReturn(product(1L, true));
        when(productClient.getById(2L)).thenReturn(product(2L, true));
        when(inventoryClient.reserve(new StockRequest(1L, 5))).thenReturn(new StockResponse(true, 95, "ok"));
        when(inventoryClient.reserve(new StockRequest(2L, 10))).thenThrow(new ConflictException("Недостаточно товара"));

        createOrder(new OrderItemRequest(1L, 5), new OrderItemRequest(2L, 10))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Недостаточно товара"));

        verify(inventoryClient).release(new StockRequest(1L, 5));
        verify(inventoryClient, never()).release(new StockRequest(2L, 10));
        assertThat(orderRepository.count()).isEqualTo(ordersBefore);
    }

    @Test
    void shouldRejectInactiveProductWithoutReservation() throws Exception {
        when(productClient.getById(1L)).thenReturn(product(1L, false));

        createOrder(new OrderItemRequest(1L, 1)).andExpect(status().isConflict());

        verify(inventoryClient, never()).reserve(any());
    }

    @Test
    void shouldRejectUnknownProductWithoutReservation() throws Exception {
        when(productClient.getById(1L)).thenThrow(new NotFoundException("Товар с id=1 не найден"));

        createOrder(new OrderItemRequest(1L, 1)).andExpect(status().isNotFound());

        verify(inventoryClient, never()).reserve(any());
    }

    private ResultActions createOrder(OrderItemRequest... items) throws Exception {
        CreateOrderRequest request = new CreateOrderRequest("Buyer", "buyer@example.com", List.of(items));
        return mvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request)));
    }

    private ProductResponse product(Long id, boolean active) {
        return new ProductResponse(id, "Smart Lamp", new BigDecimal("100.00"), active);
    }
}
