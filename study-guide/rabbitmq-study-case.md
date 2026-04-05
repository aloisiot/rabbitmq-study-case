# RabbitMQ Study Case: Product Orders (Spring Boot)

This guide will walk you through a simple but realistic study case for RabbitMQ using Java and Spring Boot. 

We will build an **Order Processing System** with two parts:
1. **Producer (`order-service`)**: Receives an order string via HTTP and sends it to a RabbitMQ queue.
2. **Consumer (`inventory-service`)**: Listens to the RabbitMQ queue and processes the order.

---

## Step 1: Start RabbitMQ Locally

The easiest way to run RabbitMQ is via Docker. This command starts a RabbitMQ server along with the Management UI plugin.

```bash
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```
- **Port 5672**: The default port for AMQP connections.
- **Port 15672**: The management dashboard (Access at `http://localhost:15672` with user: `guest`, pass: `guest`).

---

## Step 2: Initialize the Spring Boot Projects

Go to [Spring Initializr (https://start.spring.io/)](https://start.spring.io/) and create two separate projects (`order-service` and `inventory-service`). 

For both projects, add the following dependencies:
- **Spring Web** (Only required for `order-service`, but good to have)
- **Spring for RabbitMQ**

---

## Step 3: Configure `application.properties`

### order-service (Producer)
Create or update `src/main/resources/application.properties`:
```properties
server.port=8080
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest
```

### inventory-service (Consumer)
Create or update `src/main/resources/application.properties`:
```properties
server.port=8081
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest
```

---

## Step 4: Write the Producer (`order-service`)

### 1. RabbitMQ Configuration
We need to declare the Queue. Let's create a Configuration class.
```java
package com.example.orderservice;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_NAME = "order_queue";

    @Bean
    public Queue orderQueue() {
        // true creates a durable queue (survives broker restarts)
        return new Queue(QUEUE_NAME, true);
    }
}
```

### 2. Message Sender Service
This service uses `RabbitTemplate` to send messages.
```java
package com.example.orderservice;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrderProducer {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void sendOrder(String message) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_NAME, message);
        System.out.println(" [x] Sent '" + message + "'");
    }
}
```

### 3. REST Controller
Used to expose an endpoint so you can trigger the message sending.
```java
package com.example.orderservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderProducer producer;

    @PostMapping
    public String createOrder(@RequestBody String orderDetails) {
        producer.sendOrder(orderDetails);
        return "Order sent to the queue successfully!";
    }
}
```

---

## Step 5: Write the Consumer (`inventory-service`)

In the consumer, we don't need a controller or configuration to create the queue again, we just need to define a listener using `@RabbitListener`.

```java
package com.example.inventoryservice;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class OrderConsumer {

    // Listens to the same queue we defined in the Producer
    @RabbitListener(queues = "order_queue")
    public void receiveOrder(String message) {
        System.out.println(" [x] Received order to process:");
        System.out.println("     " + message);
        
        // Let's pretend to do some processing here
        try {
            Thread.sleep(2000); // simulate 2 seconds of work
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        System.out.println(" [x] Order processed!");
    }
}
```

---

## Step 6: Test It Out!

1. Start your `rabbitmq` Docker container.
2. Run the `inventory-service` Spring Boot application.
3. Run the `order-service` Spring Boot application.
4. Send an HTTP POST request to the Producer to trigger an order:

```bash
curl -X POST http://localhost:8080/api/orders \
     -H "Content-Type: text/plain" \
     -d "Order #1234: 2x Laptops, 1x Mouse"
```

**What you will see:**
In the terminal of your `order-service`:
> `[x] Sent 'Order #1234: 2x Laptops, 1x Mouse'`

In the terminal of your `inventory-service`:
> `[x] Received order to process:`
> `     Order #1234: 2x Laptops, 1x Mouse`
> `(Wait 2 seconds...)`
> `[x] Order processed!`

> [!TIP]
> You can also open the RabbitMQ Web Management UI at `http://localhost:15672` (Login: `guest`/`guest`) in your browser while testing this. Check the **Queues** tab to see your `order_queue` fill up and empty out in real-time as messages are sent and processed!

---

## What's Next?
Ready to see how to publish a single message to multiple services at once? Check out the next guide on [RabbitMQ Exchanges using Spring Boot](./rabbitmq-exchanges-guide.md).
