# University Microservices Platform (Lab 5 & Lab 6)

**Author:** Popazu George Alexandru (Group 1241 EC)

## Architecture Overview

This multi-module Spring Boot / Spring Cloud system implements a scalable university management platform built incrementally across laboratories:

| Service / Component | Module | Port | Role & Key Technologies |
| :--- | :--- | :--- | :--- |
| **Service Registry** | `discovery-server` | `8761` | Netflix Eureka Server (`@EnableEurekaServer`) for dynamic service registration & discovery |
| **API Gateway** | `api-gateway` | `8080` | Spring Cloud Gateway (`lb://` dynamic routing via Eureka) — single client entry point |
| **Student Management** | `student-service` | `8081` | Student profiles, course registrations, grade retrieval + **Resilience4j Circuit Breaker** |
| **Professor Management** | `professor-service` | `8082` | Faculty profiles and course assignments (resolves `course-service` via Eureka) |
| **Course Management** | `course-service` | `8083` | Course catalog, descriptions, and curricula |
| **Grading Service** | `grading-service` | `8084` | Grade upload and updates (validates `student-service` & `course-service` via Eureka) |

## How to Run

1. Execute `start-all.bat` on Windows (starts Eureka Discovery Server first, followed by the 4 domain microservices and the API Gateway).
2. Open the Eureka Dashboard at `http://localhost:8761` to confirm all 5 client applications (`API-GATEWAY`, `COURSE-SERVICE`, `GRADING-SERVICE`, `PROFESSOR-SERVICE`, `STUDENT-SERVICE`) are registered with status `UP`.
3. Import `Lab6_Microservices.postman_collection.json` into Postman and run requests against the API Gateway (`http://localhost:8080`).

## Circuit Breaker Failure Simulation

1. With all services running, send `POST http://localhost:8080/api/grades` (Step 6) and `GET http://localhost:8080/api/students/1/grades` (Step 7) to confirm normal grade retrieval.
2. Stop the **Grading Service (:8084)** terminal (`Ctrl + C`).
3. Re-send `GET http://localhost:8080/api/students/1/grades` twice:
   - `student-service` catches the failure via Resilience4j (`gradingServiceCB`) and returns a graceful fallback JSON response (`"status": "GRADING_SERVICE_UNAVAILABLE"`).
   - After 2 failed calls (`minimumNumberOfCalls=2`), `GET http://localhost:8081/actuator/circuitbreakers` shows `"state": "OPEN"`.
4. Restart `grading-service` and wait 10 seconds (`waitDurationInOpenState=10s`); subsequent calls transition the breaker to `HALF_OPEN` and back to `CLOSED`.
