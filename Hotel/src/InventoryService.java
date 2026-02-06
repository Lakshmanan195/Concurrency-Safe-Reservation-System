package src;

import java.time.LocalDate;
import java.util.List;

public class InventoryService {

    private final ReservationRepository repository;

    public InventoryService(ReservationRepository repository) {
        this.repository = repository;
    }

    public void assertAvailable(String roomId, LocalDate in, LocalDate out) {
        List<Reservation> existing = repository.findByRoom(roomId);

        for (Reservation r : existing) {
            if (r.overlaps(in, out)) {
                throw new IllegalStateException("Room already booked");
            }
        }
    }
}