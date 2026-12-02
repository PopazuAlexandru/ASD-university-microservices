# University Microservices

A Spring Boot university management application split into four microservices. Each service runs on its own port and uses an in-memory H2 database.

## Services

| Service | Port | Purpose |
| --- | ---: | --- |
| `student-service` | 8081 | Manage students, course registrations, and student grade retrieval |
| `professor-service` | 8082 | Manage professors and their course assignments |
| `course-service` | 8083 | Create, retrieve, update, and delete courses |
| `grading-service` | 8084 | Upload and update grades, and retrieve grades by student or course |

The student and professor services use the course service for course-related operations. The grading service validates student and course references against their services.

## Requirements

- JDK 25
- Windows, to use the included batch launcher

## Run the services

From the repository root, run:

```bat
start-all.bat
```

The script opens a separate terminal for each service. Keep those terminals open while using the application. The services use in-memory databases, so their data is cleared when they restart.

## Test with Postman

1. Start all four services with `start-all.bat`.
2. In Postman, choose **Import** and select `University_Microservices.postman_collection.json` from the repository root.
3. To exercise the complete synchronous flow, run the requests in the collection's **0. End-to-End Synchronous Flow (Run in Order)** folder from Step 1 through Step 7.
4. The remaining folders contain requests for the individual services.

The collection targets `http://localhost` on ports 8081–8084.

## Author

Popazu George Alexandru (Group 1241 EC)
