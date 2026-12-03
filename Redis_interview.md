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
