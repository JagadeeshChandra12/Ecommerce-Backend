# Product Management API

A Java 21 and Spring Boot 4.2.1 REST API for managing products in MySQL. The application preserves the existing `Product.name` JSON field and CRUD routes, adds paginated catalog queries, and can import Fake Store API products into the local database.

## Architecture

- `controller`: REST endpoints, request parameters, and response statuses.
- `service`: CRUD, search validation, import orchestration, and transactional persistence.
- `repository`: Spring Data JPA persistence and derived search methods.
- `client`: synchronous `RestClient` integration with Fake Store API.
- `dto` and `mapper`: external API representation and mapping into the local entity.
- `model`: the JPA `Product` entity.
- `exception`: request, not-found, conflict, and upstream error responses.

The external response's `title` maps to the existing `Product.name`; Fake Store's nested rating maps to `ratingRate` and `ratingCount`. `externalId` is separate from the local database primary key. Imported products start with quantity zero, and re-imports update catalog fields while retaining locally managed quantity.

## Prerequisites

- JDK 21
- MySQL
- Maven, or the included Maven Wrapper

## MySQL setup and configuration

Create the database if it does not exist:

```sql
CREATE DATABASE product_db;
```

The application reads connection settings from `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. The URL defaults to `jdbc:mysql://localhost:3306/product_db`, the username defaults to `root`, and the password defaults to empty. Set the credentials in PowerShell for the current terminal:

```powershell
$env:DB_USERNAME = "your_local_mysql_username"
$env:DB_PASSWORD = "your_local_mysql_password"
```

Optionally override the URL with `$env:DB_URL = "jdbc:mysql://localhost:3306/product_db"`. The API listens on port `8081`. The application retains `spring.jpa.hibernate.ddl-auto=update`; no migration is run by this project.

### Price column note

`Product.price` is now `BigDecimal`, which normally maps to a SQL `DECIMAL` column instead of the previous floating-point type. Before deploying against an existing database, back it up and inspect `SHOW CREATE TABLE products` and the stored price values. Verify the schema change on a copy of the database and choose a decimal precision/scale that covers existing data and the business requirements. Do not drop or recreate the table to make this change.

## Run the application

From this directory:

```powershell
.\mvnw.cmd spring-boot:run
```

Base URL: `http://localhost:8081`.

## Product fields

`id` is the local database ID. `name` remains the product-name JSON property. The product also has nullable `externalId`, `description`, `category`, `image`, `ratingRate`, and `ratingCount`, plus `price` (`BigDecimal`) and local `quantity`. Ratings are validated from 0 through 5 inclusive; rating counts and quantity cannot be negative. Price must be greater than zero, and name and price are required for normal CRUD requests.

Example request:

```json
{
  "name": "Wireless Mouse",
  "description": "Wireless ergonomic mouse",
  "category": "Accessories",
  "image": "https://example.test/mouse.png",
  "price": 24.99,
  "ratingRate": 4.5,
  "ratingCount": 20,
  "quantity": 15
}
```

## Endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/products` | Create a product (`201`; invalid input returns `400`) |
| `GET` | `/products` | List all products (existing unpaginated behavior) |
| `GET` | `/products?page=0&size=10` | Paginated product listing (optional sorting parameters) |
| `GET` | `/products/{id}` | Get one product (`404` if absent) |
| `PUT` | `/products/{id}` | Update an existing product (`404` if absent) |
| `DELETE` | `/products/{id}` | Delete a product (`204`; `404` if absent) |
| `POST` | `/products/import` | Fetch Fake Store products and persist or update them |
| `GET` | `/products/search?name=phone&page=0&size=10` | Case-insensitive partial name search |
| `GET` | `/products/category/electronics?page=0&size=10` | Case-insensitive category filter |
| `GET` | `/products/price-range?min=10&max=100&page=0&size=10` | Inclusive price-range filter |

Search, category, and price-range endpoints return a Spring Data `Page` response with `content`, total counts, and page information. Page indexes start at zero. Page size must be from 1 to 100. Optional sorting parameters are `sortBy` and `direction`; for example, `sortBy=price&direction=desc`. Sort fields are restricted to `id`, `name`, `externalId`, `description`, `category`, `image`, `price`, `ratingRate`, `ratingCount`, and `quantity`.

Price ranges require both `min` and `max`; minimum must be non-negative and maximum must be greater than or equal to minimum. Invalid filters, pagination, sorting, or request bodies return a structured `400` response.

### Import workflow

Call `POST /products/import`. The API makes a real HTTP request to `https://fakestoreapi.com/products`, maps `title` to `name`, then writes the products to MySQL. The result reports `received`, `created`, `updated`, `failed`, and per-item validation `errors`. A `[]` response yields zero counts; an empty HTTP body, malformed response, or upstream HTTP/network error returns `502` rather than reporting a successful import. Products with invalid individual fields are counted as failed and skipped. Local products are never deleted.

The client uses a five-second connection timeout and a ten-second read timeout. The importer validates external IDs, names, positive prices, and rating values before persisting.

PowerShell smoke test after starting the application:

```powershell
$response = Invoke-RestMethod -Method Post -Uri "http://localhost:8081/products/import"
$response | ConvertTo-Json -Depth 5
```

In Postman, create a `POST` request to `http://localhost:8081/products/import` with no body. A successful response includes `received`, `created`, `updated`, `failed`, and `errors`. Running the request again should report previously imported products as updated rather than creating duplicate `externalId` records.

## Tests

Automated tests use an isolated in-memory H2 database and mocked external HTTP responses; they do not require MySQL or a live Fake Store API call:

```powershell
.\mvnw.cmd test
```

To compile and package:

```powershell
.\mvnw.cmd package
```

## IntelliJ IDEA

Open the `ProductManagementAPI` directory as a Maven project, configure a JDK 21 project SDK, and allow Maven dependencies to load. Set `DB_USERNAME` and `DB_PASSWORD` in the Run Configuration environment variables, then run `ProductManagementApiApplication`. The test classes can be run from the IDE using their JUnit run actions.
