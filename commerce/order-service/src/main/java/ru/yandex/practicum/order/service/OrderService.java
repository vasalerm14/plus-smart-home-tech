package ru.yandex.practicum.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.order.client.ProductClient;
import ru.yandex.practicum.order.client.dto.ProductResponse;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.dto.OrderItemRequest;
import ru.yandex.practicum.order.entity.Order;
import ru.yandex.practicum.order.entity.OrderItem;
import ru.yandex.practicum.order.entity.OrderStatus;
import ru.yandex.practicum.order.exception.ConflictException;
import ru.yandex.practicum.order.exception.NotFoundException;
import ru.yandex.practicum.order.exception.ServiceUnavailableException;
import ru.yandex.practicum.order.mapper.OrderMapper;
import ru.yandex.practicum.order.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final StockService stockService;

    public OrderDto create(CreateOrderRequest request) {
        Order order = buildOrder(request);
        if (order.getStatus() == OrderStatus.CREATED) {
            confirm(order);
        }
        try {
            return OrderMapper.toDto(orderRepository.save(order));
        } catch (RuntimeException e) {
            if (order.getStatus() == OrderStatus.CONFIRMED) {
                stockService.release(order.getItems());
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public OrderDto getById(Long id) {
        return orderRepository.findWithItemsById(id)
                .map(OrderMapper::toDto)
                .orElseThrow(() -> new NotFoundException("Заказ с id=" + id + " не найден"));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getAll() {
        return toDtos(orderRepository.findAllByOrderById());
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getByEmail(String email) {
        return toDtos(orderRepository.findAllByCustomerEmailOrderById(email.trim()));
    }

    private Order buildOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerName(request.customerName());
        order.setCustomerEmail(request.customerEmail());
        order.setStatus(OrderStatus.CREATED);
        order.setCreatedAt(LocalDateTime.now());
        request.items().forEach(item -> addItem(order, item));
        order.setTotalPrice(calculateTotal(order.getItems()));
        return order;
    }

    private void addItem(Order order, OrderItemRequest request) {
        try {
            order.addItem(OrderMapper.toItemEntity(request, getActiveProduct(request.productId())));
        } catch (ServiceUnavailableException e) {
            order.addItem(OrderMapper.toUnverifiedItemEntity(request));
            postpone(order, "Данные товаров не проверены: " + e.getMessage());
        }
    }

    private ProductResponse getActiveProduct(Long productId) {
        ProductResponse product = productClient.getById(productId);
        if (!product.active()) {
            throw new ConflictException("Товар с id=" + productId + " снят с продажи");
        }
        return product;
    }

    private void confirm(Order order) {
        try {
            stockService.reserve(order.getItems());
            order.setStatus(OrderStatus.CONFIRMED);
        } catch (ServiceUnavailableException e) {
            postpone(order, "Товар не зарезервирован: " + e.getMessage());
        }
    }

    private void postpone(Order order, String reason) {
        order.setStatus(OrderStatus.PENDING_CONFIRMATION);
        order.setStatusDetails(reason);
    }

    private BigDecimal calculateTotal(List<OrderItem> items) {
        return items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<OrderDto> toDtos(List<Order> orders) {
        return orders.stream()
                .map(OrderMapper::toDto)
                .toList();
    }
}
