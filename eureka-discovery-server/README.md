# Eureka Discovery Server

## Overview
This project provides a Spring Boot 3 Eureka Discovery Server with service registration, service discovery, and health monitoring support.

## Run Locally
1. Open a terminal in this directory.
2. Run:
   ```bash
   mvn spring-boot:run
   ```
3. Open the dashboard at:
   ```text
   http://localhost:8761
   ```

## Health Endpoint
- Health: http://localhost:8761/actuator/health

## Notes
- Service registration is disabled for the Eureka server itself.
- Other services can register to this server using `http://localhost:8761/eureka/`.
