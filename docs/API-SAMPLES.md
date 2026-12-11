# Sample requests and responses

Recorded from the running system through the API gateway (`http://localhost:8080/api`). Ids and timestamps will differ on your machine.

## Students

### Create

`POST /api/students`

Request:

```json
{
  "name": "Asha Rao",
  "email": "asha.mxes7491@uni.edu",
  "phone": "+919876543210",
  "department": "Computer Science",
  "year": 2
}
```

Response `201`:

```json
{
  "success": true,
  "message": "Student created successfully",
  "data": {
    "studentId": 9,
    "name": "Asha Rao",
    "email": "asha.mxes7491@uni.edu",
    "phone": "+919876543210",
    "department": "Computer Science",
    "year": 2,
    "createdAt": "2026-12-08T14:15:15.257590700Z",
    "updatedAt": "2026-12-08T14:15:15.257590700Z"
  },
  "timestamp": "2026-12-08T14:15:15.269564100Z"
}
```

### View

`GET /api/students/9`

Response `200`:

```json
{
  "success": true,
  "message": "Student retrieved successfully",
  "data": {
    "studentId": 9,
    "name": "Asha Rao",
    "email": "asha.mxes7491@uni.edu",
    "phone": "+919876543210",
    "department": "Computer Science",
    "year": 2,
    "createdAt": "2026-12-08T14:15:15.257591Z",
    "updatedAt": "2026-12-08T14:15:15.257591Z"
  },
  "timestamp": "2026-12-08T14:15:15.311581800Z"
}
```

### Update

`PUT /api/students/9`

Request:

```json
{
  "name": "Asha Rao",
  "email": "asha.mxes7491@uni.edu",
  "phone": "+919876543210",
  "department": "Computer Science",
  "year": 3
}
```

Response `200`:

```json
{
  "success": true,
  "message": "Student updated successfully",
  "data": {
    "studentId": 9,
    "name": "Asha Rao",
    "email": "asha.mxes7491@uni.edu",
    "phone": "+919876543210",
    "department": "Computer Science",
    "year": 3,
    "createdAt": "2026-12-08T14:15:15.257591Z",
    "updatedAt": "2026-12-08T14:15:15.340634100Z"
  },
  "timestamp": "2026-12-08T14:15:15.347634400Z"
}
```

### Validation error

`POST /api/students`

Request:

```json
{
  "name": "",
  "email": "bad",
  "phone": "1",
  "department": "",
  "year": 9
}
```

Response `400`:

```json
{
  "success": false,
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/students",
  "fieldErrors": {
    "name": "Name must be between 2 and 100 characters",
    "department": "Department is required",
    "phone": "Phone must be 10 to 15 digits, optionally starting with +",
    "email": "Email must be a valid email address",
    "year": "Year must be between 1 and 5"
  },
  "timestamp": "2026-12-08T14:15:15.374464Z"
}
```

## Courses

### Create

`POST /api/courses`

Request:

```json
{
  "courseName": "Distributed Systems",
  "courseCode": "CS-MXES7491",
  "description": "Messaging and microservices",
  "credits": 4
}
```

Response `201`:

```json
{
  "success": true,
  "message": "Course created successfully",
  "data": {
    "courseId": 13,
    "courseName": "Distributed Systems",
    "courseCode": "CS-MXES7491",
    "description": "Messaging and microservices",
    "credits": 4
  },
  "timestamp": "2026-12-08T14:15:15.440345200Z"
}
```

### Update

`PUT /api/courses/13`

Request:

```json
{
  "courseName": "Distributed Systems",
  "courseCode": "CS-MXES7491",
  "description": "Messaging and microservices",
  "credits": 5
}
```

Response `200`:

```json
{
  "success": true,
  "message": "Course updated successfully",
  "data": {
    "courseId": 13,
    "courseName": "Distributed Systems",
    "courseCode": "CS-MXES7491",
    "description": "Messaging and microservices",
    "credits": 5
  },
  "timestamp": "2026-12-08T14:15:15.473916800Z"
}
```

### Duplicate code

`POST /api/courses`

Request:

```json
{
  "courseName": "Distributed Systems",
  "courseCode": "CS-MXES7491",
  "description": "Messaging and microservices",
  "credits": 4
}
```

Response `409`:

```json
{
  "success": false,
  "status": 409,
  "error": "Conflict",
  "message": "A course with code 'CS-MXES7491' already exists",
  "path": "/api/courses",
  "timestamp": "2026-12-08T14:15:15.499444800Z"
}
```

## Enrollments

### Create (starts as PENDING)

`POST /api/enrollments`

Request:

```json
{
  "studentId": 9,
  "courseId": 13
}
```

Response `201`:

```json
{
  "success": true,
  "message": "Enrollment created successfully",
  "data": {
    "enrollmentId": 5,
    "studentId": 9,
    "courseId": 13,
    "enrollmentDate": "2026-12-08",
    "status": "PENDING"
  },
  "timestamp": "2026-12-08T14:15:15.571552700Z"
}
```

### View after Kafka processing

`GET /api/enrollments/5`

Response `200`:

```json
{
  "success": true,
  "message": "Enrollment retrieved successfully",
  "data": {
    "enrollmentId": 5,
    "studentId": 9,
    "courseId": 13,
    "enrollmentDate": "2026-12-08",
    "status": "CONFIRMED"
  },
  "timestamp": "2026-12-08T14:15:16.116526800Z"
}
```

## Notifications

### Generated confirmation

`GET /api/notifications?studentId=9`

Response `200`:

```json
{
  "success": true,
  "message": "Found 1 notification(s)",
  "data": [
    {
      "notificationId": 4,
      "enrollmentId": 5,
      "studentId": 9,
      "courseId": 13,
      "message": "Enrollment 5 confirmed: student 9 is enrolled in course 13.",
      "createdAt": "2026-12-08T14:15:15.748641Z"
    }
  ],
  "timestamp": "2026-12-08T14:15:16.142778700Z"
}
```

## Cancel and errors

### Cancel enrollment

`DELETE /api/enrollments/5`

Response `200`:

```json
{
  "success": true,
  "message": "Enrollment cancelled successfully",
  "data": {
    "enrollmentId": 5,
    "studentId": 9,
    "courseId": 13,
    "enrollmentDate": "2026-12-08",
    "status": "CANCELLED"
  },
  "timestamp": "2026-12-08T14:15:16.164383700Z"
}
```

### Disallowed status change

`PUT /api/enrollments/5`

Request:

```json
{
  "status": "CONFIRMED"
}
```

Response `409`:

```json
{
  "success": false,
  "status": 409,
  "error": "Conflict",
  "message": "Cannot change enrollment status from CANCELLED to CONFIRMED",
  "path": "/api/enrollments/5",
  "timestamp": "2026-12-08T14:15:16.183713400Z"
}
```

### Unknown student

`POST /api/enrollments`

Request:

```json
{
  "studentId": 999999,
  "courseId": 13
}
```

Response `422`:

```json
{
  "success": false,
  "status": 422,
  "error": "Unprocessable Content",
  "message": "Student not found with id 999999",
  "path": "/api/enrollments",
  "timestamp": "2026-12-08T14:15:16.210555700Z"
}
```

### Unknown gateway route

`GET /api/unknown`

Response `404`:

```json
{
  "success": false,
  "status": 404,
  "error": "Not Found",
  "message": "No route for GET /api/unknown",
  "path": "/api/unknown",
  "timestamp": "2026-12-08T14:15:16.226139Z"
}
```

### Delete student

`DELETE /api/students/9`

Response `200`:

```json
{
  "success": true,
  "message": "Student deleted successfully",
  "timestamp": "2026-12-08T14:15:16.250884900Z"
}
```

### Delete course

`DELETE /api/courses/13`

Response `200`:

```json
{
  "success": true,
  "message": "Course deleted successfully",
  "timestamp": "2026-12-08T14:15:16.272585300Z"
}
```
