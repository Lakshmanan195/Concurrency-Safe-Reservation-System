package src;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryManagementRepository implements ReservationRepository{

    private final List<Reservation> reservations = new CopyOnWriteArrayList<>();

    public void save(Reservation newReservation) {

        for (Reservation existing : reservations) {

            // Only active reservations matter
            if (existing.getStatus() == ReservationStatus.CANCELLED ||
                existing.getStatus() == ReservationStatus.EXPIRED) {
                continue;
            }

            // Same room + overlapping dates = violation
            if (existing.getRoomId().equals(newReservation.getRoomId())
                && existing.overlaps(
                        newReservation.getCheckIn(),
                        newReservation.getCheckOut())) {

                throw new ConstraintViolationException(
                        "DB constraint violation: overlapping reservation"
                );
            }
        }

        // If no conflict, persist
        reservations.add(newReservation);
    }

    public List<Reservation> findByRoom(String roomId) {
        List<Reservation> result = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getRoomId().equals(roomId)
                && r.getStatus() != ReservationStatus.CANCELLED
                && r.getStatus() != ReservationStatus.EXPIRED) {
                result.add(r);
            }
        }
        return result;
    }
}
