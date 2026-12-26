package com.MoonCrest.journalApp;

import com.MoonCrest.journalApp.config.CacheConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CacheConfigurationTests {

    @Test
    void cacheFailuresAreLoggedAndDoNotBreakDatabaseBackedOperations() {
        Cache cache = mock(Cache.class);
        when(cache.getName()).thenReturn("journalCache");
        CacheErrorHandler errorHandler =
                new CacheConfiguration().errorHandler();
        RuntimeException failure =
                new IllegalStateException("Redis unavailable");

        assertDoesNotThrow(() ->
                errorHandler.handleCacheGetError(
                        failure,
                        cache,
                        "entry-key"
                )
        );
        assertDoesNotThrow(() ->
                errorHandler.handleCachePutError(
                        failure,
                        cache,
                        "entry-key",
                        new Object()
                )
        );
        assertDoesNotThrow(() ->
                errorHandler.handleCacheEvictError(
                        failure,
                        cache,
                        "entry-key"
                )
        );
        assertDoesNotThrow(() ->
                errorHandler.handleCacheClearError(failure, cache)
        );
    }
}
