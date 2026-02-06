package src;

import java.time.LocalDate;
import java.util.UUID;

public class ReservationService {

    private final InventoryService inventoryService;
    private final ReservationRepository repository;
    private final LockManager lock;

    public ReservationService(
            InventoryService inventoryService,
            ReservationRepository repository,
            LockManager lock
    ) {
        this.inventoryService = inventoryService;
        this.repository = repository;
        this.lock = lock;
    }

    public Reservation bookRoom(
            String roomId,
            LocalDate in,
            LocalDate out
    ) {

        // 1. Build lock key (what we are protecting)
        String lockKey = "lock:room:" + roomId + ":" + in + ":" + out;
        String ownerId = UUID.randomUUID().toString();

        // 2. Try to acquire lock BEFORE touching shared state
        boolean acquired = lock.acquire(lockKey, ownerId, 10_000);

        if (!acquired) {
            throw new IllegalStateException("Room is being booked by someone else");
        }

        try {
            // 3. Critical section (ONLY ONE THREAD ENTERS)
            inventoryService.assertAvailable(roomId, in, out);

            Reservation reservation = new Reservation(
                    UUID.randomUUID().toString(),
                    roomId,
                    in,
                    out,
                    ReservationStatus.HELD
            );

            repository.save(reservation);
            return reservation;

        }catch (ConstraintViolationException e) {
             throw new IllegalStateException("Room already booked (DB constraint)", e); 
        }
        finally {
            // 4. ALWAYS release lock
            lock.release(lockKey, ownerId);
        }
    }
}
