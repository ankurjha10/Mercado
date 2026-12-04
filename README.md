<div align="center">

# 🛒 Mercado

### A Production-Ready Multi-Seller E-Commerce Backend Built with Spring Boot

<p>
  <strong>Java 21 • Spring Boot 3 • PostgreSQL 17 • Redis • Flyway • JWT • Cloudinary • Docker • Nginx</strong>
</p>

<p>
  Mercado is a multi-seller e-commerce backend platform supporting <strong>Customers</strong>, <strong>Sellers</strong>, and <strong>Administrators</strong>.
  It implements stateless JWT authentication, method- and route-level RBAC, Redis caching, Flyway schema migrations,
  Cloudinary product image storage, Spring Boot Actuator observability, and containerized deployment behind Nginx.
</p>

</div>

---

## 📖 Overview

Mercado provides end-to-end backend REST APIs for a multi-vendor marketplace:
- **Customers** can register, manage their profile and multiple shipping addresses, browse/search/filter products, save items to a wishlist, manage their cart, place/cancel orders, submit return/refund requests, and post product reviews & ratings.
- **Sellers** can register and complete their store profile, get verified by an admin, manage products and upload multiple product images to Cloudinary, view their own products and orders, and update fulfillment statuses.
- **Administrators** can manage categories, verify/unverify sellers, activate/suspend users, view platform orders, moderate products/reviews, and process customer return/refund requests.

---

## ✨ Complete Features List

### 🔐 1. Authentication & Security
1. **Customer & Seller Registration** — Public registration for `CUSTOMER` and `SELLER` accounts (`POST /api/auth/register`).
2. **Admin Self-Registration Protection** — Blocks public registration attempts with `role: ADMIN` (`403 Forbidden`).
3. **Automatic Seller Onboarding** — Registering with `role: SELLER` automatically creates an unverified seller profile ready for onboarding.
4. **Flexible Login** — Authenticate via username, email, or phone number (`POST /api/auth/login`) returning a signed JWT token.
5. **Stateless JWT Authentication** — Request filtering via `JwtAuthFilter` using HMAC-SHA JWT verification.
6. **Account Status Enforcement in JWT** — Deactivated/suspended user accounts (`isActive = false`) are immediately rejected by `JwtAuthFilter` even with an unexpired token.
7. **BCrypt Password Hashing** — Secure password encoding using `BCryptPasswordEncoder`.
8. **Dual-Layer RBAC** — Route-level rules in `SecurityConfig` combined with `@EnableMethodSecurity` (`@PreAuthorize`) across controllers.
9. **Resource Ownership & IDOR Protection** — Strict ownership checks on addresses, cart items, orders, reviews, wishlist items, seller profiles, and seller products.
10. **Standardized Error Responses** — Unified `GlobalExceptionHandler` handling `ResponseStatusException`, `@Valid` field validation errors, `AccessDeniedException`, `BadCredentialsException`, `DisabledException`, and `DataIntegrityViolationException`.

---

### 👤 2. Customer Profile Management
11. **View Profile** — Retrieve authenticated user details (`GET /api/profile`).
12. **Update Profile** — Update display name, email, and phone number with uniqueness validation (`PUT /api/profile`).
13. **Change Password** — Verify current password and update to a new BCrypt-hashed password (`PATCH /api/profile/password`).
14. **Deactivate Account** — Soft-deactivate the authenticated user account (`DELETE /api/profile`).

---

### 📍 3. Address Book Management
15. **List Addresses** — Retrieve all saved shipping addresses for the logged-in customer (`GET /api/address`).
16. **Get Single Address** — Fetch a specific address with ownership check (`GET /api/address/{addressId}`).
17. **Create Address** — Add a new shipping address; automatically marks the first address as default (`POST /api/address`).
18. **Update Address** — Edit an existing address and optionally switch default status (`PUT /api/address/{addressId}`).
19. **Set Default Address** — Promote any owned address to default while clearing the previous default (`PATCH /api/address/{addressId}/default`).
20. **Delete Address** — Delete an owned address while preventing deletion (`409 Conflict`) if referenced by existing orders (`DELETE /api/address/{addressId}`).

---

### 🗂️ 4. Category Management
21. **List All Categories** — Public cached list of all product categories (`GET /api/categories/all-categories`).
22. **Get Category by ID / Name** — Public cached category details including associated product IDs (`GET /api/categories/id/{id}`, `GET /api/categories/name/{name}`).
23. **Create Category** — Admin-only creation with duplicate name validation and cache eviction (`POST /api/categories`).
24. **Update Category** — Admin-only partial update that evicts category and product caches (`PATCH /api/categories/id/{id}`).
25. **Delete Category** — Admin-only deletion with cache eviction (`DELETE /api/categories/id/{id}`).

---

### 🛍️ 5. Product Catalog, Search, Filtering & Images
26. **Paginated & Sortable Product Listing** — Browse products with `page`, `size`, and `sort` support (`GET /api/products`).
27. **Keyword Search** — Case-insensitive search across product names and descriptions (`GET /api/products?keyword=...` and `GET /api/products/search?q=...`).
28. **Multi-Criteria Filtering** — Filter products by `categoryId`, `categoryName`, `sellerId`, `minPrice`, `maxPrice`, and `inStock`.
29. **Category-Based Product Listing** — Paginated products for a specific category (`GET /api/products/category/{categoryId}`).
30. **Seller-Based Product Listing** — Public paginated storefront listing for a seller (`GET /api/products/seller/{sellerId}`).
31. **Product Details with Ratings & Images** — Cached product detail view with seller info, ordered gallery images, primary image URL, `averageRating`, and `reviewCount` (`GET /api/products/id/{id}`, `GET /api/products/name/{name}`).
32. **Create Product** — Verified-seller-only product creation (`POST /api/products` and `POST /api/products/add-product`).
33. **Update Product** — Owner-only partial product updates with cache eviction (`PATCH /api/products/id/{id}`).
34. **Delete Product** — Owner-only deletion with cleanup of dependent cart items, wishlist items, reviews, and Cloudinary images (`DELETE /api/products/id/{id}`).
35. **Multi-Image Upload (Cloudinary)** — Upload multiple images per product with display ordering and automatic primary image assignment (`POST /api/products/{productId}/images`).
36. **Product Image Retrieval** — Publicly fetch ordered gallery images for a product (`GET /api/products/{productId}/images`).
37. **Product Image Deletion** — Delete a specific image from Cloudinary & DB and promote the next image to primary if needed (`DELETE /api/products/{productId}/images/{imageId}`).

---

### ⭐ 6. Product Reviews & Ratings
38. **Public Review Summary & Paginated Reviews** — View average rating, total review count, and paginated customer reviews (`GET /api/reviews/product/{productId}`).
39. **Create Review** — Customers can submit a 1–5 star rating, title, and comment (enforces one review per customer per product) (`POST /api/reviews/product/{productId}`).
40. **Update Own Review** — Customers can edit their existing review (`PUT /api/reviews/{reviewId}`).
41. **Delete Review** — Customers can delete their own review, and Admins can moderate/delete any review (`DELETE /api/reviews/{reviewId}`).

---

### ❤️ 7. Wishlist Management
42. **View Wishlist** — Paginated wishlist items for the authenticated customer (`GET /api/wishlist`).
43. **Add to Wishlist** — Save a product to the wishlist while preventing duplicates (`POST /api/wishlist/{productId}`).
44. **Move Wishlist Item to Cart** — Add the saved product directly to the cart (with stock check) and remove it from the wishlist (`POST /api/wishlist/{productId}/move-to-cart`).
45. **Remove / Clear Wishlist** — Remove a specific item (`DELETE /api/wishlist/{productId}`) or clear the entire wishlist (`DELETE /api/wishlist`).

---

### 🛒 8. Shopping Cart
46. **Get My Cart** — Automatically initializes or returns the authenticated customer's cart with primary product images (`GET /api/cart`).
47. **Add to Cart** — Add items or increment quantities with real-time stock availability validation (`POST /api/cart/add`).
48. **Update Cart Item Quantity** — Update item quantity with ownership and stock validation (`PATCH /api/cart/items/{cartItemId}`).
49. **Remove Item / Clear Cart** — Remove a specific owned item (`DELETE /api/cart/remove/{cartItemId}`) or clear the cart (`DELETE /api/cart/clear`).

---

### 📦 9. Orders, Fulfillment & Return/Refund Request Workflow
50. **Order Checkout** — Converts cart items to an order, verifies shipping address ownership, deducts product stock, links each `OrderItem` to its `Seller` and initial status, calculates total amount, and clears the cart (`POST /api/orders/checkout`).
51. **Paginated Order History** — View customer orders sorted by placement date (`GET /api/orders`).
52. **Order Details** — Retrieve full order breakdown including item statuses, seller IDs, and formatted shipping address (`GET /api/orders/{orderId}`).
53. **Cancel Pending Order** — Customers can cancel `PENDING` orders, automatically restoring product stock and updating order/item/payment statuses (`DELETE /api/orders/{orderId}/cancel`).
54. **Submit Return / Refund Request** — Customers can request a return/refund with a reason for `DELIVERED` orders (`POST /api/orders/{orderId}/return`).
55. **Track Return Request Status** — Customers can check the status and admin decision note for their return request (`GET /api/orders/{orderId}/return`).

---

### 🏪 10. Seller Portal
56. **Create / Complete Seller Profile** — Onboard store name, description, logo URL, phone number, and GST number (`POST /api/seller/profile`).
57. **View Seller Profile** — Check store details and admin verification status even prior to approval (`GET /api/seller/profile`).
58. **Update Seller Profile** — Update store info with store name and GST uniqueness checks (`PUT /api/seller/profile`).
59. **Seller Product Listing** — View paginated list of all products owned by the logged-in seller (`GET /api/seller/products`).
60. **Seller Orders Listing** — View paginated orders containing the seller's products (`GET /api/seller/orders`).
61. **Update Order Fulfillment Status** — Verified sellers update status on their order items (`PROCESSING`, `SHIPPED`, `DELIVERED`, etc.) and automatically recompute overall order status (`PATCH /api/seller/orders/{orderId}/status`).

---

### 🛠️ 11. Admin Management
62. **Seller Management & Verification** — List sellers with optional `?verified=` filter (`GET /api/admin/sellers`), view details (`GET /api/admin/sellers/{id}`), verify (`PATCH /api/admin/sellers/{id}/verify`), and unverify (`PATCH /api/admin/sellers/{id}/unverify`).
63. **User Management & Moderation** — List users with optional `?role=` and `?active=` filters (`GET /api/admin/users`), view user details (`GET /api/admin/users/{id}`), and activate/suspend accounts while blocking self-deactivation (`PATCH /api/admin/users/{id}/status`).
64. **Platform Order Oversight** — List all orders with optional `?status=` filter (`GET /api/admin/orders`) and inspect any order (`GET /api/admin/orders/{orderId}`).
65. **Return / Refund Request Processing** — List return requests (`GET /api/admin/returns`) and approve, reject, or mark them `REFUNDED` (`PATCH /api/admin/returns/{returnId}`), restoring stock and updating order/payment status (without external payment gateway).
66. **Product Moderation** — Delete any product along with dependent cart items, wishlist items, reviews, and Cloudinary images (`DELETE /api/admin/products/{id}`).

---

### ⚡ 12. Caching, Database Migrations, Observability, DevOps & Testing
67. **Redis Caching & Serialization** — Configured `JavaTimeModule` for `LocalDateTime`/`Instant` serialization, string key serializers, per-cache TTLs (`categories`: 30m, `products`: 10m), and a resilient `CacheErrorHandler` that falls back to PostgreSQL if Redis is unreachable.
68. **Flyway Database Migrations** — Versioned schema management via `src/main/resources/db/migration/V1__init_schema.sql` paired with Hibernate `ddl-auto=validate`.
69. **Spring Boot Actuator & Health Checks** — Exposed `/actuator/health`, `/actuator/info` (public), `/actuator/metrics` (`ADMIN`), plus `/healthCheck`.
70. **API Documentation** — Integrated Swagger / OpenAPI UI with JWT Bearer auth support (`/swagger-ui/index.html`).
71. **Multi-Stage Docker Build & Compose Stack** — Multi-stage `Dockerfile` (JDK build + Alpine JRE non-root runtime + `HEALTHCHECK`) and `docker-compose.yml` running `app`, `nginx`, `postgres:17.6`, and `redis:7.4`.
72. **Nginx Reverse Proxy Config** — Ready-to-use `nginx/nginx.conf` with forwarded headers and `50M` upload limit for product images.
73. **Environment Template** — `.env.example` documenting all required database, JWT, Redis, and Cloudinary variables.
74. **GitHub Actions CI** — Automated build and test pipeline in `.github/workflows/ci.yml` running `./mvnw clean verify -B`.
75. **Automated Test Suite** — Unit and MockMvc integration tests covering auth, RBAC, profile, address, cart IDOR, checkout/returns, product search/filter/images, reviews, wishlist, admin management, and Redis serialization (`H2` PostgreSQL mode + Flyway validation).

---

## 🏗️ System Architecture

```text
                 ┌────────────────────┐
                 │      Client        │
                 └─────────┬──────────┘
                           │
                           ▼
                 ┌────────────────────┐
                 │       Nginx        │
                 │   Reverse Proxy    │
                 └─────────┬──────────┘
                           │
                           ▼
                 ┌────────────────────┐       ┌────────────────────┐
                 │  Spring Boot API   │──────▶│     Cloudinary     │
                 └───────┬─────┬──────┘       │   Image Storage    │
                         │     │              └────────────────────┘
              ┌──────────┘     └──────────┐
              ▼                           ▼
     ┌────────────────┐        ┌────────────────┐
     │ PostgreSQL 17  │        │    Redis 7     │
     │ Flyway + JPA   │        │    Caching     │
     └────────────────┘        └────────────────┘
```

---

## 🧰 Tech Stack

| Category | Technology |
| :--- | :--- |
| Language | Java 21 |
| Framework | Spring Boot 3.5.9 |
| Security | Spring Security + JJWT (`@EnableMethodSecurity` + RBAC) |
| ORM & Migrations | Hibernate / Spring Data JPA + Flyway |
| Database | PostgreSQL 17 (H2 in PostgreSQL mode for tests) |
| Cache | Redis 7 + Jackson `JavaTimeModule` |
| Media Storage | Cloudinary |
| Observability | Spring Boot Actuator |
| API Documentation | Springdoc OpenAPI / Swagger UI |
| Build & CI | Maven Wrapper + GitHub Actions |
| Containerization | Docker (multi-stage) + Docker Compose + Nginx |

---

## 🔒 Authorization Model

| Role | Permissions |
| :--- | :--- |
| **PUBLIC** | Auth (`/api/auth/**`), browse/search/filter products & images, browse categories, view product reviews, health/info, Swagger UI |
| **AUTHENTICATED** | Profile management (`/api/profile/**`) |
| **CUSTOMER** | Address book, cart, wishlist, order checkout/cancel/return, create/update/delete own reviews |
| **SELLER** | Seller profile, product CRUD & image management, own product listing, seller order listing & fulfillment status updates |
| **ADMIN** | Category CRUD, seller verify/unverify, user listing & activation/suspension, platform orders, return/refund processing, product & review moderation, Actuator metrics |

---

## ⚙️ Environment Variables

Copy `.env.example` to `.env` before running with Docker Compose:

```bash
cp .env.example .env
```

```env
POSTGRES_DB=mercado
POSTGRES_USER=mercado
POSTGRES_PASSWORD=change_me_db_password

SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/mercado
SPRING_DATASOURCE_USERNAME=mercado
SPRING_DATASOURCE_PASSWORD=change_me_db_password
SHOW_SQL=false

JWT_SECRET_KEY=replace_with_base64_encoded_256bit_secret_key

SPRING_DATA_REDIS_HOST=redis
SPRING_DATA_REDIS_PORT=6379
SPRING_CACHE_TYPE=redis

CLOUDINARY_URL=cloudinary://api_key:api_secret@cloud_name
```

---

## 🚀 Running Locally & With Docker

### Run Build & Automated Tests
```bash
./mvnw clean verify
```

### Run With Docker Compose
```bash
docker compose up --build -d
```

- **API via Nginx**: `http://localhost`
- **API directly**: `http://localhost:8090`
- **Swagger UI**: `http://localhost:8090/swagger-ui/index.html`
- **Health Check**: `http://localhost:8090/actuator/health`

---

## 👨‍💻 Author

**Ankur Jha**  
Backend Developer | Java • Spring Boot • PostgreSQL • Redis • Docker • AWS
