# ecommerce-api

## Stack
- Java 21
- Spring Boot 4.1.3
- Maven
- MySQL

## Package Structure
Base package: `net.javaguides.ecommerce`

Sub-packages:
- `controller`
- `service`
- `repository`
- `entity`
- `dto`
- `exception`
- `config`

## Architecture Rules
- Always use DTOs in controllers — never expose entities directly.
- All business logic lives in the service layer — keep controllers thin.
- Centralised exception handling via `GlobalExceptionHandler`.
- All endpoints prefixed with `/api/v1/`.

## Lombok
- `@RequiredArgsConstructor` for injection everywhere (with `final` fields). No `@Autowired`.
- Entities: `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor`.
- DTOs: `@Data @Builder @NoArgsConstructor @AllArgsConstructor`.

## Exceptions
All handled in `GlobalExceptionHandler`, returning `ErrorResponse` JSON:

| Exception                    | HTTP Status |
|------------------------------|-------------|
| `ResourceNotFoundException`  | 404         |
| `BusinessRuleException`      | 422         |
| `DuplicateResourceException` | 409         |
| `AccessDeniedException`      | 403         |

## Business Rules (enforced in `OrderService`)
- Stock is reduced when an order is placed, not at shipment.
- Cancelling an order restores stock for all its items; a `COMPLETED` payment becomes `REFUNDED`.
- Order status is one-way (see `OrderStatus.canTransitionTo`):
  - `PENDING` → `CONFIRMED` | `CANCELLED`
  - `CONFIRMED` → `PROCESSING` | `CANCELLED`
  - `PROCESSING` → `SHIPPED` | `CANCELLED`
  - `SHIPPED` → `DELIVERED`
  - `DELIVERED`, `CANCELLED`, `REFUNDED` are final.
- Invalid transitions and insufficient stock throw `BusinessRuleException` (422).

## Database
- MySQL, database `ecommerce_db`.
- `ddl-auto=validate` — tables come from `schema.sql`, not Hibernate.

## Commands
- Run: `./mvnw spring-boot:run`
- Test: `./mvnw test`
- Compile check: `./mvnw clean compile`
