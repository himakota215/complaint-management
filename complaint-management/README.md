# Complaint Management (Spring Boot + MySQL + React)

A centralized telecom complaint system. Customers register complaints through any channel
(web, call, email, SMS, app). The system categorizes them, detects duplicates, assigns an agent
automatically, tracks status, and escalates when the SLA deadline is missed.

## Features
| Feature | Where it lives |
|---|---|
| Register / login with JWT; roles CUSTOMER, AGENT, ADMIN | `AuthController`, `JwtUtil`, `JwtFilter`, `SecurityConfig` |
| Complaint with ticket number (CMP-2026-00001) | `ComplaintService.create` |
| Rule-based category and priority | `ComplaintService.categorize / priorityOf` |
| Automatic agent assignment (fewest open complaints) | `ComplaintService.pickAgent` |
| Duplicate detection (same customer + category, open, 24h) | `ComplaintRepository` + `create` |
| Status workflow with validation | `Status` enum |
| SLA deadline + escalation every minute | `SlaScheduler` |
| Admin reassignment, dashboard | `ComplaintController`, `Dashboard.jsx` |

## Prerequisites
JDK 17+, Maven, Node 18+, MySQL 8 (running on port 3306).

## Run it
### 1. MySQL
Nothing to create by hand: the database `complaint_management` is created automatically.
Open `backend/src/main/resources/application.properties` and set `spring.datasource.password`
(and the username if it is not `root`).

### 2. Backend (port 8080)
```bash
cd backend
mvn spring-boot:run
```
Success looks like `Started ComplaintManagementApplication` and `>>> Demo users created`.

| Role | Email | Password |
|---|---|---|
| Admin | admin@complaint.com | admin123 |
| Agent | agent1@complaint.com (also agent2, agent3) | agent123 |
| Customer | customer@complaint.com | cust123 |

### 3. Frontend (port 5173)
```bash
cd frontend
npm install
npm run dev
```
Open http://localhost:5173

## Demo flow
1. Log in as the customer, open **New complaint** and submit: "Internet not working, no signal since morning".
   You get a ticket, category NETWORK, priority HIGH and an assigned agent.
2. Submit another network complaint: it is flagged as a duplicate.
3. Log in as the agent and move the status: IN PROGRESS, then RESOLVED.
4. Log in as admin: reassign a complaint, close it, open the Dashboard.

## API
| Method | Path | Role |
|---|---|---|
| POST | /api/auth/register, /api/auth/login | public |
| POST | /api/complaints | CUSTOMER |
| GET | /api/complaints | all (each sees their own scope) |
| PATCH | /api/complaints/{id}/status | AGENT, ADMIN |
| PATCH | /api/complaints/{id}/assign/{agentId} | ADMIN |
| GET | /api/agents, /api/dashboard/stats | AGENT, ADMIN |

## Troubleshooting
- **Access denied for user 'root'**: wrong password in `application.properties`.
- **Communications link failure**: MySQL is not running. Start the MySQL service (Windows Services, `MySQL80`).
- **Red errors in the editor but Maven runs fine**: open the `backend` folder as the project and reload Maven.
- **CORS error in the browser**: run the frontend on http://localhost:5173.
- **Lombok errors in IntelliJ**: install the Lombok plugin and enable annotation processing.
