package com.MoonCrest.journalApp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class CacheConfiguration implements CachingConfigurer {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(CacheConfiguration.class);

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(
                    RuntimeException exception,
                    Cache cache,
                    Object key) {
                logCacheFailure("read", exception, cache);
            }

            @Override
            public void handleCachePutError(
                    RuntimeException exception,
                    Cache cache,
                    Object key,
                    Object value) {
                logCacheFailure("write", exception, cache);
            }

            @Override
            public void handleCacheEvictError(
                    RuntimeException exception,
                    Cache cache,
                    Object key) {
                logCacheFailure("evict", exception, cache);
            }

            @Override
            public void handleCacheClearError(
                    RuntimeException exception,
                    Cache cache) {
                logCacheFailure("clear", exception, cache);
            }

            private void logCacheFailure(
                    String operation,
                    RuntimeException exception,
                    Cache cache) {
                LOGGER.warn(
                        "Redis cache {} failed for cache '{}'; continuing without cache",
                        operation,
                        cache.getName(),
                        exception
                );
            }
        };
    }
}
