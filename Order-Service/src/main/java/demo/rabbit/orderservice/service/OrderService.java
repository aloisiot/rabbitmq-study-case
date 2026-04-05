package demo.rabbit.orderservice.service;

import demo.rabbit.orderservice.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final RabbitTemplate rabbitTemplate;

    public OrderService(@Autowired RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendOrder(String message) {
        String order = message + "-" + Math.random();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "", order);
        System.out.println("OrderService sent message: " + order);
    }
}
