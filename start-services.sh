#!/bin/bash

echo "Starting all Spring Boot Microservices..."

# Service 1 - User Service
echo "Starting Eureka Service on port 8761..."
cd ./eureka-service
mvn spring-boot:run &
USER_SERVICE_PID=$!
cd ..

# Service 2 - Order Service
echo "Starting Gateway Service on port 8080..."
cd ./gateway-service
mvn spring-boot:run &
ORDER_SERVICE_PID=$!
cd ..

# Service 3 - Product Service
echo "Starting Auth Service on port 8081..."
cd ./auth-service
mvn spring-boot:run &
PRODUCT_SERVICE_PID=$!
cd ..

# Service 4 - API Gateway (agar hai toh)
echo "Starting API Gateway on port 8082..."
cd ./employee-service
mvn spring-boot:run &
GATEWAY_PID=$!
cd ..

echo "Starting Client Service on port 8083..."
cd ./client-service
mvn spring-boot:run &
GATEWAY_PID=$!
cd ..

echo "Starting Client Service on port 8084..."
cd ./lead-service
mvn spring-boot:run &
GATEWAY_PID=$!
cd ..

echo "Starting Client Service on port 8085..."
cd ./project-service
mvn spring-boot:run &
GATEWAY_PID=$!
cd ..

echo "Starting Client Service on port 8086..."
cd ./chat-service
mvn spring-boot:run &
GATEWAY_PID=$!
cd ..

echo "Starting Client Service on port 8087.."
cd ./finance-servic
mvn spring-boot:run &
GATEWAY_PID=$!
cd ..

echo "=========================================="
echo "All Spring Boot services are starting..."
echo "User Service PID: $USER_SERVICE_PID"
echo "Order Service PID: $ORDER_SERVICE_PID"
echo "Product Service PID: $PRODUCT_SERVICE_PID"
echo "API Gateway PID: $GATEWAY_PID"
echo "=========================================="
echo "Press Ctrl+C to stop all services"

# Cleanup on exit
trap 'echo "Stopping all services..."; kill $USER_SERVICE_PID $ORDER_SERVICE_PID $PRODUCT_SERVICE_PID $GATEWAY_PID; exit' INT
wait