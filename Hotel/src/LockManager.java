package src;
public interface LockManager {

    /**
     * Tries to acquire a lock for a given key.
     *
     * @param key       the resource to lock (e.g., room + date)
     * @param ownerId   unique identifier of the caller
     * @param ttlMillis time-to-live for the lock (ignored for now)
     * @return true if lock acquired, false otherwise
     */
    boolean acquire(String key, String ownerId, long ttlMillis);

    /**
     * Releases the lock only if owned by the caller.
     *
     * @param key     the resource key
     * @param ownerId the owner attempting release
     * @return true if released, false otherwise
     */
    boolean release(String key, String ownerId);
}

