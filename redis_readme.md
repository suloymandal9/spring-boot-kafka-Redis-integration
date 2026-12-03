# Redis Caching — Spring Boot Employee Management Project

## 1. Introduce Redis Caching

I introduced Redis caching in my Spring Boot Employee Management application to improve API performance and reduce unnecessary database queries.

Redis is an in-memory data store commonly used for caching frequently accessed information.

**Why?**

Suppose multiple users request employees belonging to the same department.

Without Redis:

```text
Request 1 → Spring Boot → MySQL
Request 2 → Spring Boot → MySQL
Request 3 → Spring Boot → MySQL
```

Every request reaches the database, even when the requested information has not changed.

With Redis:

```text
Request 1 → Spring Boot → Redis → Cache Miss → MySQL
Request 2 → Spring Boot → Redis → Cache Hit
Request 3 → Spring Boot → Redis → Cache Hit
```

Subsequent requests can retrieve the cached information directly from Redis while the cache entry remains valid.

This reduces database load and improves API response time.

## 2. Add Redis Dependencies

I added the following dependencies to my Spring Boot application.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
```

**Why?**

`spring-boot-starter-data-redis` provides integration between Spring Boot and Redis.

`spring-boot-starter-cache` provides Spring's caching abstraction, including:

- @Cacheable
- @CachePut
- @CacheEvict

These annotations allow us to implement caching without manually writing Redis commands for every business operation.

## 3. Run Redis Using Docker

I used Docker to run Redis locally instead of installing Redis directly on my machine.

```bash
docker run -d --name practice-redis -p 127.0.0.1:6379:6379 redis:7
```

Redis is running on:

```text
localhost:6379
```

To check the running container:

```bash
docker ps
```

To connect to Redis:

```bash
docker exec -it practice-redis redis-cli
```

To verify Redis connectivity:

```bash
PING
```

Expected response:

```text
PONG
```

**Why?**

Docker makes it easier to start, stop and manage Redis without installing it directly on the local machine.

## 4. Configure Redis Connection

I configured Spring Boot to connect to Redis using `application.properties`.

```properties
spring.data.redis.host=localhost
spring.data.redis.port=6379
spring.data.redis.timeout=2s

spring.cache.type=redis
```

Here:

- host — Redis server address.
- port — Redis server port.
- timeout — Redis operation timeout.
- cache.type — Specifies Redis as the cache provider.

The flow is:

```text
Spring Boot Application
          ↓
RedisConnectionFactory
          ↓
Redis Server
```

Spring Boot automatically configures the Redis connection infrastructure.

## 5. Enable Spring Caching

I enabled Spring's annotation-based caching mechanism using:

```java
@EnableCaching
```

I applied this annotation to my Redis configuration class.

```java
@Configuration
@EnableCaching
public class RedisConfig {

}
```

**Why?**

@EnableCaching activates Spring's caching mechanism and allows Spring to process annotations such as @Cacheable, @CachePut and @CacheEvict.

Without enabling caching, these annotations will not provide the intended caching behavior.

## 6. Serialization and Deserialization

Redis stores data as bytes. Therefore, Java objects need to be converted into a suitable format before being stored.

Serialization means converting a Java object into a format that can be stored or transmitted.

Deserialization means converting the stored data back into a Java object.

Serialization flow:

```text
EmployeeResponse Object
          ↓
JSON Serialization
          ↓
JSON
          ↓
Redis
```

Deserialization flow:

```text
Redis
  ↓
JSON
  ↓
JSON Deserialization
  ↓
EmployeeResponse Object
```

## 7. Java Native Serialization vs JSON Serialization

Initially, I learned how Spring Data Redis uses Java native serialization by default for cache values.

For Java native serialization, the DTO needs to implement Serializable.

```java
public record EmployeeResponse(
        int id,
        String name,
        int salary,
        String departmentName
) implements Serializable {
}
```

Java native serialization stores data in a binary format that is difficult to inspect.

For a more production-oriented implementation, I chose JSON serialization using Jackson.

For example:

```json
{
    "id": 101,
    "name": "Rahul",
    "salary": 50000,
    "departmentName": "IT"
}
```

| Java Native Serialization | JSON Serialization |
|---|---|
| Binary format | Human-readable format |
| Requires Serializable | Does not require Serializable |
| Difficult to inspect | Easier to inspect |
| Strong Java class dependency | More interoperable format |

**Why?**

JSON serialization makes cached information easier to inspect, debug and maintain.

## 8. Prepare EmployeeResponse DTO

Since I configured JSON serialization, I did not need to implement Serializable in my DTO.

```java
public record EmployeeResponse(
        int id,
        String name,
        int salary,
        String departmentName
) {
}
```

Jackson handles the conversion between Java objects and JSON automatically.

## 9. Create Custom Redis Configuration

I created a separate configuration class called:

```text
RedisConfig.java
```

Project structure:

```text
practiceProjectSpring/
│
├── Config/
│   └── RedisConfig.java
├── Controller/
├── Service/
├── Repository/
├── Entity/
└── DTO/
    └── EmployeeResponse.java
```

Instead of relying entirely on default Redis cache configuration, I configured:

- JSON serialization.
- String key serialization.
- Cache expiration (TTL).
- Null value handling.
- Cache key prefix and versioning.
- Transaction-aware caching.

**Why?**

Custom configuration provides greater control over how application data is stored, retrieved and invalidated.

## 10. Configure RedisCacheManager

Since my application uses Spring Boot 4.x, I used the Jackson 3 based `JacksonJsonRedisSerializer`.

The following configuration demonstrates two separate caches:

- employeesByDepartment — Stores a list of employees belonging to a department.
- employees — Stores an individual employee.

```java
package Practice_Project1.practiceProjectSpring.Config;

import Practice_Project1.practiceProjectSpring.DTO.EmployeeResponse;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class RedisConfig {

    @Bean
    public RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory) {

        JsonMapper mapper = JsonMapper.builder().build();

        JavaType listType = mapper.getTypeFactory()
                .constructCollectionType(
                        List.class,
                        EmployeeResponse.class
                );

        JacksonJsonRedisSerializer<List<EmployeeResponse>>
                listSerializer =
                new JacksonJsonRedisSerializer<>(listType);

        JacksonJsonRedisSerializer<EmployeeResponse>
                employeeSerializer =
                new JacksonJsonRedisSerializer<>(
                        EmployeeResponse.class
                );

        RedisCacheConfiguration baseConfig =
                RedisCacheConfiguration.defaultCacheConfig()

                .entryTtl(Duration.ofMinutes(10))

                .disableCachingNullValues()

                .computePrefixWith(
                        name -> "employee-app:v1:" + name + "::"
                )

                .serializeKeysWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(
                                        new StringRedisSerializer()
                                )
                );

        RedisCacheConfiguration departmentCacheConfig =
                baseConfig.serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(listSerializer)
                );

        RedisCacheConfiguration employeeCacheConfig =
                baseConfig.serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(employeeSerializer)
                );

        return RedisCacheManager.builder(connectionFactory)

                .withCacheConfiguration(
                        "employeesByDepartment",
                        departmentCacheConfig
                )

                .withCacheConfiguration(
                        "employees",
                        employeeCacheConfig
                )

                .disableCreateOnMissingCache()

                .transactionAware()

                .build();
    }
}
```

RedisCacheManager manages Redis-backed caches in the Spring Boot application.

It manages how cached information is stored, retrieved, expired and removed.

The separate cache configurations allow different Java return types to be serialized and deserialized correctly.

## 11. RedisConnectionFactory

RedisConnectionFactory provides connections to the Redis server.

```java
RedisConnectionFactory connectionFactory
```

Spring Boot automatically configures this object using the Redis connection properties.

The flow is:

```text
Spring Boot Application
          ↓
RedisConnectionFactory
          ↓
Redis Server
```

**Why?**

The application needs a connection mechanism to communicate with Redis without manually managing low-level network connections.

## 12. Typed JSON Serialization

My department employee service method returns:

```java
List<EmployeeResponse>
```

Therefore, I configured Jackson with the exact collection type.

```java
JavaType listType = mapper.getTypeFactory()
        .constructCollectionType(
                List.class,
                EmployeeResponse.class
        );
```

Then I created the JSON serializer.

```java
JacksonJsonRedisSerializer<List<EmployeeResponse>>
        listSerializer =
        new JacksonJsonRedisSerializer<>(listType);
```

For individual employee information:

```java
JacksonJsonRedisSerializer<EmployeeResponse>
        employeeSerializer =
        new JacksonJsonRedisSerializer<>(
                EmployeeResponse.class
        );
```

**Why?**

When retrieving JSON from Redis, Jackson needs to know which Java object type should be created.

For department employee information:

```text
Redis JSON
    ↓
JSON Deserialization
    ↓
List<EmployeeResponse>
```

For individual employee information:

```text
Redis JSON
    ↓
JSON Deserialization
    ↓
EmployeeResponse
```

Explicitly defining the return type helps ensure correct deserialization.

## 13. Redis Key and Value Serialization

Redis stores information using a key-value structure.

I configured StringRedisSerializer for keys.

```java
.serializeKeysWith(
    RedisSerializationContext.SerializationPair
        .fromSerializer(new StringRedisSerializer())
)
```

I configured Jackson JSON serialization for values.

```java
.serializeValuesWith(
    RedisSerializationContext.SerializationPair
        .fromSerializer(listSerializer)
)
```

For example:

Key:

```text
employee-app:v1:employeesByDepartment::5
```

Value:

```json
[
    {
        "id": 101,
        "name": "Rahul",
        "salary": 50000,
        "departmentName": "IT"
    },
    {
        "id": 102,
        "name": "Priya",
        "salary": 60000,
        "departmentName": "IT"
    }
]
```

For an individual employee:

Key:

```text
employee-app:v1:employees::101
```

Value:

```json
{
    "id": 101,
    "name": "Rahul",
    "salary": 50000,
    "departmentName": "IT"
}
```

**Why?**

String keys and JSON values make cached information easier to inspect and debug.

## 14. Time to Live (TTL)

I configured a cache expiration time of 10 minutes.

```java
.entryTtl(Duration.ofMinutes(10))
```

TTL stands for Time to Live.

It defines how long a cached entry remains available before expiring.

For example:

```text
10:00 AM → Employee data stored in Redis
10:05 AM → Data retrieved from Redis
10:10 AM → Cache entry expires
10:11 AM → Next request fetches fresh data from MySQL
```

**Why?**

Without expiration, unused or outdated information could remain in Redis indefinitely.

TTL helps manage cached data and memory consumption.

However, TTL alone does not guarantee immediate cache consistency after database updates.

## 15. Disable Null Value Caching

I configured Redis not to cache null values.

```java
.disableCachingNullValues()
```

**Why?**

My employee-list service returns a list of employees.

If a valid department has no employees, the application returns an empty list instead of null.

```json
[]
```

An empty list is a valid result and can be cached.

If a method can return null, the following condition can prevent an attempt to cache it:

```java
unless = "#result == null"
```

## 16. Cache Key Prefix and Versioning

I configured a custom cache key prefix.

```java
.computePrefixWith(
    name -> "employee-app:v1:" + name + "::"
)
```

The generated Redis key looks like:

```text
employee-app:v1:employeesByDepartment::5
```

Here:

```text
employee-app          → Application name
v1                    → Cache format version
employeesByDepartment → Cache name
5                     → Department ID
```

**Why?**

Multiple applications may use the same Redis server.

Application-specific prefixes help avoid cache key conflicts.

Versioning also helps when the cached DTO structure changes in the future.

For example:

```text
employee-app:v1:employeesByDepartment::5

employee-app:v2:employeesByDepartment::5
```

A new cache version can avoid reading incompatible data from an older cache version.

## 17. Implement @Cacheable

I used @Cacheable to cache frequently requested employee information.

I applied this annotation to my existing EmployeeService method.

```java
@Cacheable(
    value = "employeesByDepartment",
    key = "#p0"
)
public List<EmployeeResponse> getEmployeeByDepartment(
        int department_id
) {

    Department department = departmentRepository
            .findById(department_id)
            .orElseThrow(() ->
                    new DepartmentNotFoundException(
                            "Department not found"
                    )
            );

    return department.getEmployeeList()
            .stream()
            .map(employee -> new EmployeeResponse(
                    employee.getEmployee_id(),
                    employee.getName(),
                    employee.getSalary(),
                    employee.getDepartment().getName()
            ))
            .toList();
}
```

Here:

- value — Specifies the cache name.
- key — Specifies the unique identifier for the cached result.
- #p0 — Represents the first method argument, which is the department ID.

For department ID 5:

```text
employee-app:v1:employeesByDepartment::5
```

For department ID 10:

```text
employee-app:v1:employeesByDepartment::10
```

**Why?**

Different department IDs contain different employee information.

Therefore, each department should have its own cache entry.

## 18. Cache Hit and Cache Miss

### Cache Miss

When requested data is not available in Redis, it is called a cache miss.

The flow is:

```text
Client Request
      ↓
EmployeeController
      ↓
Check Redis
      ↓
Data Not Found
      ↓
Execute EmployeeService
      ↓
Fetch Data From MySQL
      ↓
Store Result in Redis
      ↓
Return Response
```

### Cache Hit

When requested data is already available in Redis, it is called a cache hit.

The flow is:

```text
Client Request
      ↓
EmployeeController
      ↓
Check Redis
      ↓
Data Found
      ↓
Return Cached Response
```

During a cache hit, Spring returns the cached result without executing the underlying cached service method.

**Why?**

Cache hits reduce unnecessary database queries and improve API response time.

## 19. Cache-Aside Pattern

The caching approach used in my application is known as the Cache-Aside Pattern.

The application first checks whether the requested information is available in Redis.

If the data is available, it returns the cached result.

If the data is unavailable, it fetches the information from MySQL and stores it in Redis.

```text
          Client Request
                ↓
           Check Redis
                ↓
          Data Available?
            /        \
          Yes         No
           ↓           ↓
      Return Data   Fetch MySQL
                       ↓
                  Store in Redis
                       ↓
                  Return Data
```

MySQL remains the primary source of truth.

Redis acts as a performance optimization layer.

## 20. Stale Cache Data

Stale cache data means Redis contains outdated information that no longer matches the latest database information.

For example:

Initially:

```text
MySQL → 5 Employees
Redis → 5 Employees
```

After creating a new employee:

```text
MySQL → 6 Employees
Redis → 5 Employees
```

If the client requests employee information again, Redis may return only 5 employees instead of 6.

**Why is this a problem?**

The application may display outdated information even though the database has been updated successfully.

To solve this problem, I introduced cache invalidation using @CacheEvict and cache updates using @CachePut.

## 21. Implement @CacheEvict

@CacheEvict removes an existing cache entry.

I used this annotation to invalidate outdated cached information whenever employee data changes.

For example, employee creation:

```java
@CacheEvict(
    value = "employeesByDepartment",
    key = "#p0"
)
```

This annotation is applied above the existing createEmployee method, where the first argument represents the department ID.

The flow is:

```text
Create Employee Request
          ↓
EmployeeService
          ↓
Save Employee in MySQL
          ↓
Successful Operation
          ↓
Remove Affected Redis Cache
```

After cache eviction, the next GET request follows this flow:

```text
Client Request
      ↓
Redis Cache Miss
      ↓
Fetch Updated Data From MySQL
      ↓
Store Updated Data in Redis
      ↓
Return Updated Response
```

**Why?**

Whenever a new employee is created, the previously cached employee list may become outdated.

@CacheEvict removes the old cached data so that the next request retrieves updated information.

## 22. Implement @CachePut

I implemented @CachePut to update cached employee information whenever employee information is updated in MySQL.

Unlike @Cacheable, @CachePut always executes the annotated method and stores its returned result in Redis.

For example, an individual employee update method can use:

```java
@Transactional
@CachePut(
    value = "employees",
    key = "#p0"
)
@CacheEvict(
    value = "employeesByDepartment",
    allEntries = true
)
public EmployeeResponse updateEmployee(
        int id,
        Employee employee
) {

    Employee existingEmployee = employeeRepository
            .findById(id)
            .orElseThrow(() ->
                    new RuntimeException(
                            "Employee not found"
                    )
            );

    existingEmployee.setName(employee.getName());
    existingEmployee.setSalary(employee.getSalary());

    Employee updatedEmployee =
            employeeRepository.save(existingEmployee);

    return new EmployeeResponse(
            updatedEmployee.getEmployee_id(),
            updatedEmployee.getName(),
            updatedEmployee.getSalary(),
            updatedEmployee.getDepartment().getName()
    );
}
```

In this example, @CachePut updates the individual employee cache, while @CacheEvict invalidates department employee lists that may contain the outdated employee information.

**Why?**

Suppose an employee's salary is updated from 50,000 to 60,000.

Before updating:

```text
MySQL → Salary: 50000
Redis → Salary: 50000
```

After updating using @CachePut:

```text
MySQL → Salary: 60000
Redis → Salary: 60000
```

The flow is:

```text
Update Employee Request
          ↓
EmployeeController
          ↓
EmployeeService
          ↓
Update Employee in MySQL
          ↓
Return Updated EmployeeResponse
          ↓
@CachePut
          ↓
Update Individual Employee Cache
```

This helps maintain consistency between the database and the individual employee cache.

## 23. Individual Employee Caching

An individual employee GET operation can use @Cacheable.

```java
@Cacheable(
    value = "employees",
    key = "#p0"
)
public EmployeeResponse getEmployeeById(int id) {

    Employee employee = employeeRepository
            .findById(id)
            .orElseThrow(() ->
                    new RuntimeException(
                            "Employee not found"
                    )
            );

    return new EmployeeResponse(
            employee.getEmployee_id(),
            employee.getName(),
            employee.getSalary(),
            employee.getDepartment().getName()
    );
}
```

For employee ID 101:

```text
employee-app:v1:employees::101
```

When the employee is retrieved using @Cacheable, the result is stored in Redis.

When the employee is updated using @CachePut, the same cache entry is replaced with the updated result.

```text
GET Employee 101
       ↓
@Cacheable
       ↓
employees::101
       ↑
@CachePut
       ↑
UPDATE Employee 101
```

**Why?**

The GET and UPDATE operations must use the same cache name and key so that updated information replaces the correct cached entry.

## 24. Cache Invalidation During Employee Deletion

When an employee is deleted from MySQL, the corresponding cached information should also be removed.

For example:

```java
@Caching(evict = {
    @CacheEvict(
        value = "employees",
        key = "#p0"
    ),
    @CacheEvict(
        value = "employeesByDepartment",
        allEntries = true
    )
})
```

This annotation can be applied above the existing deleteEmployee method, where the first argument represents the employee ID.

The flow is:

```text
Delete Employee Request
          ↓
EmployeeService
          ↓
Delete Employee From MySQL
          ↓
Successful Operation
          ↓
Remove Individual Employee Cache
          ↓
Invalidate Department Employee Lists
```

Here:

```java
allEntries = true
```

Removes all entries belonging to the specified cache.

It does not remove every key from the Redis server.

**Why?**

If an employee is deleted from MySQL but remains in Redis, the application may continue returning information about an employee who no longer exists.

Cache eviction prevents this outdated information from being returned after successful invalidation.

## 25. Difference Between @Cacheable, @CachePut and @CacheEvict

| Feature | @Cacheable | @CachePut | @CacheEvict |
|---|---|---|---|
| Purpose | Retrieve and cache | Update cache | Remove cache |
| Method execution | On cache miss | Always | Normally always |
| Redis operation | Retrieve or store | Store or replace | Remove |
| Typical API | GET | PUT | POST / DELETE |
| Main benefit | Reduce repeated queries | Refresh cached information | Remove outdated information |

In simple terms:

```text
@Cacheable → Read or Store Cached Data

@CachePut → Update Cached Data

@CacheEvict → Remove Cached Data
```

The overall CRUD caching approach is:

```text
GET
 ↓
@Cacheable
 ↓
Retrieve or Cache Data
```

```text
POST
 ↓
@CacheEvict
 ↓
Remove Outdated Employee List
```

```text
PUT
 ↓
@CachePut
 ↓
Update Individual Employee Cache
```

```text
DELETE
 ↓
@CacheEvict
 ↓
Remove Deleted Employee Cache
```

These annotations help reduce unnecessary database queries and maintain cache consistency.

## 26. Transaction-Aware Caching

I configured RedisCacheManager using:

```java
.transactionAware()
```

**Why?**

Suppose an employee is updated inside a database transaction, but the transaction fails and rolls back.

The cache should not be updated with information from an unsuccessful transaction.

The intended flow is:

```text
Database Operation
        ↓
Database Transaction
        ↓
Successful Commit?
     /       \
   Yes        No
    ↓          ↓
Update or    Rollback
Evict Cache    ↓
          No Deferred Cache Change
```

Transaction-aware caching allows supported cache updates and evictions to be deferred until a successful Spring-managed database transaction commit.

This helps maintain consistency between MySQL and Redis.

Important: Transaction-aware caching does not make MySQL and Redis part of a single atomic transaction.

## 27. Test Redis Caching Using Postman

The existing department employee API can be used to test caching.

```http
GET http://localhost:8080/api/employees/getEmployeeByDepartmentId/5
```

To verify whether MySQL queries are executed, Hibernate SQL logging can be enabled.

```properties
spring.jpa.show-sql=true
```

A temporary message can also be added inside the service method.

```java
System.out.println("Fetching employees from MySQL");
```

First request — expected behavior:

```text
Cache Miss
    ↓
Service Method Executes
    ↓
MySQL Query Executes
    ↓
Data Stored in Redis
```

Second request — expected behavior:

```text
Cache Hit
    ↓
Data Retrieved From Redis
    ↓
Cached Service Method Not Executed
```

The corresponding employee database query should not execute again while the cache entry remains valid.

## 28. Verify Cached Data Using Redis CLI

To connect to Redis:

```bash
docker exec -it practice-redis redis-cli
```

To find application-specific cache keys:

```bash
SCAN 0 MATCH employee-app:v1:*
```

If SCAN returns a non-zero cursor, continue scanning using that cursor until it returns zero.

Example cache keys:

```text
employee-app:v1:employeesByDepartment::5

employee-app:v1:employees::101
```

To retrieve the cached department employee list:

```bash
GET employee-app:v1:employeesByDepartment::5
```

To retrieve individual employee information:

```bash
GET employee-app:v1:employees::101
```

Expected individual employee result:

```json
{
    "id": 101,
    "name": "Rahul",
    "salary": 50000,
    "departmentName": "IT"
}
```

To check the remaining expiration time:

```bash
TTL employee-app:v1:employees::101
```

TTL returns the remaining expiration time in seconds.

```text
Positive value → Remaining expiration time

-1 → Key exists without expiration

-2 → Key does not exist
```

**Why?**

Redis CLI helps verify:

- Whether data is being cached.
- Whether JSON serialization is working.
- Whether the correct cache key is generated.
- Whether expiration is configured correctly.
- Whether cache updates and invalidation are working.

## 29. Verify @Cacheable, @CachePut and @CacheEvict

### Verify @Cacheable

Step 1: Send a GET request for employee information.

Step 2: Verify that the application fetches data from MySQL.

Step 3: Verify that the cache key exists in Redis.

Step 4: Send the same GET request again.

Expected result:

```text
First Request  → MySQL + Redis Cache Creation

Second Request → Redis Cache Hit
```

### Verify @CachePut

Step 1: Retrieve employee 101 and verify the cached salary.

```bash
GET employee-app:v1:employees::101
```

Initial salary:

```text
50000
```

Step 2: Update the employee's salary to 60000 using the employee update API.

Step 3: Check Redis again.

```bash
GET employee-app:v1:employees::101
```

Expected result:

```json
{
    "id": 101,
    "name": "Rahul",
    "salary": 60000,
    "departmentName": "IT"
}
```

The existing cache entry should contain the updated information.

### Verify @CacheEvict

Step 1: Retrieve employees belonging to department 5.

```http
GET /api/employees/getEmployeeByDepartmentId/5
```

Step 2: Verify that the cache key exists.

```bash
GET employee-app:v1:employeesByDepartment::5
```

Step 3: Create a new employee in department 5.

```http
POST /api/employees/department/5
```

Step 4: Check the old cache entry.

```bash
GET employee-app:v1:employeesByDepartment::5
```

Expected response:

```text
(nil)
```

Step 5: Send the GET request again.

The application should retrieve updated employee information from MySQL and store the updated result in Redis.

## 30. Final Architecture — Redis Caching

### Read Operation — @Cacheable

```text
Client / Postman
        ↓
REST API
        ↓
EmployeeController
        ↓
Spring Cache Interceptor
        ↓
RedisCacheManager
        ↓
Redis Cache
        ↓
Data Available?
    /       \
  Yes        No
   ↓          ↓
JSON       EmployeeService
Deserialization    ↓
   ↓       EmployeeRepository
Return Data        ↓
                 MySQL
                   ↓
           EmployeeResponse DTO
                   ↓
           JSON Serialization
                   ↓
              Store Redis
                   ↓
              Return Data
```

### Update Operation — @CachePut

```text
Client / Postman
        ↓
EmployeeController
        ↓
EmployeeService
        ↓
Update Employee in MySQL
        ↓
Successful Operation
        ↓
Return Updated EmployeeResponse
        ↓
@CachePut
        ↓
Update Redis Cache
```

Affected department-list caches should also be invalidated.

### Create or Delete Operation — @CacheEvict

```text
Client / Postman
        ↓
EmployeeController
        ↓
EmployeeService
        ↓
Create or Delete Employee in MySQL
        ↓
Successful Operation
        ↓
@CacheEvict
        ↓
Remove Outdated Redis Cache
```

## 31. Interview Questions and Answers

### What is Redis?

Redis is an in-memory data store commonly used for caching. In my application, I use Redis to cache frequently accessed employee information and reduce unnecessary MySQL queries.

### Why did you implement Redis?

I implemented Redis to avoid repeatedly querying the database for the same employee information. Frequently accessed data is stored in Redis, which helps reduce database load and improve API response time.

### What is a cache hit and cache miss?

A cache hit occurs when requested information is already available in Redis.

A cache miss occurs when requested information is unavailable in Redis, so the application retrieves it from MySQL and stores the result in Redis.

### What caching pattern did you use?

I used the Cache-Aside Pattern. The application first checks Redis. If the requested information is unavailable, it retrieves the information from MySQL and stores it in Redis for subsequent requests.

### Why did you use JSON serialization?

I used Jackson JSON serialization instead of Java native serialization because JSON is human-readable, easier to debug and does not require DTOs to implement Serializable.

### What is RedisCacheManager?

RedisCacheManager manages Redis-backed caches in Spring Boot. I configured it to support JSON serialization, TTL, cache key prefixes and transaction-aware caching.

### What is TTL?

TTL stands for Time to Live. It defines how long a cached entry remains available before expiring. I configured a TTL of 10 minutes for cached employee information.

### What is @Cacheable?

@Cacheable checks whether the requested information is available in the cache. If it is available, the cached result is returned. Otherwise, the method executes and its result is stored in the cache.

### What is @CachePut?

@CachePut always executes the annotated method and stores its returned result in the cache. I use it to refresh cached employee information after a database update.

### What is @CacheEvict?

@CacheEvict removes cached information. I use it to invalidate outdated cache entries whenever employee information changes.

### What is the difference between @Cacheable and @CachePut?

@Cacheable skips method execution when cached information is available.

@CachePut always executes the method and updates the cached result.

### How do you maintain cache consistency?

I use @CachePut to update individual cached employee information and @CacheEvict to remove outdated cache entries. I also configured TTL and transaction-aware caching to help manage cached data and coordinate cache changes with database transactions.

### Why did you configure transaction-aware caching?

I configured transaction-aware caching to allow supported cache updates and evictions to occur after a successful Spring-managed database transaction commit. This reduces the risk of changing cached information when a database transaction fails.

### How do you verify whether Redis caching is working?

I use Postman to send repeated API requests, Hibernate SQL logs to verify whether database queries are executed and Redis CLI to inspect cached keys, JSON values and TTL.

## How to Explain Redis Implementation in an Interview

As part of database and performance optimization in my Spring Boot Employee Management application, I integrated Redis caching to reduce unnecessary database queries and improve API response time.

I used Docker to run Redis locally and integrated it with Spring Boot using Spring Data Redis and Spring Cache.

Instead of using default Java native serialization, I created a custom Redis configuration using RedisCacheManager and Jackson JSON serialization.

I configured a TTL of 10 minutes, string key serialization, application-specific cache key prefixes, cache versioning, null value handling and transaction-aware caching.

I implemented three Spring caching annotations: @Cacheable, @CachePut and @CacheEvict.

I used @Cacheable to cache frequently accessed employee information, @CachePut to update cached information after database updates, and @CacheEvict to remove outdated cache entries whenever employee information changes.

My application follows the Cache-Aside Pattern, where Redis is checked first. If the requested information is unavailable, the application retrieves it from MySQL and stores it in Redis.

MySQL remains the primary source of truth, while Redis acts as a performance optimization layer.

I can verify cache hits, cache misses, cache updates, cache invalidation, JSON serialization and expiration using Postman, Hibernate SQL logs and Redis CLI.

This approach helps reduce database load, improve API response time and maintain cache consistency.
