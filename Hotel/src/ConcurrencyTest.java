package src;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
//import java.util.concurrent.locks.Lock;
public class ConcurrencyTest {

    public static void main(String[] args) throws InterruptedException {
        Connection connection = null;
        try {
            connection = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/hotel_db",
                "postgres",
                "admin"
            );
        } catch (SQLException e) {
            e.printStackTrace();
            return;
        }
        ReservationRepository repository = new JdbcReservationRepository(connection);
        //ReservationRepository repository = new InMemoryManagementRepository();
        InventoryService inventoryService = new InventoryService(repository);
        //LockManager lock=new InMemoryLockManager();
        LockManager lock = new RedisLockManager("localhost", 6379);
        ReservationService reservationService =
                new ReservationService(inventoryService, repository,lock);

        int threads = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);

        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await(); // all threads start together
                    reservationService.bookRoom(
                            "ROOM-101",
                            LocalDate.of(2026, 2, 10),
                            LocalDate.of(2026, 2, 12)
                    );
                    successCount.incrementAndGet();
                } catch (IllegalStateException e) {
                     // Expected: lock contention or already booked
                }
                catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown(); // GO
        doneLatch.await();
        executor.shutdown();
        System.out.println("Successful bookings: " + successCount.get());
    }
}

