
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
import tools.jackson.databind.type.TypeFactory;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class RedisConfig {

    @Bean
    public RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory) { /*This object provides connections to your
            Redis server. Spring Boot automatically configures it using your application.properties:
            spring.data.redis.port=6380*/

        JavaType listType = TypeFactory.createDefaultInstance() /*Define the return type*/
                .constructCollectionType(
                        List.class,
                        EmployeeResponse.class
                );

//        This is responsible for converting between Java objects and JSON.
//        serializer class remains the same (JacksonJsonRedisSerializer).
//         Only the target data type and serializer instance will be different.

        JacksonJsonRedisSerializer<List<EmployeeResponse>>
                serializer = new JacksonJsonRedisSerializer<>(listType);

//        This gives us the default Redis cache configuration, which we customize
//        according to our application's requirements.

        RedisCacheConfiguration config =
                RedisCacheConfiguration.defaultCacheConfig()

                        .entryTtl(Duration.ofMinutes(10)) /*-->Cached data will expire after 10 minute*/

                        .disableCachingNullValues()

                        .computePrefixWith(
                                name -> "employee-app:v1:" + name + "::"
                        )

//        Stores Redis keys as readable strings.
                        .serializeKeysWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(new StringRedisSerializer())
                        )
//        Stores Redis values as JSON.
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(serializer)
                        );

//        RedisCacheManager responsible for providing caches that support storing,
//        retrieving and removing cached data.

        return RedisCacheManager.builder(connectionFactory)
                .withCacheConfiguration(
                        "employeesByDepartment", config
                )
                .disableCreateOnMissingCache()
                .transactionAware()
                .build();
    }
}
