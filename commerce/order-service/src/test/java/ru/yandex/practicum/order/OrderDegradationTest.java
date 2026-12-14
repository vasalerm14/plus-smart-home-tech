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
import ru.yandex.practicum.order.exception.ServiceUnavailableException;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderDegradationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockBean
    private ProductClient productClient;

    @MockBean
    private InventoryClient inventoryClient;

    @Test
    void shouldPostponeOrderAndReleaseReservedItemsWhenInventoryIsUnavailable() throws Exception {
        when(productClient.getById(1L)).thenReturn(product(1L));
        when(productClient.getById(2L)).thenReturn(product(2L));
        when(inventoryClient.reserve(new StockRequest(1L, 2))).thenReturn(new StockResponse(true, 8, "ok"));
        when(inventoryClient.reserve(new StockRequest(2L, 1))).thenThrow(unavailable("inventory-service"));

        createOrder(new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_CONFIRMATION"))
                .andExpect(jsonPath("$.statusDetails").value(not(blankOrNullString())))
                .andExpect(jsonPath("$.totalPrice").value(300.00))
                .andExpect(jsonPath("$.items[0].productName").value("Smart Lamp"));

        verify(inventoryClient).release(new StockRequest(1L, 2));
    }

    @Test
    void shouldPostponeOrderWithoutReservationWhenCatalogIsUnavailable() throws Exception {
        when(productClient.getById(1L)).thenThrow(unavailable("product-service"));

        createOrder(new OrderItemRequest(1L, 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_CONFIRMATION"))
                .andExpect(jsonPath("$.statusDetails").value(not(blankOrNullString())))
                .andExpect(jsonPath("$.items[0].productId").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].productName").value(not(blankOrNullString())));

        verify(inventoryClient, never()).reserve(any());
    }

    private ResultActions createOrder(OrderItemRequest... items) throws Exception {
        CreateOrderRequest request = new CreateOrderRequest("Buyer", "buyer@example.com", List.of(items));
        return mvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request)));
    }

    private ProductResponse product(Long id) {
        return new ProductResponse(id, "Smart Lamp", new BigDecimal("100.00"), true);
    }

    private ServiceUnavailableException unavailable(String serviceName) {
        return new ServiceUnavailableException(serviceName + " временно недоступен", null);
    }
}
