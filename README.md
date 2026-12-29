# Product Catalog

A product catalog with a REST API and a web page, made with Java 21 and Spring Boot.
Anyone can browse, search and filter the products. Only an administrator can change them.

## What it does

- Products and categories: create, read, update and delete
- Search by name, filter by category, price and stock, sort, and split results into pages
- Accounts with JWT tokens, passwords stored with BCrypt, and two roles: `USER` and `ADMIN`
- Checks every request and answers with clear errors (400, 401, 403, 404, 409)
- Interactive API documentation with Swagger
- Automated tests that go through the real security filters

**Built with:** Java 21, Spring Boot 4, Spring Security, Spring Data JPA, H2 / MySQL, JUnit, Mockito, Docker, JavaScript.

## Run it

You need Java 21. No database is needed: it starts with sample products in memory.

```bash
./mvnw spring-boot:run
```

- Web page: http://localhost:8082
- API documentation: http://localhost:8082/swagger-ui.html

Run the tests with `./mvnw test`.

## Settings

All are environment variables, and all are optional for a local demo.

| Variable | Use |
|---|---|
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | Creates the administrator when the app starts. Without them nobody can edit |
| `JWT_SECRET` | Key that signs the tokens, 32 characters or more. If empty, a random one is used |
| `SPRING_PROFILES_ACTIVE=mysql` | Uses MySQL instead of memory, so data is kept |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL connection, for the `mysql` profile |

## Main addresses

| Method | Address | Who |
|---|---|---|
| POST | `/api/v1/auth/register` | Anyone |
| POST | `/api/v1/auth/login` | Anyone |
| POST | `/api/v1/auth/refresh` | With a token |
| GET | `/api/v1/products`, `/api/v1/products/{id}` | Anyone |
| POST, PUT, DELETE | `/api/v1/products` | Admin |
| GET | `/api/v1/categories`, `/api/v1/categories/{id}` | Anyone |
| POST, PUT, DELETE | `/api/v1/categories` | Admin |

Example: `/api/v1/products?keyword=usb&maxPrice=60&inStock=true&sortBy=price&direction=asc`

## Author

Mustapha Jarjue · [Portfolio](https://portfolio-mustapha-gold.vercel.app) · [GitHub](https://github.com/taph1)
