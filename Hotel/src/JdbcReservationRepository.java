package src;

import java.sql.*;
//import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcReservationRepository implements ReservationRepository{

    private final Connection connection;

    public JdbcReservationRepository(Connection connection) {
        this.connection = connection;
    }

    public void save(Reservation reservation) {

        String sql = """
            INSERT INTO reservations
            (reservation_id, room_id, check_in, check_out, status)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, reservation.getReservationId());
            stmt.setString(2, reservation.getRoomId());
            stmt.setDate(3, Date.valueOf(reservation.getCheckIn()));
            stmt.setDate(4, Date.valueOf(reservation.getCheckOut()));
            stmt.setString(5, reservation.getStatus().name());

            stmt.executeUpdate();

        } catch (SQLException e) {
            // This is the DB constraint saving you
            throw new RuntimeException(
                "Database rejected overlapping reservation", e
            );
        }
    }

    public List<Reservation> findByRoom(String roomId) {

        String sql = """
            SELECT reservation_id, room_id, check_in, check_out, status
            FROM reservations
            WHERE room_id = ?
              AND status NOT IN ('CANCELLED', 'EXPIRED')
        """;

        List<Reservation> result = new ArrayList<>();

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, roomId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(new Reservation(
                        rs.getString("reservation_id"),
                        rs.getString("room_id"),
                        rs.getDate("check_in").toLocalDate(),
                        rs.getDate("check_out").toLocalDate(),
                        ReservationStatus.valueOf(rs.getString("status"))
                    ));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return result;
    }
}
