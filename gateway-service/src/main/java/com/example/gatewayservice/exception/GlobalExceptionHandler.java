package com.example.gatewayservice.exception;

import com.example.shared.model.ErrorResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
@Order(-2)
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.BAD_GATEWAY);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        ErrorResponse body = new ErrorResponse(HttpStatus.BAD_GATEWAY.value(), "Bad Gateway", ex.getMessage());
        try {
            String payload = objectMapper.writeValueAsString(body);
            return response.writeWith(Mono.just(response.bufferFactory().wrap(payload.getBytes(StandardCharsets.UTF_8))));
        } catch (JsonProcessingException e) {
            return response.writeWith(Mono.just(response.bufferFactory().wrap("{\"status\":502,\"error\":\"Bad Gateway\",\"message\":\"Gateway error\"}".getBytes(StandardCharsets.UTF_8))));
        }
    }
}
