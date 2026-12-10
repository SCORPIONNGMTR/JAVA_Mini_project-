# Architecture & Java Design — Blood Donation Management System

## 1. Java OOP Design Principles

- **Abstraction & Inheritance**: `Person` (`abstract class`) defines common identity, contact, and location properties (`id`, `fullName`, `phoneNumber`, `email`, `city`, `locality`, `createdAt`, `updatedAt`) and abstract `getRoleLabel()`. `Donor` extends `Person`, adding `bloodGroup`, `age`, `status`, `lastDonationDate`, `verified`, `totalDonations`, and medical cooldown logic.
- **Encapsulation**: Domain fields are `private` with validated updates and automatic timestamp auditing (`touch()`).
- **Polymorphism & Generics**: `Repository<T, ID>` defines a generic persistence contract implemented by `FileDonorRepository`, `FileRequestRepository`, and `FileDonationRecordRepository`.
- **Rich Enums**:
  - `BloodGroup`: Encodes all 8 ABO/Rh blood groups and implements `canDonateTo(BloodGroup recipient)` and `compatibleDonorGroupsFor(BloodGroup)`.
  - `DonorStatus`: `AVAILABLE`, `UNAVAILABLE`, `RECENTLY_DONATED`.
  - `RequestStatus`: `PENDING`, `MATCHED`, `APPROVED`, `FULFILLED`, `CANCELLED`.
  - `UrgencyLevel`: `CRITICAL(3)`, `HIGH(2)`, `NORMAL(1)` priority weights for emergency triage.
- **Exception Hierarchy**: `BdmsException` (carries HTTP status code) -> `ValidationException` (400), `EntityNotFoundException` (404), `DuplicateDonorException` (409).
- **Concurrency & Persistence**: Thread-safe `ReentrantReadWriteLock` in every repository combined with atomic temp-file-to-target CSV persistence (`CsvPersistenceHelper.writeAllLinesAtomic`).

## 2. Class Diagram

```mermaid
classDiagram
    class Person {
        <<abstract>>
        -String id
        -String fullName
        -String phoneNumber
        -String email
        -String city
        -String locality
        +getRoleLabel()* String
    }

    class Donor {
        -BloodGroup bloodGroup
        -int age
        -DonorStatus status
        -LocalDate lastDonationDate
        -boolean verified
        -int totalDonations
        +isMedicallyEligible(LocalDate) boolean
        +isReadyToDonate(LocalDate) boolean
        +recordCompletedDonation(LocalDate) void
    }

    class BloodRequest {
        -String id
        -String trackingCode
        -String patientName
        -BloodGroup requiredBloodGroup
        -int unitsRequired
        -String hospitalName
        -UrgencyLevel urgency
        -RequestStatus status
        -String assignedDonorId
        +appendTimelineEvent(String) void
    }

    class DonationRecord {
        <<record>>
        +String id
        +String donorId
        +String requestId
        +BloodGroup bloodGroup
        +int unitsDonated
        +LocalDate donationDate
    }

    class Repository~T, ID~ {
        <<interface>>
        +save(T) T
        +findById(ID) Optional~T~
        +findAll() List~T~
        +deleteById(ID) boolean
        +count() long
    }

    class BloodDonationService {
        +registerDonor(...) Donor
        +updateDonorStatusAndProfile(...) Donor
        +searchDonors(...) List~Donor~
        +submitBloodRequest(...) BloodRequest
        +trackByCode(String) BloodRequest
        +assignDonorToRequest(String, String) BloodRequest
        +updateRequestStatus(...) BloodRequest
        +getDashboardStats() DashboardStats
    }

    class BdmsHttpServer {
        -HttpServer server
        +start() void
        +stop() void
    }

    Person <|-- Donor
    Repository <|.. FileDonorRepository
    Repository <|.. FileRequestRepository
    Repository <|.. FileDonationRecordRepository
    BloodDonationService --> FileDonorRepository
    BloodDonationService --> FileRequestRepository
    BloodDonationService --> FileDonationRecordRepository
    BloodDonationService --> DonorMatchingService
    BdmsHttpServer --> BloodDonationService
    BdmsHttpServer --> AuthService
```

## 3. REST API Endpoints (Served by `BdmsHttpServer`)

| Method | Path | Auth | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Server health and Java runtime version |
| `GET` | `/api/donors` | Public | Search donors by `bloodGroup`, `location`, `compatible`, `readyOnly` |
| `POST` | `/api/donors` | Public | Register a new blood donor |
| `GET` | `/api/donors/lookup?query=` | Public | Lookup donor by ID or mobile number |
| `POST` | `/api/donors/status` | Public | Update donor status, location, or donation date |
| `POST` | `/api/requests` | Public | Submit online blood request & get tracking code |
| `GET` | `/api/requests/track` | Public | Track request by `code` or `phone` |
| `POST` | `/api/admin/login` | Public | Authenticate admin and issue session token |
| `GET` | `/api/admin/dashboard` | Bearer | Fetch KPI stats, donors, requests, and donation history |
| `POST` | `/api/admin/donors/verify` | Bearer | Verify or unverify a donor |
| `DELETE` | `/api/admin/donors?id=` | Bearer | Remove a donor record |
| `POST` | `/api/admin/requests/assign` | Bearer | Match an eligible compatible donor to a request |
| `POST` | `/api/admin/requests/status` | Bearer | Approve, fulfill (logs donation + cooldown), or cancel request |
