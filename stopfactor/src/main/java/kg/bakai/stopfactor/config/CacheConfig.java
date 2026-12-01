package kg.bakai.stopfactor.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/** Turns on @Cacheable; the caches and their TTL are set in application.properties (spring.cache.*). */
@Configuration
@EnableCaching
public class CacheConfig {
}
