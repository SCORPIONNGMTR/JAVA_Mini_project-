# Blood Donation Management System (BDMS) — Java Mini Project

**Department of Computer Science & Engineering**  
**The National Institute of Engineering (An Autonomous Institution), Mysuru**  
**Experiential Learning – Phase 1** | Date: 3 November 2026

## Team Details

| USN | Name | Email ID | Mobile Number |
| --- | --- | --- | --- |
| `2026LCI011` | Jagadeesh J A | `2026ici_jagadeeshja_a@nie.ac.in` | `8660238809` |
| `2026LCI001` | Avinash G H | `2026ici_avinashgh_a@nie.ac.in` | `9945960497` |
| `4NI25CI058` | Nischith Gowda M | `2025ci_nischithgowdam_a@nie.ac.in` | `9019234379` |
| `4NI25CI005` | Abhishek.b | `2025ci_abhishekb_a@nie.ac.in` | `8618824144` |
| `4NI25CI039` | Likith kothwal | `2025ci_likithkothwal_a@nie.ac.in` | `8660812350` |

---

## Problem Statement Addressed

1. Finding blood donors during medical emergencies is difficult and time-consuming.
2. Traditional methods of searching for donors through friends, relatives, and social media are often unreliable.
3. There is no centralized platform to maintain and access blood donor information easily.
4. Patients and their families face difficulties finding available donors with the required blood group in their location.
5. Manual management of blood donation requests can cause delays and communication problems.

## Objectives & Implemented Features

1. **Donor–Patient Connection Platform**: Instant compatible donor suggestions upon blood request submission and direct donor search.
2. **Donor Registration & Status Maintenance**: Validated donor registration (age 18–65, 10-digit mobile, duplicate detection), profile lookup by ID or phone, availability toggle (`AVAILABLE`, `UNAVAILABLE`, `RECENTLY_DONATED`), and automated 90-day medical cooldown tracking.
3. **Location & Blood-Group-Based Donor Search**: Multi-criteria search with ABO/Rh medical compatibility (`BloodGroup.canDonateTo`), city/locality matching, and relevance scoring (`DonorMatchingService`).
4. **Online Request Submission & Tracking**: Priority-tagged blood requests (`CRITICAL`, `HIGH`, `NORMAL`) generating unique tracking codes (e.g., `BDMS-1001`) with live status timelines.
5. **Administrator Dashboard**: Authenticated admin portal (`admin` / `nie2026`) featuring Java Stream-computed KPIs, blood group & city distributions, donor verification, donor-to-request matching, and automatic donation history logging upon fulfillment.

---

## Pure-Java Architecture

This project is built with **100% Standard Java 17** (`jdk.httpserver`, `java.nio.file`, `java.time`, `java.util.concurrent`, Streams, Records) with **zero external library dependencies**.

- `src/main/java/com/nie/bdms/model/` — `Person` (abstract), `Donor`, `BloodRequest`, `DonationRecord`, `DashboardStats`, `BloodGroup`, `DonorStatus`, `RequestStatus`, `UrgencyLevel`
- `src/main/java/com/nie/bdms/repository/` — Generic `Repository<T, ID>`, `CsvPersistenceHelper`, thread-safe `FileDonorRepository`, `FileRequestRepository`, `FileDonationRecordRepository`
- `src/main/java/com/nie/bdms/service/` — `BloodDonationService`, `DonorMatchingService`, `AuthService`, `SeedDataService`
- `src/main/java/com/nie/bdms/web/` — Embedded `BdmsHttpServer` serving the REST API and `src/main/resources/web/` UI
- `src/main/java/com/nie/bdms/cli/` — Interactive `ConsoleMenuApp` for terminal/viva demonstrations
- `src/test/java/com/nie/bdms/BdmsTestSuite.java` — Automated unit and HTTP integration tests

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the class diagram and full API specification.

---

## How to Run

Install a JDK 17 or newer with `java` and `javac`. The launch scripts require only the JDK.

On Windows, open PowerShell in this project folder:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 --test
powershell -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 --web
```

Open [the web app](http://localhost:8080) after the server starts. Use `--port=9090` to choose a different port or `--cli` to run the console menu.

On macOS or Linux, use the commands below.

### 1. Run Automated Java Tests
```bash
chmod +x run.sh
./run.sh --test
```

### 2. Start Web Server + Java Console Menu
```bash
./run.sh
```
- Web Application & Admin Dashboard: **http://localhost:8080**
- Default Admin Credentials: **`admin`** / **`nie2026`**

### 3. Optional Modes
- Web server only (custom port): `./run.sh --web --port=9090`
- Interactive Java Console Menu only: `./run.sh --cli`
- Build with Maven: `mvn compile`
