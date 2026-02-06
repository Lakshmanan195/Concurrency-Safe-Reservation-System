package src;
import java.time.LocalDate;

public class Reservation {

    private final String reservationId;
    private final String roomId;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private ReservationStatus status;

    public Reservation(
            String reservationId,
            String roomId,
            LocalDate checkIn,
            LocalDate checkOut,
            ReservationStatus status
    ) {
        this.reservationId = reservationId;
        this.roomId = roomId;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.status = status;
    }

    public boolean overlaps(LocalDate in, LocalDate out) {
        return !(checkOut.isBefore(in) || checkIn.isAfter(out));
    }

    public void confirm() {
        if (status != ReservationStatus.HELD) {
            throw new IllegalStateException("Only HELD reservations can be confirmed");
        }
        this.status = ReservationStatus.CONFIRMED;
    }

    public void cancel() {
        this.status = ReservationStatus.CANCELLED;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getRoomId() {
        return roomId;
    }
    public LocalDate getCheckIn() {
        return checkIn;
    }
    
    public LocalDate getCheckOut() {
        return checkOut;
    }
}
