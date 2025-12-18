package com.micro.order;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CustomerClient customerClient;

    @GetMapping
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @PostMapping
    public Order createOrder(@RequestBody Order order) {
        // Validate customer exists before creating order
        try {
             customerClient.getCustomerById(order.getCustomerId());
        } catch (Exception e) {
            throw new RuntimeException("Customer not found or Service unavailable: " + e.getMessage());
        }
        return orderRepository.save(order);
    }
}
