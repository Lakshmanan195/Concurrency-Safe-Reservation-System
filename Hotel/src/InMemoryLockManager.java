package src;

import java.util.concurrent.ConcurrentHashMap;

public class InMemoryLockManager implements LockManager {

    /**
     * Map structure:
     * key   -> lock identifier (resource)
     * value -> ownerId
     */
    private final ConcurrentHashMap<String, String> locks = new ConcurrentHashMap<>();

    @Override
    public boolean acquire(String key, String ownerId, long ttlMillis) {
        // putIfAbsent is atomic:
        // - returns null if key was absent (lock acquired)
        // - returns existing value if key already present
        return locks.putIfAbsent(key, ownerId) == null;
    }

    @Override
    public boolean release(String key, String ownerId) {
        // Remove ONLY if the caller owns the lock
        return locks.remove(key, ownerId);
    }
}
