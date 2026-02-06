package src;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.params.SetParams;

public class RedisLockManager implements LockManager {

    private static final String UNLOCK_SCRIPT =
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
            "return redis.call('del', KEYS[1]) " +
            "else return 0 end";

    private final JedisPool jedisPool;

    public RedisLockManager(String host, int port) {
        this.jedisPool = new JedisPool(host, port);
    }

    @Override
    public boolean acquire(String key, String ownerId, long ttlMillis) {

        try (Jedis jedis = jedisPool.getResource()) {

            String result = jedis.set(
                    key,
                    ownerId,
                    SetParams.setParams().nx().px(ttlMillis)
            );

            return "OK".equals(result);
        }
    }

    @Override
     public boolean release(String key, String ownerId) {

        try (Jedis jedis = jedisPool.getResource()) {

            Object result = jedis.eval(
                    UNLOCK_SCRIPT,
                    1,          // number of keys
                    key,        // KEYS[1]
                    ownerId     // ARGV[1]
            );

            return Long.valueOf(1).equals(result);
        }
    }
}
