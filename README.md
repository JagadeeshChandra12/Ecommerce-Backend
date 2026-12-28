# Product Management API

A Spring Boot REST API for managing products. It supports creating, listing, viewing, updating, and deleting product records stored in MySQL.

## Technologies

- Java 21
- Spring Boot 4.2.1
- Spring Web MVC
- Spring Data JPA / Hibernate
- Jakarta Bean Validation
- MySQL
- Maven

## Features

- Create a product
- Read all products or one product by ID
- Update an existing product
- Delete a product
- Validate product names, prices, and quantities

## Project structure

```text
ProductManagementAPI/
├── src/
│   ├── main/
│   │   ├── java/com/jc/productapi/
│   │   │   ├── controller/ProductController.java
│   │   │   ├── model/Product.java
│   │   │   ├── repository/ProductRepository.java
│   │   │   └── ProductManagementApiApplication.java
│   │   └── resources/application.properties
│   └── test/java/com/jc/productapi/
│       └── ProductManagementApiApplicationTests.java
├── api-tests.http
├── mvnw
├── mvnw.cmd
└── pom.xml
```

## Prerequisites

- JDK 21
- MySQL Server
- A terminal (the Maven Wrapper scripts are included)

## MySQL database setup

Start MySQL, then create the database:

```sql
CREATE DATABASE product_db;
```

Use an existing MySQL account with access to `product_db`, or create a separate local account and grant it access. Do not put its password in a committed file.

## Application configuration

`src/main/resources/application.properties` reads the MySQL username and password from environment variables named `DB_USERNAME` and `DB_PASSWORD`. Set both in the terminal before starting the application. For example, in PowerShell:

```powershell
$env:DB_USERNAME = "your_local_mysql_username"
$env:DB_PASSWORD = "your_local_mysql_password"
```

Replace the example values with your local MySQL credentials. These are terminal-session environment variables and are not saved in the project. The database URL defaults to `jdbc:mysql://localhost:3306/product_db`, and the API listens on port `8081`.

## Run the application

From the project directory, set the environment variables above and run:

```powershell
.\mvnw.cmd spring-boot:run
```

The API base URL is `http://localhost:8081`. The Maven Wrapper can also run the test suite:

```powershell
.\mvnw.cmd test
```

## API endpoints

All endpoints use the `/products` path. Product JSON has this shape:

```json
{
  "name": "Wireless Mouse",
  "category": "Accessories",
  "price": 24.99,
  "quantity": 15
}
```

`name` must not be blank; `price` and `quantity` must be zero or greater. The server assigns the product `id`.

| Method | Endpoint | Description | Expected status |
| --- | --- | --- | --- |
| `POST` | `/products` | Create a product | `201 Created`; `400 Bad Request` for invalid input |
| `GET` | `/products` | List all products | `200 OK` |
| `GET` | `/products/{id}` | Get one product | `200 OK`; `404 Not Found` if missing |
| `PUT` | `/products/{id}` | Replace a product's fields | `200 OK`; `400 Bad Request` for invalid input; `404 Not Found` if missing |
| `DELETE` | `/products/{id}` | Delete a product | `204 No Content`; `404 Not Found` if missing |

### Create a product

```http
POST /products
Content-Type: application/json
```

```json
{
  "name": "Wireless Mouse",
  "category": "Accessories",
  "price": 24.99,
  "quantity": 15
}
```

### Get products

```http
GET /products
GET /products/1
```

### Update a product

```http
PUT /products/1
Content-Type: application/json
```

```json
{
  "name": "Wireless Mouse - Updated",
  "category": "Accessories",
  "price": 27.5,
  "quantity": 20
}
```

### Delete a product

```http
DELETE /products/1
```
