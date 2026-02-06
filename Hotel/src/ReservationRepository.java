package src;
//import java.util.ArrayList;
import java.util.List;
//import java.util.concurrent.CopyOnWriteArrayList;
public interface ReservationRepository {
    public void save(Reservation newReservation) ;
    public List<Reservation> findByRoom(String roomId);
}
