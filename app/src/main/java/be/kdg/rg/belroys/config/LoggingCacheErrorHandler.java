package be.kdg.rg.belroys.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

/**
 * Keeps a broken cache from breaking the site.
 *
 * Spring's default handler rethrows, so an unreachable Redis turns every guest
 * menu request into a 500 - the cache would be taking down the page it exists
 * to speed up. Logging the failure and returning instead lets Spring carry on
 * and call the repository, which is what the cache was standing in front of.
 * Without Redis the menu is slower, not gone.
 *
 * The exception message is logged rather than the stack trace: while Redis is
 * down every request fails twice, and repeated stack traces would bury the
 * rest of the log.
 */
public class LoggingCacheErrorHandler implements CacheErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(LoggingCacheErrorHandler.class);

    @Override
    public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
        log.warn("Cache read failed on {} key {}, reading from the database instead: {}",
                cache.getName(), key, exception.toString());
    }

    @Override
    public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
        log.warn("Cache write failed on {} key {}, the page was served but nothing was cached: {}",
                cache.getName(), key, exception.toString());
    }

    /*
     * A failed eviction is the one that can serve wrong data: the menu changed
     * but an old copy may still be in Redis. The staff edit is still allowed to
     * succeed, and the time-to-live caps how long a missed eviction can last.
     */
    @Override
    public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
        log.warn("Cache eviction failed on {} key {}, entry stale until the time-to-live expires: {}",
                cache.getName(), key, exception.toString());
    }

    @Override
    public void handleCacheClearError(RuntimeException exception, Cache cache) {
        log.warn("Cache clear failed on {}, entries stale until the time-to-live expires: {}",
                cache.getName(), exception.toString());
    }
}
