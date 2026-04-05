package demo.rabbit.inventoryservice.service;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import demo.rabbit.inventoryservice.config.RabbitMQConfig;

@Service
public class OrderConsumer {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receive(String message) {
        System.out.println(
                RabbitMQConfig.QUEUE_NAME + " received order to process: " + message + " Consumer 1 count: ");
    }
}
