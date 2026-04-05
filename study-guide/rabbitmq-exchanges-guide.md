# RabbitMQ Exchanges

*(A continuation of the [Basic Order Processing Study Case](./rabbitmq-study-case.md))*

## What is an Exchange for?
In the basic RabbitMQ model, a Producer sends messages directly to a specific Queue. However, in real-world messaging architectures, a producer should ideally not even know what queues exist. 

An **Exchange** is a routing entity that sits between the Producer and the Queues. The Producer sends a message to an *Exchange*, and the Exchange is responsible for routing that message to zero, one, or multiple Queues based on routing rules called **Bindings**.

## What problem does it solve?
- **Decoupling**: The producer only knows about the Exchange name, not the queues or consumers downstream. This means you can add new features without ever touching the producer code.
- **Broadcasting (Pub/Sub)**: If an "Order Created" event happens, you might want both an *Inventory Service* and a *Billing Service* to know about it. A simple Queue only delivers a message to a single consumer. An Exchange can duplicate and route that message to multiple queues simultaneously.
- **Conditional Routing**: An exchange allows you to route messages to different queues based on a "Topic" or "Routing Key". For instance, you could route all `logs.error` to a persistent database queue, but route `logs.info` only to an ephemeral monitoring queue.

## What is possible? 
RabbitMQ provides a few standard types of Exchanges to handle different routing scenarios:

1. **Fanout Exchange**: Broadcasts the message to *every* queue that is bound to it. (Perfect for global pub/sub events where everyone needs a copy).
2. **Direct Exchange**: Routes messages to a queue where the queue's `binding_key` exactly matches the message's `routing_key`. (Great for specific targeted tasks).
3. **Topic Exchange**: Routes messages based on wildcard matches between the `routing_key` and the queue binding pattern (e.g., binding to `orders.*` will catch `orders.created` and `orders.updated`).
4. **Headers Exchange**: Routes based on message headers rather than the routing key.

---

## Study Case: Using a Fanout Exchange in Spring Boot

Let's evolve the previous Order system. Now, when an order is created, we want **two** services to react to it: the `Inventory-Service` (to update stock) and a new `Billing-Service` (to process payment).

We will use a **Fanout Exchange** to broadcast the message to both queues.

### 1. Spring Boot Configuration (Producer side)

In the `Order-Service`, we no longer declare a Queue. Instead, we declare a `FanoutExchange`.

```java
package demo.rabbit.orderservice.config;

import org.springframework.amqp.core.FanoutExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQFanoutConfig {

    public static final String EXCHANGE_NAME = "order_fanout_exchange";
    
    @Bean
    public FanoutExchange fanoutExchange() {
        return new FanoutExchange(EXCHANGE_NAME);
    }
}
```

### 2. Message Sender (Producer)

The producer now pushes messages to the **Exchange**, completely unaware of who will eventually consume them or how many consuming queues exist.

```java
package demo.rabbit.orderservice.service;

import demo.rabbit.orderservice.config.RabbitMQFanoutConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void broadcastOrder(String message) {
        // For a Fanout Exchange, the routingKey is ignored, so we pass an empty string ""
        rabbitTemplate.convertAndSend(RabbitMQFanoutConfig.EXCHANGE_NAME, "", message);
        System.out.println(" [x] Broadcasted '" + message + "' to the exchange.");
    }
}
```

### 3. Queue Creation and Bindings (Consumer side)

In a microservice architecture, each consumer should declare its own queue, declare the exchange it relies on, and bind them together. This guarantees that if the consumer boots up first, the exchange and queue exist.

**Inventory-Service Configuration:**
```java
package demo.rabbit.inventoryservice.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InventoryRabbitConfig {

    public static final String QUEUE_NAME = "inventory_queue";

    @Bean
    public Queue inventoryQueue() {
        return new Queue(QUEUE_NAME);
    }

    @Bean
    public FanoutExchange fanoutExchange() {
         return new FanoutExchange("order_fanout_exchange");
    }

    // Bind our specific inventory queue to the Fanout Exchange
    @Bean
    public Binding binding(Queue inventoryQueue, FanoutExchange fanoutExchange) {
        return BindingBuilder.bind(inventoryQueue).to(fanoutExchange);
    }
}
```

**Billing-Service Configuration:**
```java
package demo.rabbit.billingservice.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BillingRabbitConfig {

    public static final String QUEUE_NAME = "billing_queue";

    @Bean
    public Queue billingQueue() {
        return new Queue(QUEUE_NAME);
    }

    @Bean
    public FanoutExchange fanoutExchange() {
         return new FanoutExchange("order_fanout_exchange");
    }

    // Bind our specific billing queue to the Fanout Exchange
    @Bean
    public Binding binding(Queue billingQueue, FanoutExchange fanoutExchange) {
        return BindingBuilder.bind(billingQueue).to(fanoutExchange);
    }
}
```

### 4. Writing the Listeners (Consumers)

Now, each service just listens to its own dedicated queue. Because both queues are bound to `order_fanout_exchange`, RabbitMQ will automatically replicate the message into both queues.

**Inventory-Service Listener:**
```java
package demo.rabbit.inventoryservice.service;

import demo.rabbit.inventoryservice.config.InventoryRabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class OrderConsumer {

    @RabbitListener(queues = InventoryRabbitConfig.QUEUE_NAME)
    public void receiveOrder(String message) {
        System.out.println(" [Inventory] Deducting stock for: " + message);
    }
}
```

**Billing-Service Listener:**
```java
package demo.rabbit.billingservice.service;

import demo.rabbit.billingservice.config.BillingRabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class BillingConsumer {

    @RabbitListener(queues = BillingRabbitConfig.QUEUE_NAME)
    public void processPayment(String message) {
        System.out.println(" [Billing] Charging payment for: " + message);
    }
}
```

### Summary of the Flow
1. An order arrives at the `Order-Service` (Producer).
2. The producer publishes the message to the `order_fanout_exchange`.
3. The exchange checks its bindings and sees two queues attached to it: `inventory_queue` and `billing_queue`.
4. It copies the message and deposits it into both queues.
5. The `Inventory-Service` and `Billing-Service` consume their respective queues simultaneously. Note that if one service is slow or down, the other will still receive and process the message instantly!
