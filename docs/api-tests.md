# API test requests

Run all five services first. Use curl, or paste the same URLs and JSON bodies into Postman.
On Windows PowerShell, use `curl.exe` instead of `curl`, or use Postman.

## user-service (8081)

Register:
```
curl -X POST http://localhost:8081/api/users/register -H "Content-Type: application/json" -d "{\"name\":\"Nimal\",\"email\":\"nimal@example.com\",\"phone\":\"0771234567\",\"password\":\"1234\"}"
```

Log in:
```
curl -X POST http://localhost:8081/api/users/login -H "Content-Type: application/json" -d "{\"email\":\"nimal@example.com\",\"password\":\"1234\"}"
```

List users / get one:
```
curl http://localhost:8081/api/users
curl http://localhost:8081/api/users/1
```

## vehicle-service (8082)

List all, list available, get one:
```
curl http://localhost:8082/api/vehicles
curl http://localhost:8082/api/vehicles/available
curl http://localhost:8082/api/vehicles/1
```

Add a vehicle:
```
curl -X POST http://localhost:8082/api/vehicles -H "Content-Type: application/json" -d "{\"registrationNumber\":\"KA-9999\",\"make\":\"Honda\",\"model\":\"Vezel\",\"type\":\"SUV\",\"pricePerDay\":12000}"
```

Update a vehicle:
```
curl -X PUT http://localhost:8082/api/vehicles/1 -H "Content-Type: application/json" -d "{\"registrationNumber\":\"CAB-1234\",\"make\":\"Toyota\",\"model\":\"Axio\",\"type\":\"Car\",\"pricePerDay\":9000,\"available\":true}"
```

Delete a vehicle:
```
curl -X DELETE http://localhost:8082/api/vehicles/3
```

## booking-service (8083)

Book vehicle 1 for user 1 (register a user first):
```
curl -X POST http://localhost:8083/api/bookings -H "Content-Type: application/json" -d "{\"userId\":1,\"vehicleId\":1,\"startDate\":\"2026-12-10\",\"endDate\":\"2026-12-13\"}"
```
Expected: status PENDING (until paid), totalCost = 3 days x price per day (25500.0 for vehicle 1).

Check that the vehicle is now unavailable:
```
curl http://localhost:8082/api/vehicles/1
```

Try to book the same vehicle again (expected: 409 Conflict, "not available"):
```
curl -X POST http://localhost:8083/api/bookings -H "Content-Type: application/json" -d "{\"userId\":1,\"vehicleId\":1,\"startDate\":\"2026-12-15\",\"endDate\":\"2026-12-16\"}"
```

Book with an unknown user (expected: 404):
```
curl -X POST http://localhost:8083/api/bookings -H "Content-Type: application/json" -d "{\"userId\":99,\"vehicleId\":2,\"startDate\":\"2026-12-10\",\"endDate\":\"2026-12-11\"}"
```

List bookings, get one, cancel (vehicle becomes available again):
```
curl http://localhost:8083/api/bookings
curl http://localhost:8083/api/bookings/1
curl -X PUT http://localhost:8083/api/bookings/1/cancel
```

## payment-service (8084)

Pay for booking 1 (approved):
```
curl -X POST http://localhost:8084/api/payments -H "Content-Type: application/json" -d "{\"bookingId\":1,\"method\":\"Visa\",\"cardNumber\":\"4111111111111111\"}"
```
Booking 1 is now CONFIRMED. Paying again returns 409.

Declined card (number ends in 0000, booking stays PENDING; use another PENDING booking):
```
curl -X POST http://localhost:8084/api/payments -H "Content-Type: application/json" -d "{\"bookingId\":2,\"method\":\"Visa\",\"cardNumber\":\"4111111111110000\"}"
```

Payment history:
```
curl http://localhost:8084/api/payments?userId=1
curl http://localhost:8084/api/payments?bookingId=1
```

## rental-service (8085)

Return booking 1 (must be CONFIRMED). Use a date after the booking end date to get a late fee:
```
curl -X POST http://localhost:8085/api/rentals/return -H "Content-Type: application/json" -d "{\"bookingId\":1,\"actualReturnDate\":\"2026-12-15\",\"vehicleCondition\":\"GOOD\",\"notes\":\"ok\"}"
```
Expected: lateDays, lateFee = lateDays x price x 1.5, booking becomes COMPLETED, a LATE_FEE payment is created.
`vehicleCondition` NEEDS_REPAIR keeps the vehicle unavailable.

```
curl http://localhost:8085/api/rentals?userId=1
```
