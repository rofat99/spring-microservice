# API Gateway

A production-ready API Gateway built with Spring Cloud Gateway that provides routing, security, resilience, and monitoring capabilities for microservices.

## Features

### 🔐 Security
- **JWT Authentication**: Token-based authentication for protected endpoints
- **CORS Configuration**: Cross-origin resource sharing support
- **Request Validation**: Input validation and sanitization

### 🛡️ Resilience
- **Circuit Breaker**: Resilience4j integration to prevent cascading failures
- **Retry Mechanism**: Automatic retry with exponential backoff
- **Fallback Responses**: Graceful degradation when services are unavailable
- **Rate Limiting**: Redis-based rate limiting to prevent abuse

### 📊 Monitoring & Observability
- **Request/Response Logging**: Comprehensive logging with correlation IDs
- **Metrics**: Prometheus metrics integration
- **Health Checks**: Actuator endpoints for health monitoring
- **Distributed Tracing**: Request tracing across services

### 🚦 Routing
- **Service Discovery**: Eureka client integration
- **Load Balancing**: Client-side load balancing
- **Path Rewriting**: URL path manipulation
- **Header Manipulation**: Request/response header modification

## Architecture

```
Client Request
    ↓
API Gateway (Port 8080)
    ├── Authentication Filter (JWT)
    ├── Logging Filter (Correlation ID)
    ├── Rate Limiter
    ├── Circuit Breaker
    └── Routing
        ├── Customer Service (Port 8081)
        └── Order Service (Port 8082)
```

## Configuration

### Application Properties

Key configurations in `application.yml`:

- **Server Port**: 8080
- **Eureka**: Service discovery integration
- **Redis**: Rate limiting (default: localhost:6379)
- **JWT**: Token configuration
- **Circuit Breaker**: Resilience4j settings
- **Actuator**: Monitoring endpoints

### Routes

#### Customer Service
- **Path**: `/api/customers/**`
- **Target**: `lb://customer-service`
- **Features**: Circuit breaker, rate limiting, retry

#### Order Service
- **Path**: `/api/orders/**`
- **Target**: `lb://order-service`
- **Features**: Circuit breaker, rate limiting, retry

#### Authentication
- **Path**: `/api/auth/**`
- **Endpoints**:
  - `POST /api/auth/login` - Generate JWT token
  - `POST /api/auth/validate` - Validate token

## Usage

### 1. Start Dependencies

```bash
# Start Redis (required for rate limiting)
redis-server

# Start Eureka Discovery Server
cd discovery-server
mvn spring-boot:run
```

### 2. Start API Gateway

```bash
cd api-gateway
mvn spring-boot:run
```

### 3. Authentication

#### Login to get JWT token:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin123"
  }'
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "message": "Login successful",
  "success": true
}
```

#### Use token for protected endpoints:

```bash
curl -X GET http://localhost:8080/api/orders \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### 4. Access Services

#### Customer Service (Public):
```bash
# Get all customers
curl http://localhost:8080/api/customers

# Get customer by ID
curl http://localhost:8080/api/customers/1

# Create customer
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"name": "John Doe", "email": "john@example.com"}'
```

#### Order Service (Protected):
```bash
# Get all orders (requires JWT)
curl http://localhost:8080/api/orders \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"

# Create order (requires JWT)
curl -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"customerId": 1, "product": "Product Name", "quantity": 2}'
```

## Monitoring

### Actuator Endpoints

- **Health**: `http://localhost:8080/actuator/health`
- **Metrics**: `http://localhost:8080/actuator/metrics`
- **Prometheus**: `http://localhost:8080/actuator/prometheus`
- **Gateway Routes**: `http://localhost:8080/actuator/gateway/routes`

### Circuit Breaker Status

Check circuit breaker health:
```bash
curl http://localhost:8080/actuator/health
```

## Rate Limiting

Rate limiting is configured per route:
- **Replenish Rate**: 10 requests per second
- **Burst Capacity**: 20 requests
- **Key Resolver**: IP address based

When rate limit is exceeded, you'll receive:
```json
{
  "error": "Too Many Requests",
  "status": 429
}
```

## Circuit Breaker

Circuit breaker configuration:
- **Sliding Window Size**: 10 requests
- **Failure Rate Threshold**: 50%
- **Wait Duration**: 10 seconds
- **Minimum Calls**: 5

When circuit is open, fallback response is returned:
```json
{
  "error": "Service Unavailable",
  "message": "Customer service is temporarily unavailable. Please try again later.",
  "timestamp": "2024-01-01T12:00:00",
  "status": 503
}
```

## Default Users

For testing purposes, the following users are configured:

| Username | Password | Roles |
|----------|----------|-------|
| admin    | admin123 | ADMIN, USER |
| user     | user123  | USER |

**Note**: In production, replace this with a proper user service and database.

## Environment Variables

```bash
# JWT Secret (optional, defaults to a development key)
export JWT_SECRET=your-secret-key-here

# Redis Configuration (optional)
export REDIS_HOST=localhost
export REDIS_PORT=6379
```

## Dependencies

- Spring Cloud Gateway
- Spring Cloud Netflix Eureka Client
- Resilience4j (Circuit Breaker)
- Redis (Rate Limiting)
- JJWT (JWT Authentication)
- Spring Boot Actuator (Monitoring)
- Micrometer Prometheus (Metrics)

## Production Considerations

1. **Security**:
   - Use strong JWT secret (at least 256 bits)
   - Implement proper user authentication service
   - Enable HTTPS
   - Configure CORS with specific origins

2. **Performance**:
   - Configure Redis cluster for high availability
   - Tune circuit breaker thresholds
   - Adjust rate limiting based on traffic patterns
   - Enable response caching where appropriate

3. **Monitoring**:
   - Set up Prometheus and Grafana
   - Configure alerting rules
   - Monitor circuit breaker states
   - Track API response times

4. **Scalability**:
   - Run multiple gateway instances behind a load balancer
   - Use Redis cluster for distributed rate limiting
   - Configure service discovery properly

## Troubleshooting

### Redis Connection Issues
If rate limiting doesn't work, ensure Redis is running:
```bash
redis-cli ping
```

### Service Discovery Issues
Check Eureka registration:
```bash
curl http://localhost:8761/eureka/apps
```

### Circuit Breaker Not Working
Verify Resilience4j configuration in `application.yml` and check actuator health endpoint.

## License

This project is part of a microservices learning project.

