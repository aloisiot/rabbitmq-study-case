package demo.rabbit.paymentservice;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class PaymentConsumer {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void processOrder(String message) {
        System.out.println("[Payment-Service] Processing: " + message);
    }

}
