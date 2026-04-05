# RabbitMQ Spring Boot Study Case

Welcome to the RabbitMQ study case! This project serves as a hands-on learning environment for integrating RabbitMQ with Java and Spring Boot. 

It is divided into practical, step-by-step guides that cover everything from basic queue messaging to advanced routing using exchanges.

---

## 📚 Study Guides

We have organized the learning materials into incremental study guides:

1. **[Part 1: Basic Queue Messaging](./study-guide/rabbitmq-study-case.md)**
   Learn the fundamentals of RabbitMQ. This guide walks you through building a simple Order Producer and Inventory Consumer communicating through a direct Queue.

2. **[Part 2: Understanding Exchanges (Pub/Sub)](./study-guide/rabbitmq-exchanges-guide.md)**
   Take your architecture to the next level. Learn how to decouple your services and broadcast a single message to multiple queues using a Fanout Exchange, involving the Inventory and Billing services simultaneously.

---

## 🚀 Getting Started

### Prerequisites
To run the examples in this project, you will need:
- **Java 17+** installed.
- **Maven** or **Gradle** (depending on how you initialized your Spring Boot modules).
- **Docker** to run the RabbitMQ server locally.

### 1. Start RabbitMQ locally

We strongly recommend running RabbitMQ via Docker. This command sets up the broker and exposes the Management UI:

```bash
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```
- **AMQP Protocol Port:** `5672`
- **Management UI Port:** `15672`

Once running, you can open the dashboard in your browser:
**URL:** [http://localhost:15672](http://localhost:15672)  
**Username:** `guest`  
**Password:** `guest`

### 2. Follow the Guides
Begin with **[Part 1](./study-guide/rabbitmq-study-case.md)** to scaffold your `Order-Service` and `Inventory-Service` applications, and then move on to **[Part 2](./study-guide/rabbitmq-exchanges-guide.md)** to add the `Billing-Service` and configure the Exchange!
