# 🎮 Videogame Store — E-Commerce REST API & Web Client

A full-stack e-commerce capstone project built with **Java, Spring Boot, Spring Security, JPA/Hibernate, MySQL**, and a **vanilla JavaScript + Bootstrap** storefront.

The backend exposes a JWT-secured REST API for browsing products and categories, managing user profiles, maintaining a shopping cart, and checking out an order. The frontend is a lightweight static client that consumes the API with Axios and renders Mustache templates.

> **Repository layout:** this repo contains the Spring Boot API. The web client lives in the sibling folder `../capstone-client-videogamestore`.

---

## 📚 Table of Contents

- [Project Overview](#-project-overview)
- [Features](#-features)
- [Application Screenshots](#-application-screenshots)
- [Architecture](#-architecture)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
  - [Prerequisites](#prerequisites)
  - [1. Set Up the Database](#1-set-up-the-database)
  - [2. Configure the Backend](#2-configure-the-backend)
  - [3. Run the API](#3-run-the-api)
  - [4. Run the Frontend](#4-run-the-frontend)
- [API Documentation](#-api-documentation)
  - [Authentication](#authentication)
  - [Categories](#categories)
  - [Products](#products)
  - [Profile](#profile)
  - [Shopping Cart](#shopping-cart)
  - [Orders / Checkout](#orders--checkout)
- [Example API Workflows](#-example-api-workflows)
- [Database & Data Model](#-database--data-model)
- [Frontend Guide](#-frontend-guide)
- [Interesting Code: Transactional Checkout](#-interesting-code-transactional-checkout)
- [Testing](#-testing)
- [Bug Fixes & Phase Highlights](#-bug-fixes--phase-highlights)
- [Troubleshooting](#-troubleshooting)
- [Notes & Known Limitations](#-notes--known-limitations)
- [Acknowledgements](#-acknowledgements)

---

## 📖 Project Overview

The **Videogame Store** is a capstone e-commerce application. Customers can:

- Browse a catalog of video games, consoles, accessories, and gaming gear.
- Filter products by **category**, **genre/subcategory**, **minimum price**, and **maximum price**.
- Register and log in to receive a JWT access token.
- View and update their shipping **profile**.
- Add products to a persistent **shopping cart**, increment quantities, update quantities, and clear the cart.
- **Check out** their cart: the API creates an order with line items, snapshots item prices, and clears the cart.
- Admins can manage **products** and **categories** through protected CRUD endpoints.

The project was built through a series of phases covering setup, categories, products/search, authentication, shopping cart, user profile, bug fixes, checkout, and documentation.

---

## ✨ Features

### Storefront
- Product grid with images, name, price, and description.
- Category dropdown populated from the API.
- Subcategory/genre filter.
- Min/max price sliders.
- Combined filters using query parameters.
- Product image lightbox/modal detail.

### Authentication & Authorization
- Stateless JWT authentication with `Authorization: Bearer <token>`.
- BCrypt password hashing.
- Login and registration endpoints.
- Method-level security with `@PreAuthorize`.
- Roles: `ROLE_USER` and `ROLE_ADMIN`.
- JWT stored in browser `localStorage` by the frontend.

### Shopping Cart
- Per-user persistent cart backed by MySQL (`shopping_cart` table).
- Add product (creates row with quantity `1`, or increments existing quantity).
- Update item quantity.
- Clear all cart items.
- Cart response includes product details, quantities, line totals, and computed total.
- Unique constraint guarantees one row per `(user_id, product_id)`.

### Profiles
- Every registered user gets a profile record.
- Logged-in users can fetch and update their own profile.
- Profile shipping fields are used during checkout.

### Orders / Checkout
- Single-transaction checkout (`@Transactional`).
- Rejects empty carts with `400 Bad Request`.
- Validates the user's shipping profile before creating an order.
- Saves one `orders` row and one `order_line_items` row per cart item.
- Snapshots `sales_price` at purchase time so later product price changes do not alter historical orders.
- Clears the cart after the order is saved.
- Returns the complete created order with line items.

### Product Management
- Public product search and product-by-ID lookup.
- Admin CRUD for products and categories.
- Fixed two required bugs:
  - Product search no longer silently drops non-featured products.
  - Product updates now persist every field, including **stock**.

---

## 📸 Application Screenshots

The checkout flow captured from the running app:

### Home / Product Grid
![Home page showing product cards and filter sidebar](docs/screenshots/home.png)

### Profile
![Profile page with completed shipping address](docs/screenshots/profile.png)

### Cart
| Empty cart | Cart with items and Checkout button |
|---|---|
| ![Empty cart showing "Your cart is empty."](docs/screenshots/cart-empty.png) | ![Cart with items, total, and Checkout button](docs/screenshots/cart.png) |

### Order Confirmation
![Order confirmation after successful checkout](docs/screenshots/checkout.png)

---

## 🏗 Architecture

The project follows a standard layered Spring Boot architecture:

```text
HTTP Request
    │
    ▼
JWTFilter  ──►  SecurityContext (Authentication + Principal)
    │
    ▼
Controller (@RestController, @PreAuthorize)
    │
    ▼
Service (@Service, business rules, @Transactional)
    │
    ▼
Repository (Spring Data JPA)
    │
    ▼
MySQL Database
```

The browser client talks to the API over HTTP/JSON using Axios:

```text
Browser (HTML/CSS/JS + Mustache + Axios)
    │  Authorization: Bearer <JWT>
    ▼
Spring Boot REST API (localhost:8080)
    │
    ▼
MySQL (videogamestore)
```

### Security flow

1. `POST /login` authenticates username/password via Spring Security and `UserModelDetailsService`.
2. `TokenProvider` creates a signed JWT containing the username and authorities.
3. The client stores the token and sends it on every request as `Authorization: Bearer <token>`.
4. `JWTFilter` validates the token and populates `SecurityContextHolder`.
5. Controllers identify the current user through `Principal.getName()`, then look up the `User` with `UserService`.
6. `@PreAuthorize` method security protects user/admin endpoints.

### Full-stack interaction diagram

This diagram shows how the browser client, JWT security layer, controllers, services, repositories, and MySQL tables connect:

```mermaid
flowchart LR
    subgraph Frontend["Frontend — capstone-client-videogamestore"]
        Browser["index.html<br/>+ Mustache templates"]
        AppJS["application.js<br/>UI event handlers"]
        ClientServices["services/*.js<br/>Axios API calls"]
        Storage[("localStorage<br/>JWT + user info")]

        Browser --> AppJS
        AppJS --> ClientServices
        ClientServices <--> Storage
    end

    subgraph Security["Spring Security / JWT"]
        JWTFilter["JWTFilter<br/>reads Bearer token"]
        SecurityContext["SecurityContext<br/>authenticated Principal"]
        PreAuthorize["@PreAuthorize<br/>isAuthenticated / hasRole"]

        JWTFilter --> SecurityContext --> PreAuthorize
    end

    ClientServices -->|"HTTP JSON<br/>Authorization: Bearer token"| JWTFilter

    subgraph Controllers["Controllers"]
        AuthController["AuthenticationController<br/>POST /login, /register"]
        CategoryController["CategoriesController<br/>/categories"]
        ProductController["ProductsController<br/>/products"]
        ProfileController["ProfileController<br/>/profile"]
        CartController["ShoppingCartController<br/>/cart"]
        OrdersController["OrdersController<br/>POST /orders"]
    end

    PreAuthorize --> Controllers

    subgraph BusinessServices["Services"]
        TokenProvider["TokenProvider<br/>create/validate JWT"]
        UserService["UserService"]
        CategoryService["CategoryService"]
        ProductService["ProductService"]
        ProfileService["ProfileService"]
        CartService["ShoppingCartService"]
        OrderService["OrderService<br/>@Transactional checkout"]
    end

    AuthController --> UserService
    AuthController --> ProfileService
    AuthController --> TokenProvider
    CategoryController --> CategoryService
    CategoryController --> ProductService
    ProductController --> ProductService
    ProfileController --> ProfileService
    CartController --> CartService
    CartController --> UserService
    OrdersController --> OrderService
    OrdersController --> UserService

    OrderService --> CartService
    OrderService --> ProfileService

    subgraph Repositories["Repositories"]
        UserRepo["UserRepository"]
        CategoryRepo["CategoryRepository"]
        ProductRepo["ProductRepository"]
        ProfileRepo["ProfileRepository"]
        CartRepo["ShoppingCartRepository"]
        OrderRepo["OrderRepository"]
        OrderLineRepo["OrderLineItemRepository"]
    end

    UserService --> UserRepo
    CategoryService --> CategoryRepo
    ProductService --> ProductRepo
    ProfileService --> ProfileRepo
    CartService --> CartRepo
    OrderService --> OrderRepo
    OrderService --> OrderLineRepo

    subgraph Database["MySQL — videogamestore"]
        UsersTable[("users")]
        ProfilesTable[("profiles")]
        CategoriesTable[("categories")]
        ProductsTable[("products")]
        CartTable[("shopping_cart")]
        OrdersTable[("orders")]
        OrderLinesTable[("order_line_items")]
    end

    UserRepo --> UsersTable
    ProfileRepo --> ProfilesTable
    CategoryRepo --> CategoriesTable
    ProductRepo --> ProductsTable
    CartRepo --> CartTable
    CartRepo --> ProductsTable
    OrderRepo --> OrdersTable
    OrderLineRepo --> OrderLinesTable
    OrderLineRepo --> ProductsTable
```

### Checkout request sequence

```mermaid
sequenceDiagram
    actor Client as Client / Insomnia
    participant API as OrdersController
    participant Security as JWTFilter + Principal
    participant OrderSvc as OrderService (@Transactional)
    participant CartSvc as ShoppingCartService
    participant ProfileSvc as ProfileService
    participant OrderRepo as OrderRepository
    participant LineRepo as OrderLineItemRepository
    participant DB as MySQL

    Client->>API: POST /orders + Bearer token
    API->>Security: Resolve logged-in username
    Security-->>API: Principal
    API->>API: getUserId(principal) via UserService
    API->>OrderSvc: checkout(userId)

    OrderSvc->>CartSvc: getByUserId(userId)
    CartSvc->>DB: SELECT * FROM shopping_cart WHERE user_id = ?
    DB-->>CartSvc: CartItem rows + Product relations
    CartSvc-->>OrderSvc: ShoppingCart

    alt Cart is empty
        OrderSvc-->>API: ResponseStatusException 400 "Cart is empty."
        API-->>Client: 400 Bad Request
    else Cart has items
        OrderSvc->>ProfileSvc: getByUserId(userId)
        ProfileSvc->>DB: SELECT * FROM profiles WHERE user_id = ?
        DB-->>ProfileSvc: Profile
        ProfileSvc-->>OrderSvc: Profile

        alt Address/city/state/zip missing or address > 100 chars
            OrderSvc-->>API: ResponseStatusException 400
            API-->>Client: 400 Bad Request
        else Profile is valid
            OrderSvc->>OrderRepo: save(order)
            OrderRepo->>DB: INSERT INTO orders (...)
            DB-->>OrderRepo: Generated order_id
            OrderRepo-->>OrderSvc: Saved Order

            loop Each shopping cart item
                OrderSvc->>OrderSvc: Build OrderLineItem (price snapshot)
            end

            OrderSvc->>LineRepo: saveAll(lineItems)
            LineRepo->>DB: INSERT INTO order_line_items (...)
            DB-->>LineRepo: Saved rows
            LineRepo-->>OrderSvc: Line items

            OrderSvc->>CartSvc: clearCart(userId)
            CartSvc->>DB: DELETE FROM shopping_cart WHERE user_id = ?
            DB-->>CartSvc: Cart cleared

            OrderSvc-->>API: Order + lineItems
            API-->>Client: 201 Created Order JSON
        end
    end
```

If any step inside the `@Transactional` checkout fails, Spring rolls back the `orders` insert, line-item inserts, and cart deletion together.

---

## 🛠 Tech Stack

### Backend
| Technology | Purpose |
|---|---|
| Java 17 | Language/runtime |
| Spring Boot 4.0.2 | Application framework |
| Spring Web MVC | REST controllers |
| Spring Data JPA / Hibernate | ORM and repositories |
| Spring Security | JWT authentication and method authorization |
| JJWT 0.11.1 | JWT creation and validation |
| Jakarta Validation | Request DTO validation |
| MySQL Connector/J | Production database driver |
| H2 | In-memory database for tests |
| Springdoc OpenAPI UI | Swagger/OpenAPI docs |
| JUnit 5 + Mockito | Unit and repository tests |
| Maven Wrapper (`mvnw`) | Build tool |

### Frontend
| Technology | Purpose |
|---|---|
| HTML5 / CSS3 | Storefront structure and styling |
| Bootstrap 5 | Responsive layout, forms, modals |
| Vanilla JavaScript | Application logic and state |
| Axios | HTTP client for API calls |
| Mustache.js | Client-side HTML templates |
| jQuery | Loaded utility library |
| Font Awesome 6 | Icons |
| `localStorage` | Persists logged-in user/token |

---

## 📁 Project Structure

```text
capstone-api-starter/
├── database/
│   ├── create_database_videogamestore.sql   # Main schema + seed data used by the client
│   ├── create_database_clothingstore.sql
│   ├── create_database_easyshop.sql
│   ├── create_database_grocerystore.sql
│   └── create_database_recordshop.sql
├── docs/
│   └── screenshots/                         # Screenshots used in this README
├── src/
│   ├── main/
│   │   ├── java/org/yearup/
│   │   │   ├── ECommerceApplication.java
│   │   │   ├── controllers/
│   │   │   │   ├── AuthenticationController.java
│   │   │   │   ├── CategoriesController.java
│   │   │   │   ├── OrdersController.java
│   │   │   │   ├── ProductsController.java
│   │   │   │   ├── ProfileController.java
│   │   │   │   └── ShoppingCartController.java
│   │   │   ├── models/
│   │   │   │   ├── CartItem.java
│   │   │   │   ├── Category.java
│   │   │   │   ├── Order.java
│   │   │   │   ├── OrderLineItem.java
│   │   │   │   ├── Product.java
│   │   │   │   ├── Profile.java
│   │   │   │   ├── ShoppingCart.java
│   │   │   │   ├── ShoppingCartItem.java
│   │   │   │   ├── User.java
│   │   │   │   └── authentication/...
│   │   │   ├── repository/
│   │   │   │   ├── CategoryRepository.java
│   │   │   │   ├── OrderLineItemRepository.java
│   │   │   │   ├── OrderRepository.java
│   │   │   │   ├── ProductRepository.java
│   │   │   │   ├── ProfileRepository.java
│   │   │   │   ├── ShoppingCartRepository.java
│   │   │   │   └── UserRepository.java
│   │   │   ├── security/
│   │   │   │   ├── JwtAccessDeniedHandler.java
│   │   │   │   ├── JwtAuthenticationEntryPoint.java
│   │   │   │   ├── SecurityUtils.java
│   │   │   │   ├── UserModelDetailsService.java
│   │   │   │   ├── WebSecurityConfig.java
│   │   │   │   └── jwt/
│   │   │   │       ├── JWTFilter.java
│   │   │   │       └── TokenProvider.java
│   │   │   └── service/
│   │   │       ├── CategoryService.java
│   │   │       ├── OrderService.java
│   │   │       ├── ProductService.java
│   │   │       ├── ProfileService.java
│   │   │       ├── ShoppingCartService.java
│   │   │       └── UserService.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── banner*.txt
│   │       └── static/openapi.yaml
│   └── test/
│       ├── java/org/yearup/
│       │   ├── repository/ProductRepositoryTest.java
│       │   └── service/ProductServiceTest.java
│       └── resources/
│           ├── application.properties
│           ├── test-data.sql
│           └── test-insert-data.sql
├── openapi.yaml
├── pom.xml
├── mvnw / mvnw.cmd
└── README.md
```

Sibling frontend:

```text
capstone-client-videogamestore/
├── index.html
├── css/
│   ├── main.css
│   └── lib/bootstrap*.css
├── images/
│   ├── logo.svg
│   └── products/
├── js/
│   ├── application.js
│   ├── config.js
│   ├── filter.js
│   ├── template-builder.js
│   ├── lib/ (axios, mustache, bootstrap, jquery)
│   └── services/
│       ├── categories-service.js
│       ├── products-service.js
│       ├── profile-service.js
│       ├── shoppingcart-service.js
│       └── user-service.js
└── templates/
    ├── cart.html
    ├── error.html
    ├── filter.html
    ├── header.html
    ├── home.html
    ├── image-detail.html
    ├── login-form.html
    ├── message.html
    ├── product.html
    ├── profile.html
    └── user.html
```

---

## 🚀 Getting Started

### Prerequisites

- **Java 17**
- **MySQL 8** running locally on port `3306`
- **Maven** is optional — use the included Maven Wrapper (`mvnw` / `mvnw.cmd`)
- A modern browser
- Optional: IntelliJ IDEA or VS Code
- Optional: Insomnia/Postman for API testing

### 1. Set Up the Database

Run the videogame store script in MySQL:

```sql
SOURCE database/create_database_videogamestore.sql;
```

Or execute the file using MySQL Workbench or the CLI:

```bash
mysql -u root -p < database/create_database_videogamestore.sql
```

This creates the `videogamestore` database with:

- `users`
- `profiles`
- `categories`
- `products`
- `shopping_cart`
- `orders`
- `order_line_items`

Seed data includes users (`user`, `admin`, `george`), categories, products, and product image names.

Alternative themed datasets are available in `database/` for clothing, grocery, record, and easy-shop stores.

### 2. Configure the Backend

`src/main/resources/application.properties` uses environment variables with defaults:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/${DB_NAME:videogamestore}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:password}
```

Set `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD` for your machine, or edit the defaults locally.

Other notable settings:

```properties
spring.jpa.open-in-view=false
spring.jpa.hibernate.ddl-auto=none
spring.jackson.deserialization.fail-on-null-for-primitives=false
jwt.token-timeout-seconds=108000
```

- `ddl-auto=none`: the SQL script owns the schema; Hibernate only maps it.
- `open-in-view=false`: database access should happen inside service transactions.
- Jackson primitive setting allows missing primitive IDs in POST bodies to default to `0`.

### 3. Run the API

From the backend root:

**Windows**

```powershell
.\mvnw.cmd spring-boot:run
```

**macOS / Linux**

```bash
./mvnw spring-boot:run
```

Or run `org.yearup.ECommerceApplication` from your IDE.

The API starts at:

```text
http://localhost:8080
```

Swagger/OpenAPI UI:

```text
http://localhost:8080/swagger-ui.html
```

### 4. Run the Frontend

The frontend is a static site in the sibling directory:

```text
M:\pluralsight\capstone\capstone-client-videogamestore
```

Serve it with any static file server, for example:

```bash
cd ../capstone-client-videogamestore
python -m http.server 5500
```

Then open:

```text
http://localhost:5500
```

The backend URL is configured in `js/config.js`:

```javascript
const config = {
    baseUrl: 'http://localhost:8080'
}
```

Make sure the backend is running on `http://localhost:8080` before using the client.

---

## 📡 API Documentation

Base URL:

```text
http://localhost:8080
```

The full OpenAPI specification is in [`openapi.yaml`](openapi.yaml) and served through Swagger UI.

### Authentication rules

| Access level | Meaning |
|---|---|
| Public | No token required |
| Authenticated | Valid `Authorization: Bearer <token>` required |
| Admin | Authenticated user with `ROLE_ADMIN` |

For protected requests:

```http
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

### Authentication

#### `POST /login`

Public. Authenticates a user and returns a JWT.

**Request**

```json
{
  "username": "user",
  "password": "<seeded-password>"
}
```

**Response — `200 OK`**

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "user": {
    "id": 1,
    "username": "user",
    "authorities": [
      { "name": "ROLE_USER" }
    ]
  }
}
```

**Errors**

- `401 Unauthorized` — invalid username or password.

#### `POST /register`

Public. Creates a new user and an empty profile.

**Request**

```json
{
  "username": "newplayer",
  "password": "secret123",
  "confirmPassword": "secret123",
  "role": "USER"
}
```

**Response — `201 Created`**

Returns the created `User`.

**Errors**

- `400 Bad Request` — validation failure or duplicate username.

---

### Categories

| Method | URL | Access | Description |
|---|---|---|---|
| `GET` | `/categories` | Public | List all categories |
| `GET` | `/categories/{id}` | Public | Get one category; `404` if not found |
| `GET` | `/categories/{categoryId}/products` | Admin | List products in a category |
| `POST` | `/categories` | Admin | Create a category (`201`) |
| `PUT` | `/categories/{id}` | Admin | Update a category (`200`, `404`) |
| `DELETE` | `/categories/{id}` | Admin | Delete a category (`200`) |

**Category JSON**

```json
{
  "categoryId": 1,
  "name": "Electronics",
  "description": "Explore the latest gadgets and electronic devices."
}
```

---

### Products

| Method | URL | Access | Description |
|---|---|---|---|
| `GET` | `/products` | Public | Search/filter products |
| `GET` | `/products/{id}` | Public | Get product by ID; `404` if missing |
| `POST` | `/products` | Admin | Create product (`201`) |
| `PUT` | `/products/{id}` | Admin | Update product (`200`, `404`) |
| `DELETE` | `/products/{id}` | Admin | Delete product (`204`) |

#### Product search query parameters

All parameters are optional and can be combined:

| Parameter | Type | Description |
|---|---|---|
| `cat` | Integer | Filter by `categoryId` |
| `minPrice` | Decimal | Inclusive minimum price |
| `maxPrice` | Decimal | Inclusive maximum price |
| `subCategory` | String | Case-insensitive genre/subcategory match |

Examples:

```http
GET /products
GET /products?cat=1
GET /products?minPrice=20&maxPrice=60
GET /products?cat=1&minPrice=20&maxPrice=100&subCategory=RPG
```

Search uses `BigDecimal.compareTo` for price bounds, so boundary values are included. Subcategory matching uses `equalsIgnoreCase`.

**Product JSON**

```json
{
  "productId": 1,
  "name": "Game Title",
  "price": 59.99,
  "categoryId": 1,
  "description": "Product description",
  "subCategory": "Action",
  "stock": 25,
  "featured": true,
  "imageUrl": "game-title.jpg"
}
```

**Update behavior**

`PUT /products/{id}` copies:

- `name`
- `price`
- `categoryId`
- `description`
- `subCategory`
- `stock`
- `featured`
- `imageUrl`

---

### Profile

Requires an authenticated user. The user is identified from the JWT; clients do not send a `userId`.

| Method | URL | Access | Description |
|---|---|---|---|
| `GET` | `/profile` | Authenticated | Get current user's profile |
| `PUT` | `/profile` | Authenticated | Update current user's profile |

**Profile JSON**

```json
{
  "userId": 1,
  "firstName": "Joe",
  "lastName": "Joesephus",
  "phone": "800-555-1234",
  "email": "joe@example.com",
  "address": "789 Oak Avenue",
  "city": "Dallas",
  "state": "TX",
  "zip": "75051"
}
```

`PUT /profile` updates the existing row or creates it if missing.

---

### Shopping Cart

Requires an authenticated user. The cart is always scoped to the logged-in user.

| Method | URL | Access | Status | Description |
|---|---|---|---|---|
| `GET` | `/cart` | Authenticated | `200` | Get the entire cart |
| `POST` | `/cart/products/{productId}` | Authenticated | `201` | Add product or increment quantity; returns full cart |
| `PUT` | `/cart/products/{productId}` | Authenticated | `200` | Set quantity for an item already in cart; returns full cart |
| `DELETE` | `/cart` | Authenticated | `200` | Clear cart; returns empty cart |

**Add to cart** — no request body is required (the frontend may send `{}`):

```http
POST /cart/products/15
Authorization: Bearer <token>
```

Behavior:
- If the user does not have the product in the cart, inserts a new `shopping_cart` row with `quantity = 1`.
- If the row already exists, increments `quantity` by 1.
- Saves to MySQL and returns the updated cart.

**Update quantity** — request body:

```json
{
  "quantity": 3
}
```

**Cart response**

```json
{
  "items": {
    "1": {
      "product": {
        "productId": 1,
        "name": "Game Title",
        "price": 59.99,
        "categoryId": 1,
        "description": "Product description",
        "subCategory": "Action",
        "stock": 25,
        "featured": true,
        "imageUrl": "game-title.jpg"
      },
      "quantity": 2,
      "discountPercent": 0,
      "lineTotal": 119.98
    }
  },
  "total": 119.98
}
```

`items` is a map keyed by product ID. Each line total is:

```text
(price × quantity) − ((price × quantity) × discountPercent)
```

rounded to two decimal places. `shopping_cart` has a unique constraint on `(user_id, product_id)`.

---

### Orders / Checkout

Requires an authenticated user.

#### `POST /orders`

No request body is required. Converts the current user's cart into an order and clears the cart.

**Request**

```http
POST /orders
Authorization: Bearer <token>
```

**Response — `201 Created`**

> Note: `openapi.yaml` documents `200` for this endpoint; the controller currently returns `201 Created`.

```json
{
  "orderId": 42,
  "userId": 1,
  "date": "2026-12-29",
  "address": "789 Oak Avenue",
  "city": "Dallas",
  "state": "TX",
  "zip": "75051",
  "shippingAmount": 0.00,
  "lineItems": [
    {
      "orderLineItemId": 1,
      "orderId": 42,
      "product": {
        "productId": 1,
        "name": "Game Title",
        "price": 59.99,
        "categoryId": 1,
        "description": "Product description",
        "subCategory": "Action",
        "stock": 25,
        "featured": true,
        "imageUrl": "game-title.jpg"
      },
      "productId": 1,
      "quantity": 2,
      "salesPrice": 59.99,
      "discount": 0.00
    }
  ]
}
```

**Checkout logic**

1. Load the current user's cart.
2. If the cart has no items → `400 Bad Request` (`"Cart is empty."`).
3. Load the user's profile.
4. Validate `address`, `city`, `state`, and `zip` are not blank → otherwise `400 Bad Request` (`"Shipping address is incomplete."`).
5. Validate address length ≤ 100 characters (the `orders.address` column limit) → otherwise `400` (`"Shipping address is too long."`).
6. Create and save the `Order` with:
   - `userId` from the JWT user
   - `date` = today (`LocalDate.now()`)
   - shipping fields copied from the user's profile
   - `shippingAmount` = `0.00`
7. Create one `OrderLineItem` per cart item:
   - `order` = saved order
   - `productId` and product reference
   - `quantity` from cart item
   - `salesPrice` = current product price snapshot
   - `discount` = `0.00`
8. Save all line items.
9. Clear the user's cart.
10. Return the saved order with line items.

**Errors**

- `400 Bad Request` — cart is empty, profile/address is incomplete, or address is longer than 100 characters.
- `401 Unauthorized` / `403 Forbidden` — missing or invalid token.

**Atomicity**

The entire `checkout()` method is annotated with `@Transactional`. If saving the order, saving line items, or clearing the cart fails, the transaction rolls back so no half-finished order is left behind.

---

## 🔄 Example API Workflows

### 1. Register or log in

```bash
curl -X POST http://localhost:8080/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"<password>"}'
```

Copy the returned `token`.

### 2. Browse products

```bash
curl "http://localhost:8080/products?cat=1&minPrice=20&maxPrice=100&subCategory=RPG"
```

### 3. Update profile shipping address

```bash
curl -X PUT http://localhost:8080/profile \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName":"Joe",
    "lastName":"Joesephus",
    "phone":"800-555-1234",
    "email":"joe@example.com",
    "address":"789 Oak Avenue",
    "city":"Dallas",
    "state":"TX",
    "zip":"75051"
  }'
```

### 4. Add items to cart

```bash
curl -X POST http://localhost:8080/cart/products/1 \
  -H "Authorization: Bearer <token>"

curl -X POST http://localhost:8080/cart/products/1 \
  -H "Authorization: Bearer <token>"

curl -X POST http://localhost:8080/cart/products/5 \
  -H "Authorization: Bearer <token>"
```

### 5. Update quantity

```bash
curl -X PUT http://localhost:8080/cart/products/1 \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"quantity":3}'
```

### 6. Checkout

```bash
curl -X POST http://localhost:8080/orders \
  -H "Authorization: Bearer <token>"
```

Expected result:
- `201 Created` with the full order and line items.
- `orders` has one new row.
- `order_line_items` has one row per cart product.
- `GET /cart` now returns an empty cart.

Calling `POST /orders` again immediately returns `400 Bad Request` with `"Cart is empty."`

### 7. Clear cart manually

```bash
curl -X DELETE http://localhost:8080/cart \
  -H "Authorization: Bearer <token>"
```

---

## 🗄 Database & Data Model

### Entity relationships

```mermaid
erDiagram
    USERS ||--|| PROFILES : has
    USERS ||--o{ SHOPPING_CART : owns
    USERS ||--o{ ORDERS : places
    CATEGORIES ||--o{ PRODUCTS : contains
    PRODUCTS ||--o{ SHOPPING_CART : "added as"
    ORDERS ||--|{ ORDER_LINE_ITEMS : contains
    PRODUCTS ||--o{ ORDER_LINE_ITEMS : "purchased as"

    USERS {
        int user_id PK
        string username
        string hashed_password
        string role
    }

    PROFILES {
        int user_id PK,FK
        string first_name
        string last_name
        string phone
        string email
        string address
        string city
        string state
        string zip
    }

    CATEGORIES {
        int category_id PK
        string name
        string description
    }

    PRODUCTS {
        int product_id PK
        string name
        decimal price
        int category_id FK
        string description
        string subcategory
        string image_url
        int stock
        boolean featured
    }

    SHOPPING_CART {
        int cart_item_id PK
        int user_id FK
        int product_id FK
        int quantity
    }

    ORDERS {
        int order_id PK
        int user_id FK
        datetime date
        string address
        string city
        string state
        string zip
        decimal shipping_amount
    }

    ORDER_LINE_ITEMS {
        int order_line_item_id PK
        int order_id FK
        int product_id FK
        decimal sales_price
        int quantity
        decimal discount
    }
```

### Table reference

#### `users`
| Column | Notes |
|---|---|
| `user_id` | PK, auto-increment |
| `username` | Login name |
| `hashed_password` | BCrypt hash |
| `role` | `ROLE_USER` or `ROLE_ADMIN` (comma-separated supported) |

#### `profiles`
| Column | Notes |
|---|---|
| `user_id` | PK/FK → `users.user_id` |
| `first_name`, `last_name` | |
| `phone`, `email` | |
| `address` | Up to 200 chars; checkout rejects > 100 for order |
| `city`, `state`, `zip` | Shipping fields |

#### `categories`
| Column | Notes |
|---|---|
| `category_id` | PK, auto-increment |
| `name`, `description` | |

#### `products`
| Column | Notes |
|---|---|
| `product_id` | PK, auto-increment |
| `name` | |
| `price` | `DECIMAL(10,2)` |
| `category_id` | FK → `categories` |
| `description` | |
| `subcategory` | Genre/category label used by search |
| `image_url` | Filename matched against frontend `images/products` |
| `stock` | Inventory integer |
| `featured` | Boolean flag |

#### `shopping_cart`
| Column | Notes |
|---|---|
| `cart_item_id` | PK, auto-increment |
| `user_id` | FK → `users` |
| `product_id` | FK → `products` |
| `quantity` | Default `1` |
| unique key | `(user_id, product_id)` |

#### `orders`
| Column | Notes |
|---|---|
| `order_id` | PK, auto-increment |
| `user_id` | FK → `users` |
| `date` | `DATETIME`; mapped as `LocalDate` |
| `address` | Max 100 |
| `city`, `state`, `zip` | |
| `shipping_amount` | `DECIMAL(10,2)`, default `0` |

#### `order_line_items`
| Column | Notes |
|---|---|
| `order_line_item_id` | PK, auto-increment |
| `order_id` | FK → `orders` |
| `product_id` | FK → `products` |
| `sales_price` | Price snapshot at checkout |
| `quantity` | |
| `discount` | `DECIMAL(10,2)`, default `0` |

### JPA model notes

- `CartItem` keeps `productId` as the writable FK column and adds a read-only `@ManyToOne` `Product` relationship with `insertable = false, updatable = false`. This allows cart responses to include full product data without changing repository methods.
- `ShoppingCart` is a response model (not a JPA entity) containing a `Map<Integer, ShoppingCartItem>` keyed by product ID and a computed `total`.
- `OrderLineItem` similarly keeps `productId` plus a read-only `Product` relationship. Its `Order` back-reference is `@JsonIgnore` to avoid recursive JSON serialization.
- `Order` has `@OneToMany(mappedBy = "order", cascade = CascadeType.ALL)` for `lineItems`.

---

## 🖥 Frontend Guide

The frontend is a framework-free static app that talks directly to the API.

### Entry point

`index.html` loads Bootstrap, Font Awesome, Axios, Mustache, application scripts, and provides four mount points:

- `#header-user` — header/navigation
- `#errors` — temporary success/error messages
- `#login` — login modal
- `#main` — current page content

`application.js` runs `loadHome()` on `DOMContentLoaded`, which loads the home template, fetches products, and fetches categories.

### Services

| File | Responsibility | Backend calls |
|---|---|---|
| `config.js` | Stores API base URL (`http://localhost:8080`) | — |
| `user-service.js` | Login, register, logout, JWT storage, auth headers | `POST /login`, `POST /register` |
| `products-service.js` | Product search, filter state, product rendering, image fallback, add-button visibility | `GET /products?...` |
| `categories-service.js` | Loads categories and populates category dropdown | `GET /categories` |
| `shoppingcart-service.js` | Add to cart, load cart, display cart page/total, clear cart, cart counter, checkout + order confirmation | `POST /cart/products/{id}`, `GET /cart`, `DELETE /cart`, `POST /orders` |
| `profile-service.js` | Load and update profile | `GET /profile`, `PUT /profile` |

### Filtering flow

1. `home.html` renders category select, min/max price sliders, and subcategory select.
2. `application.js` handlers call `productService.add...Filter(...)` and `productService.search()`.
3. `products-service.js` builds a query string from `cat`, `minPrice`, `maxPrice`, and `subCategory`.
4. `GET /products?...` updates the product grid.
5. Products whose `imageUrl` is not in `images/products/photos.json` fall back to `no-image.jpg`.

### Auth flow

- Login modal calls `userService.login(username, password)`.
- Successful login stores `{ token, userId, username, role }` in `localStorage` under key `user`.
- `axios.defaults.headers.common.Authorization` is set to `Bearer <token>`.
- On reload, `loadUser()` restores the stored user and header.
- Add-to-cart buttons are hidden when logged out and shown after login.
- Logout removes `localStorage.user` and clears the in-memory user.

### Templates

| Template | Usage |
|---|---|
| `header.html` | Logged-in/out navigation, profile link, cart link/count |
| `home.html` | Filter sidebar + product content container |
| `product.html` | Product card with image, price, description, Add to Cart button |
| `login-form.html` | Login modal |
| `cart.html` | Alternate cart template |
| `profile.html` | Profile edit form |
| `order-confirmation.html` | Checkout success confirmation with order details and items |
| `image-detail.html` | Modal image preview |
| `error.html` / `message.html` | Transient notifications in `#errors` |

### Current frontend scope

The frontend supports browsing/filtering, login, profile editing, adding items to cart, viewing the cart with item count and total, clearing the cart, and **checkout**. The cart page contains a Checkout button that calls `POST /orders`; on success it shows an order confirmation page and resets the cart counter. On failure it displays an error message (for example, an incomplete shipping address). Quantity updates are available through `PUT /cart/products/{id}`, and order history is not implemented because the backend exposes no `GET /orders` endpoint.

---

## 💡 Interesting Code: Transactional Checkout

One of the most important pieces of code in this project is `OrderService.checkout(int userId)`.

```java
@Transactional
public Order checkout(int userId)
{
    ShoppingCart cart = shoppingCartService.getByUserId(userId);

    if (cart.getItems().isEmpty())
    {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty.");
    }

    Profile profile = profileService.getByUserId(userId);

    if (profile == null
            || profile.getAddress() == null || profile.getAddress().isBlank()
            || profile.getCity() == null || profile.getCity().isBlank()
            || profile.getState() == null || profile.getState().isBlank()
            || profile.getZip() == null || profile.getZip().isBlank())
    {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shipping address is incomplete.");
    }

    if (profile.getAddress().length() > 100)
    {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shipping address is too long.");
    }

    Order order = new Order();
    order.setUserId(userId);
    order.setDate(LocalDate.now());
    order.setAddress(profile.getAddress());
    order.setCity(profile.getCity());
    order.setState(profile.getState());
    order.setZip(profile.getZip());
    order.setShippingAmount(BigDecimal.ZERO);

    Order savedOrder = orderRepository.save(order);

    List<OrderLineItem> lineItems = new ArrayList<>();

    for (ShoppingCartItem cartItem : cart.getItems().values())
    {
        Product product = cartItem.getProduct();

        OrderLineItem item = new OrderLineItem();
        item.setOrder(savedOrder);
        item.setProductId(product.getProductId());
        item.setProduct(product);
        item.setQuantity(cartItem.getQuantity());
        item.setSalesPrice(product.getPrice());
        item.setDiscount(BigDecimal.ZERO);

        lineItems.add(item);
    }

    orderLineItemRepository.saveAll(lineItems);
    savedOrder.setLineItems(lineItems);
    shoppingCartService.clearCart(userId);

    return savedOrder;
}
```

### Why this is interesting

1. **Single responsibility in the service layer** — the controller only identifies the user and delegates; all checkout rules live in `OrderService`.
2. **Business validation** — empty carts and incomplete/oversized shipping addresses fail with clear `400` responses before any rows are written.
3. **Parent/child persistence** — the `Order` is saved first so MySQL generates `order_id`, then line items reference the saved order.
4. **Price snapshotting** — `salesPrice` stores the product's price at checkout time. If an admin changes the product price later, past orders remain accurate.
5. **Cart-to-order conversion** — cart items are mapped to `OrderLineItem`s with product ID, quantity, price, and discount.
6. **Atomic transaction** — `@Transactional` wraps the entire operation. Because saving the order, saving line items, and clearing the cart happen together, a failure rolls everything back instead of leaving a partial order or an uncleared cart.
7. **Safe user scoping** — the `userId` comes from the JWT principal, not from the request, so users can only check out their own cart.

The shopping cart conversion in `ShoppingCartService.getByUserId()` is a close second:

```java
ShoppingCart cart = new ShoppingCart();
List<CartItem> cartRows = shoppingCartRepository.findByUserId(userId);

for (CartItem row : cartRows)
{
    ShoppingCartItem item = new ShoppingCartItem();
    item.setProduct(row.getProduct());
    item.setQuantity(row.getQuantity());
    cart.add(item);
}

return cart;
```

It bridges the normalized database rows (`shopping_cart`) with the nested JSON shape the frontend expects, including full product objects and a computed total.

---

## ✅ Testing

### Test stack

- JUnit 5
- Mockito (`@ExtendWith(MockitoExtension.class)`)
- Spring Boot Data JPA test support with H2
- SQL test fixtures in `src/test/resources/`

### Running tests

```powershell
.\mvnw.cmd test
```

```bash
./mvnw test
```

### Test suites

#### `ProductServiceTest` — unit tests with Mockito

Covers:

1. `search()` with no filters returns all products, including non-featured.
2. `search()` with `categoryId` delegates to `findByCategoryId` and returns all category products.
3. `minPrice` / `maxPrice` are inclusive and do not exclude non-featured products.
4. `subCategory` matching is case-insensitive.
5. Combined filters return only matching products.
6. No matches returns an empty list.
7. `update()` copies every field, including **stock**, and saves the existing entity.

#### `ProductRepositoryTest` — JPA slice test

- Uses `@DataJpaTest`, H2, and `test-insert-data.sql`.
- Verifies `findById(1)` returns the seeded product and its price.

### Test database setup

Test resources:

- `src/test/resources/application.properties` — enables SQL logging.
- `src/test/resources/test-data.sql` — creates test schema.
- `src/test/resources/test-insert-data.sql` — inserts users, profiles, categories, products.

---

## 🐛 Bug Fixes & Phase Highlights

| Phase | Work |
|---|---|
| Setup | Database scripts, Maven wrapper, Spring Boot configuration, JWT security |
| Categories | Category model, repository, service, controller, public GET endpoints |
| Products | Product search with category, price range, and subcategory filters |
| Authentication | Login/register endpoints, BCrypt, JWT filter and token provider |
| Shopping Cart | Persistent per-user cart, add/increment, quantity update, clear |
| Profile | Per-user profile fetch/update |
| Bug Fix — Search | Removed unconditional `.filter(Product::isFeatured)` that dropped non-featured products from every search |
| Bug Fix — Update | Added missing `existing.setStock(product.getStock())` in `ProductService.update()` |
| Checkout | `Order` / `OrderLineItem` entities, repositories, transactional `OrderService`, `POST /orders` |
| Documentation | OpenAPI spec, comments, tests, README |

---

## 🔧 Troubleshooting

### `Communications link failure` or database connection error
- Confirm MySQL is running on `localhost:3306`.
- Confirm `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD` are correct.
- Confirm the database script was executed.

### Frontend requests fail with CORS/network errors
- Confirm the backend is running at `http://localhost:8080`.
- Check `js/config.js` `baseUrl`.
- Controllers are annotated with `@CrossOrigin`.

### `401 Unauthorized` on cart/profile/orders
- Log in first and send `Authorization: Bearer <token>`.
- If using the frontend, log out and log back in to refresh the stored JWT.

### `403 Forbidden` on admin endpoints
- The user must have the admin role (`ROLE_ADMIN`). Log in as the seeded `admin` user or register/set the admin role in the database.

### `POST /orders` returns `400 Bad Request` with `"Cart is empty."`
- Add at least one product with `POST /cart/products/{productId}` using the same token/user.
- Remember checkout clears the cart after success, so a second checkout immediately after will also be empty.
- The console message `Resolved [... ResponseStatusException: 400 BAD_REQUEST "Cart is empty."]` is Spring logging an expected handled client error, not a server crash.

### `POST /orders` returns `400 Bad Request` with `"Shipping address is incomplete."`
- Update the logged-in user's profile first with `PUT /profile`: `address`, `city`, `state`, and `zip` must not be blank.

### Cart looks empty through the API but rows exist in MySQL
- Confirm the logged-in username maps to the same `user_id` as the rows in `shopping_cart`.
- Carts are scoped by the JWT user ID.

### Tests fail to start
- Run `./mvnw test` from the project root so Maven wrapper and test resources are resolved correctly.
- Ensure Java 17 is active.

---

## 📝 Notes & Known Limitations

- `POST /orders` returns `201 Created` in code while `openapi.yaml` still describes `200`; keep them in sync if consumers depend on the spec.
- There are currently no `GET /orders` or order-history endpoints; checkout only creates and returns the new order.
- Order creation uses the shipping address saved in the user's profile (`PUT /profile`); checkout has no request body.
- Product stock is not decremented during checkout and order features beyond creating orders (payment, shipping calculation, order listing) are not implemented.
- The frontend supports checkout from the cart page but does not yet include quantity editing controls (`PUT /cart/products/{id}` is available in the backend).
- The OpenAPI spec notes that some endpoints were originally marked `@todo`; the implemented controller behavior should be treated as the source of truth when it differs.
- Screenshots live in `docs/screenshots/` and are embedded in the Application Screenshots section.

---

## 🙏 Acknowledgements

Built as part of the **Year Up / Pluralsight Capstone 3** software development program using Spring Boot, MySQL, and a provided static JavaScript client starter.
