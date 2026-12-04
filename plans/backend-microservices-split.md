# Backend microservices split plan

Machine-readable plan for other models. JSON below is the source of truth.

```json
{
  "plan_id": "shop-backend-microservices-split",
  "title": "Split Spring Boot monolith into microservices with API Gateway",
  "language": "en",
  "scope": "backend-only",
  "current_state": {
    "style": "modular monolith",
    "stack": {
      "runtime": "Java 21",
      "framework": "Spring Boot 3.4.13",
      "orm": "Spring Data JPA + Hibernate",
      "migrations": "Liquibase",
      "security": "Spring Security + JWT (jjwt 0.12.6)",
      "cache_and_cart": "Redis 7",
      "db": "single PostgreSQL 16 schema shop",
      "docs": "springdoc OpenAPI",
      "ops": "Actuator + docker-compose single backend:8080"
    },
    "public_api_prefixes": [
      "/api/v1/auth",
      "/api/v1/profile",
      "/api/v1/products",
      "/api/v1/products/filters",
      "/api/v1/products/{productId}/reviews",
      "/api/v1/categories",
      "/api/v1/cart",
      "/api/v1/favorites",
      "/api/v1/orders",
      "/api/v1/admin/users",
      "/api/v1/admin/products",
      "/api/v1/admin/categories",
      "/api/v1/admin/orders",
      "/api/v1/admin/reviews"
    ],
    "security_rules": {
      "permit_all": [
        "POST /api/v1/auth/login",
        "POST /api/v1/auth/register",
        "POST /api/v1/auth/refresh",
        "GET /api/v1/products/**",
        "GET /api/v1/categories/**",
        "GET /swagger-ui/**",
        "GET /v3/api-docs/**",
        "/actuator/**"
      ],
      "admin_role": "/api/v1/admin/**",
      "authenticated": "everything else"
    },
    "tables": [
      "users",
      "saved_addresses",
      "categories",
      "products",
      "favorites",
      "reviews",
      "orders",
      "order_items"
    ],
    "redis_usage": [
      "cart:{userId} hash productId->qty TTL 30d",
      "spring cache prefix shop:"
    ],
    "hard_couplings": [
      "OrderService decrements Product.stock in same DB transaction then clears Redis cart",
      "CartService FavoriteService ReviewService read ProductRepository",
      "JwtAuthenticationFilter loads UserDetails from UserRepository on every request",
      "FileStorageService local disk volume product-uploads",
      "ReviewRatingScheduler writes product rating aggregates",
      "OrderItem stores product snapshots but still FK to products and users"
    ]
  },
  "target_architecture": {
    "event_bus": {
      "tech": "Apache Kafka",
      "why_kafka_over_rabbit": "нужен durable log для outbox/saga-компенсаций и возможность replay при добавлении новых consumer'ов (например будущей analytics-service), а не просто fire-and-forget очередь",
      "topics": [
        {"name": "order.events", "producers": ["order-service"], "events": ["OrderCreated", "OrderStockReserveRequested", "OrderConfirmed", "OrderCancelled", "OrderCompensationRequested"]},
        {"name": "catalog.stock.events", "producers": ["catalog-service"], "events": ["StockReserved", "StockReserveFailed", "StockReleased"]},
        {"name": "review.events", "producers": ["review-service"], "events": ["ReviewApproved", "ReviewRejected", "ReviewDeleted"]},
        {"name": "*.dlq", "purpose": "dead-letter для событий, которые consumer не смог обработать после retry"}
        ],
      "delivery_pattern": "transactional outbox: сервис пишет событие в свою outbox-таблицу в той же транзакции, что и бизнес-изменение; отдельный relay (Debezium CDC либо polling publisher) публикует в Kafka",
      "consumer_guarantees": "at-least-once + идемпотентные обработчики (unique event_id, дедупликация по нему в consumer'е)"
    }
    "style": "synchronous HTTP via API Gateway plus async events for eventual consistency",
    "gateway": {
      "name": "api-gateway",
      "recommended_tech": "Spring Cloud Gateway",
      "listen": ":8080",
      "responsibilities": [
        "single public entry for frontend",
        "path-based routing to services",
        "CORS moved from SecurityConfig",
        "JWT signature validation without user DB",
        "propagate X-User-Id X-User-Email X-User-Roles",
        "rate limit auth and cart",
        "request id tracing headers",
        "aggregate OpenAPI"
      ],
      "routes": [
        {"id": "auth", "predicates": ["/api/v1/auth/**"], "uri": "lb://user-service"},
        {"id": "profile", "predicates": ["/api/v1/profile/**"], "uri": "lb://user-service"},
        {"id": "admin-users", "predicates": ["/api/v1/admin/users/**"], "uri": "lb://user-service"},
        {"id": "catalog-products", "predicates": ["/api/v1/products/**"], "uri": "lb://catalog-service"},
        {"id": "catalog-categories", "predicates": ["/api/v1/categories/**", "/api/v1/admin/categories/**", "/api/v1/admin/products/**"], "uri": "lb://catalog-service"},
        {"id": "reviews", "predicates": ["/api/v1/products/*/reviews/**", "/api/v1/admin/reviews/**"], "uri": "lb://review-service"},
        {"id": "cart", "predicates": ["/api/v1/cart/**"], "uri": "lb://cart-service"},
        {"id": "favorites", "predicates": ["/api/v1/favorites/**"], "uri": "lb://cart-service"},
        {"id": "orders", "predicates": ["/api/v1/orders/**", "/api/v1/admin/orders/**"], "uri": "lb://order-service"},
        {"id": "media", "predicates": ["/uploads/**"], "uri": "lb://media-service"}
      ],
      "rate_limiting": {
        "tier_strict": {
          "targets": ["/api/v1/auth/login", "/api/v1/auth/register", "/api/v1/auth/refresh"],
          "why": "brute-force / credential stuffing, цена атаки высокая",
          "limit_example": "5-10 req/min per IP+account"
        },
        "tier_moderate": {
          "targets": ["/api/v1/cart/**", "/api/v1/orders/** (POST)", "/api/v1/favorites/**", "/api/v1/products/*/reviews/** (POST)"],
          "why": "пишущие операции от имени пользователя, могут использоваться для спама/абьюза (fake orders, review bombing)",
          "limit_example": "20-60 req/min per user"
        },
        "tier_light_or_none": {
          "targets": ["/api/v1/products/** (GET)", "/api/v1/categories/** (GET)"],
          "why": "публичный read-heavy трафик, каталог должен быть быстрым и доступным; здесь важнее кэширование (Redis/CDN), чем rate limit — агрессивный лимит просто ухудшит SEO-краулинг и обычных пользователей",
          "recommendation": "либо очень высокий лимит (защита от DDoS, не от обычных юзеров), либо полагаться на CDN/edge-caching"
        },
        "admin_endpoints": {
          "targets": ["/api/v1/admin/**"],
          "recommendation": "rate limit не приоритет — эти эндпоинты и так за ролью admin; важнее сетевые ограничения (IP allowlist / VPN) на уровне gateway или инфраструктуры, чем per-request лимит"
        }
      }
    },
    "services": [
      {
        "id": "user-service",
        "owns": ["users", "saved_addresses"],
        "code_to_move": ["AuthController", "AuthService", "JwtService issue refresh", "ProfileController", "ProfileService", "AdminUserController", "AdminUserService", "CustomUserDetailsService", "AdminBootstrapRunner", "UserRepository", "SavedAddressRepository"],
        "db": "shop_users"
      },
      {
        "id": "catalog-service",
        "owns": ["categories", "products"],
        "code_to_move": ["ProductController", "AdminProductController", "CategoryController", "AdminCategoryController", "ProductFilterController", "ProductService", "CategoryService", "ProductFilterService", "ProductAttributeValidator", "SearchNormalizer"],
        "db": "shop_catalog",
        "internal_api": ["GET /internal/products/{id}", "POST /internal/products/reserve-stock", "POST /internal/products/release-stock"]
      },
      {
        "id": "cart-service",
        "owns": ["favorites", "redis carts"],
        "code_to_move": ["CartController", "CartService", "FavoriteController", "FavoriteService"],
        "db": "shop_cart"
      },
      {
        "id": "order-service",
        "owns": ["orders", "order_items"],
        "code_to_move": ["OrderController", "AdminOrderController", "OrderService", "OrderMapper", "OrderStatus"],
        "db": "shop_orders",
        "saga_checkout": ["reserve stock in catalog", "persist order snapshots", "clear cart", "compensate release-stock on failure"]
      },
      {
        "id": "review-service",
        "owns": ["reviews"],
        "code_to_move": ["ReviewController", "AdminReviewController", "ReviewService", "ReviewRatingScheduler"],
        "db": "shop_reviews",
        "events_out": ["ReviewApproved", "ReviewRejected", "ReviewDeleted"]
      },
      {
        "id": "media-service",
        "storage": {
          "current": "local disk volume product-uploads (dev-only)",
          "revisit_before_prod": true,
          "reason": "локальный volume не переживёт горизонтальное масштабирование media-service и репликацию между нодами; менять на S3-совместимое (MinIO/S3) нужно до первого прод-деплоя, не раньше"
      }
}
    ]
  },
  "steps": [
    {
      "id": 1,
      "title": "Prepare modular monolith boundaries",
      "actions": [
        "Group packages by domain user catalog cart order review media",
        "Forbid cross-domain repository injection",
        "Extract jwt-common and problem-details",
        "Add integration tests for checkout cart reviews auth"
      ]
    },
    {
      "id": 2,
      "title": "Introduce API Gateway in front of monolith",
      "actions": [
        "Add Spring Cloud Gateway on 8080",
        "Move CORS and JWT validation to gateway",
        "Monolith internal 8081",
        "Forward X-User-Id X-User-Email X-User-Roles"
      ]
    },
    {
      "id": 3,
      "title": "Split databases logically",
      "actions": [
        "Create schemas shop_users shop_catalog shop_cart shop_orders shop_reviews",
        "Split Liquibase changelogs",
        "Replace cross-domain FKs with logical IDs keep order item snapshots"
      ]
    },
    {
      "id": 4,
      "title": "Extract user-service",
      "actions": [
        "Move auth profile admin users",
        "Gateway routes those paths",
        "Monolith trusts gateway headers and stops loading UserRepository in filter"
      ]
    },
    {
      "id": 5,
      "title": "Extract catalog-service and media-service",
      "actions": [
        "Move products categories filters admin catalog",
        "Move uploads to media-service",
        "Expose internal stock reserve release"
      ]
    },
    {
      "id": 6,
      "title": "Extract cart-service including favorites",
      "actions": [
        "Move Redis cart and favorites",
        "Batch-load products from catalog"
      ]
    },
    {
      "id": 7,
      "title": "Extract order-service with checkout saga (Kafka-based)",
      "actions": [
        "Move orders",
        "order-service публикует OrderStockReserveRequested в order.events",
        "catalog-service consumer резервирует сток атомарным UPDATE ... WHERE stock >= qty, публикует StockReserved /   StockReserveFailed",
        "order-service по StockReserved подтверждает заказ и чистит корзину, по StockReserveFailed — отменяет заказ",
        "outbox-таблица + relay в обоих сервисах (order-service, catalog-service) с самого начала шага",
        "идемпотентные consumer'ы: дедупликация по event_id"
        ]
      },
{
  "id": 8,
  "title": "Extract review-service",
  "actions": [
    "Move reviews",
    "review-service публикует ReviewApproved/Rejected/Deleted через outbox в review.events",
    "catalog-service consumer обновляет product rating aggregate асинхронно (а не прямой записью)",
    "явно заложить окно неконсистентности рейтинга (секунды) — не блокирующее для UX"
  ]
},
{
  "id": 9,
  "title": "Platform hardening",
  "actions": [
    "Per-service health metrics tracing Liquibase",
    "JWKS internal auth",
    "Kafka: настроить DLQ, мониторинг consumer lag, схемы событий (Avro/JSON Schema + registry, если понадобится совместимость версий)",
    "Remove monolith from docker-compose"
  ]
}
  ],
  "data_ownership_matrix": [
    {"entity": "User", "owner": "user-service"},
    {"entity": "SavedAddress", "owner": "user-service"},
    {"entity": "Category", "owner": "catalog-service"},
    {"entity": "Product", "owner": "catalog-service"},
    {"entity": "Cart", "owner": "cart-service"},
    {"entity": "Favorite", "owner": "cart-service"},
    {"entity": "Order", "owner": "order-service"},
    {"entity": "Review", "owner": "review-service"}
  ],
  "risks": [
    {"risk": "Distributed checkout stock race", "mitigation": "atomic reserve UPDATE WHERE stock >= qty plus compensate"},
    {"risk": "JWT filter hits DB every request", "mitigation": "stateless JWT at gateway"},
    {"risk": "FK split", "mitigation": "order item snapshots already exist"},
    {"risk": "N+1 cart to catalog", "mitigation": "batch GET /internal/products?ids="},
    {"risk": "Local uploads", "mitigation": "media-service shared volume or S3"}
  ],
  "non_goals": [
    "Do not change frontend except gateway base URL",
    "Do not share one JPA persistence unit across services"
  ],
  "implementation_hints_for_other_models": {
    "keep_api_paths_stable": true,
    "preferred_gateway": "spring-cloud-starter-gateway",
    "source_root": "backend/src/main/java/org/ledanbio/shop"
  }
}
```

```mermaid
flowchart LR
  Client --> GW[api-gateway]
  GW --> US[user-service]
  GW --> CS[catalog-service]
  GW --> CART[cart-service]
  GW --> OS[order-service]
  GW --> RS[review-service]
  GW --> MS[media-service]
  OS --> CS
  CART --> CS
  OS --> CART
  RS -.->|rating events| CS
```
