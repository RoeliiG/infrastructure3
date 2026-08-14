package be.kdg.rg.belroys.config;

import be.kdg.rg.belroys.service.MenuItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.type.TypeFactory;

import java.time.Duration;
import java.util.List;

/**
 * Caching is switched on in one place rather than annotated across the app,
 * so there is a single file to point at when asked how the cache is set up.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    public static final String MENU_CACHE = "guestMenu";
    public static final String SPIRITS_CACHE = "menuSpirits";

    private static final TypeFactory TYPES = TypeFactory.createDefaultInstance();

    /**
     * Defining this bean means Spring Boot stops building the cache
     * configuration from the spring.cache.redis.* properties itself, so the
     * time-to-live is read back in here. The property file stays the one place
     * the value is written.
     */
    @Bean
    public RedisCacheConfiguration cacheConfiguration(
            @Value("${spring.cache.redis.time-to-live}") Duration timeToLive) {

        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(timeToLive)

                // Nothing cached here is ever null, and storing nulls would hide
                // a bug behind a cache hit.
                .disableCachingNullValues();
    }

    /*
     * The default value serializer is JDK serialization, which cannot write a
     * JPA entity holding a lazy collection. Both caches therefore store JSON,
     * and each one is told the exact type it holds.
     *
     * Naming the type is what makes the round trip safe. The generic serializer
     * writes the runtime class into the JSON instead, and List.of() and
     * Stream.toList() return a non-public JDK list class that it cannot write a
     * type id for - the value is stored, but reading it back throws. Pinning
     * the type also keeps the stored JSON clean enough to read with redis-cli.
     */
    @Bean
    public RedisCacheManagerBuilderCustomizer cacheTypes(RedisCacheConfiguration base) {
        return builder -> builder
                .withCacheConfiguration(MENU_CACHE, jsonCache(base, listOf(MenuItem.class)))
                .withCacheConfiguration(SPIRITS_CACHE, jsonCache(base, listOf(String.class)));
    }

    private RedisCacheConfiguration jsonCache(RedisCacheConfiguration base, JavaType type) {
        return base.serializeValuesWith(
                SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(type)));
    }

    private JavaType listOf(Class<?> element) {
        return TYPES.constructCollectionType(List.class, element);
    }

    /*
     * Spring's default handler rethrows, so a Redis outage would turn the guest
     * menu into a 500. This one logs and returns, and Spring then falls through
     * to the repository.
     *
     * It has to be handed over by implementing CachingConfigurer. Declaring a
     * CacheErrorHandler as a plain @Bean compiles and starts, but the cache
     * interceptor never picks it up and the default behaviour stays in place.
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
