# RentEase - Online Vehicle Rental System

A small educational microservices project for ITS4243 Microservices and Cloud Computing.
Customers register, view vehicles, book and pay for them, and return them. Each business capability is its own
Spring Boot service with its own database.

## Architecture

![RentEase architecture](docs/architecture.png)

| Service | Port | Responsibility |
| --- | --- | --- |
| user-service | 8081 | Register customers and log in |
| vehicle-service | 8082 | Add, list, update and delete vehicles; track availability |
| booking-service | 8083 | Create and cancel bookings; tracks status PENDING, CONFIRMED, COMPLETED, CANCELLED |
| payment-service | 8084 | Online payment (simulated gateway), late fee charges, payment history |
| rental-service | 8085 | Vehicle return, late fee calculation, vehicle condition |

- One business scenario is owned by one service.
- Each service has its own H2 in-memory database, so services never share tables.
- When a booking is created, booking-service calls **user-service** (does the customer exist?)
  and **vehicle-service** (is the vehicle free? then mark it booked) over REST.

## Business scenarios
1. Customer registers and logs in (user-service)
2. Customer searches available vehicles (vehicle-service)
3. Customer books a vehicle (booking-service, using the other two)
4. Online payment processing and management (payment-service)
5. Vehicle return and rental completion (rental-service)

Booking status flow: PENDING -> (payment succeeds) CONFIRMED -> (vehicle returned) COMPLETED.
A late return costs late days x price per day x 1.5. Card numbers ending in 0000 are declined (demo).
Notifications are simulated as NOTIFICATION lines in the service console.

## Tech stack
Java 21, Spring Boot 3.5, Maven, Spring Web, Spring Data JPA, H2, Validation.

## How to run
Start the five services in separate terminals, or run each `...Application` class in IntelliJ:

```
cd user-service && mvn spring-boot:run
cd vehicle-service && mvn spring-boot:run
cd booking-service && mvn spring-boot:run
cd payment-service && mvn spring-boot:run
cd rental-service && mvn spring-boot:run
```

Sample requests are in [docs/api-tests.md](docs/api-tests.md).
Data is stored in memory, so it resets when a service restarts.
vehicle-service starts with three sample vehicles.

## Web page (front end)
`frontend/index.html` is a simple web page for the three services. Start all three services,
then open the file in a browser (double-click it). It lets you register or log in, see
vehicles, book one, and cancel a booking. The coloured dots at the top show which services
are running. Each service allows the page to call it through a small CORS setting
(`config/WebConfig.java`).

## Git branches
- `main`: stable, submission-ready code
- `develop`: integration branch
- `feature/<service-name>`: one branch per service

## Notes (education project)
- Passwords are stored as plain text to keep the code simple. A real system would hash them.
- Payment is simulated (no real gateway). There is no API gateway or cloud deployment in this version.
- CORS allows any origin (`*`) so the page can run from a file; a real system would list only its own website.
