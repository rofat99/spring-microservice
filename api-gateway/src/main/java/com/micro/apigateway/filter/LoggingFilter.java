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

import java.util.UUID;

@Slf4j
@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID = "X-Correlation-Id";
    private static final String GATEWAY_REQUEST_ID = "X-Gateway-Request-Id";
    private static final String GATEWAY_RESPONSE_TIME = "X-Gateway-Response-Time";
    private static final String START_TIME = "startTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // Generate or use existing correlation ID
        String existingCorrelationId = request.getHeaders().getFirst(CORRELATION_ID);
        final String correlationId = (existingCorrelationId == null || existingCorrelationId.isEmpty()) 
                ? UUID.randomUUID().toString() 
                : existingCorrelationId;
        
        // Generate gateway request ID
        final String gatewayRequestId = UUID.randomUUID().toString();
        
        // Store start time
        final long startTime = System.currentTimeMillis();
        exchange.getAttributes().put(START_TIME, startTime);
        
        // Add headers to request
        ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                .header(CORRELATION_ID, correlationId)
                .header(GATEWAY_REQUEST_ID, gatewayRequestId)
                .build();
        
        // Log incoming request
        log.info("Incoming request: {} {} from {} | Correlation ID: {} | Gateway Request ID: {}", 
                request.getMethod(), 
                request.getURI().getPath(),
                request.getRemoteAddress(),
                correlationId,
                gatewayRequestId);
        
        return chain.filter(exchange.mutate().request(modifiedRequest).build())
                .then(Mono.fromRunnable(() -> {
                    ServerHttpResponse response = exchange.getResponse();
                    Long startTimeAttr = exchange.getAttribute(START_TIME);
                    
                    if (startTimeAttr != null) {
                        long duration = System.currentTimeMillis() - startTimeAttr;
                        log.info("Outgoing response: {} {} | Status: {} | Duration: {}ms | Correlation ID: {}", 
                                request.getMethod(),
                                request.getURI().getPath(),
                                response.getStatusCode(),
                                duration,
                                correlationId);
                        
                        // Add response headers if not committed and headers are mutable
                        try {
                            if (!response.isCommitted()) {
                                response.getHeaders().add(GATEWAY_RESPONSE_TIME, String.valueOf(duration));
                                response.getHeaders().add(CORRELATION_ID, correlationId);
                                response.getHeaders().add(GATEWAY_REQUEST_ID, gatewayRequestId);
                            }
                        } catch (UnsupportedOperationException e) {
                            // Headers are read-only, skip adding headers
                            log.debug("Could not add response headers: {}", e.getMessage());
                        }
                    }
                }));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}

