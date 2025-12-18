package com.micro.apigateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID = "X-Correlation-Id";
    private static final String START_TIME = "startTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // Generate or use existing correlation ID
        String existingCorrelationId = request.getHeaders().getFirst(CORRELATION_ID);
        final String correlationId = (existingCorrelationId == null || existingCorrelationId.isEmpty()) 
                ? UUID.randomUUID().toString() 
                : existingCorrelationId;
        
        // Add correlation ID to request headers
        ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                .header(CORRELATION_ID, correlationId)
                .build();
        
        // Store start time
        exchange.getAttributes().put(START_TIME, Instant.now());
        
        // Log incoming request
        log.info("Incoming request: {} {} from {} | Correlation ID: {}", 
                request.getMethod(), 
                request.getURI().getPath(),
                request.getRemoteAddress(),
                correlationId);
        
        return chain.filter(exchange.mutate().request(modifiedRequest).build())
                .then(Mono.fromRunnable(() -> {
                    ServerHttpResponse response = exchange.getResponse();
                    Instant startTime = exchange.getAttribute(START_TIME);
                    
                    if (startTime != null) {
                        Duration duration = Duration.between(startTime, Instant.now());
                        log.info("Outgoing response: {} {} | Status: {} | Duration: {}ms | Correlation ID: {}", 
                                request.getMethod(),
                                request.getURI().getPath(),
                                response.getStatusCode(),
                                duration.toMillis(),
                                correlationId);
                    }
                    
                    // Add correlation ID to response headers
                    response.getHeaders().add(CORRELATION_ID, correlationId);
                }));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}

