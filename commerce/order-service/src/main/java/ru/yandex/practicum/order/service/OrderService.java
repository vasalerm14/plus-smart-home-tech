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
        stockService.reserve(order.getItems());
        try {
            return OrderMapper.toDto(orderRepository.save(order));
        } catch (RuntimeException e) {
            stockService.release(order.getItems());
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
        order.setStatus(OrderStatus.CONFIRMED);
        order.setCreatedAt(LocalDateTime.now());
        request.items().stream()
                .map(this::buildItem)
                .forEach(order::addItem);
        order.setTotalPrice(calculateTotal(order.getItems()));
        return order;
    }

    private OrderItem buildItem(OrderItemRequest request) {
        ProductResponse product = productClient.getById(request.productId());
        if (!product.active()) {
            throw new ConflictException("Товар с id=" + product.id() + " снят с продажи");
        }
        return OrderMapper.toItemEntity(request, product);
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
