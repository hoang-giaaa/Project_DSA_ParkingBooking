package dao;

import database.DBConnection;
import dsa.CustomHashMap;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.Booking;
import model.ParkingBay;

public final class ParkingOperationsDAO {
    public record Revenue(int ticket, int lot, String bay, String plate,
                          LocalDateTime exit, BigDecimal fee) {}
    private record Vehicle(int id, String size) {}
    private record Visit(int ticket, int lot, String bay, Integer booking, LocalDateTime entry) {}

    public void editBay(int lot, String bay, String size, String type, boolean maintenance,
                        boolean delete) throws SQLException {
        transact(conn -> {
            lockEditableBay(conn, lot, bay);
            String active = """
                    SELECT 1 FROM BOOKING WHERE lot_id = ? AND bay_number = ?
                      AND BookingStatus IN ('PENDING', 'CONFIRMED') AND EndTime > CURRENT_TIMESTAMP
                    LIMIT 1
                    """;
            if (exists(conn, active, lot, bay)) {
                throw new IllegalArgumentException("Ô còn lịch đặt đang hiệu lực hoặc sắp tới.");
            }
            if (delete) {
                if (exists(conn, "SELECT 1 FROM BOOKING WHERE lot_id = ? AND bay_number = ? LIMIT 1", lot, bay)
                        || exists(conn, "SELECT 1 FROM PARKINGLOGS WHERE lot_id = ? AND bay_number = ? LIMIT 1",
                                lot, bay)) {
                    throw new IllegalArgumentException("Ô có lịch sử. Hãy chuyển sang bảo trì.");
                }
                update(conn, "DELETE FROM PARKINGBAY WHERE lot_id = ? AND bay_number = ?", lot, bay);
            } else {
                update(conn, """
                        UPDATE PARKINGBAY SET bay_size = ?, bay_type = ?, bay_status = ?
                        WHERE lot_id = ? AND bay_number = ?
                        """, size, type, maintenance ? "MAINTENANCE" : "AVAILABLE", lot, bay);
            }
            return null;
        });
    }

    public int checkInBooking(int booking, int staff) throws SQLException {
        try (var conn = DBConnection.getConnection(); var statement = query(conn, """
                SELECT b.lot_id, b.bay_number, v.LicensePlate FROM BOOKING b
                JOIN VEHICLE v ON v.VehicleID = b.VehicleID WHERE b.BookingID = ?
                """, booking); var rows = statement.executeQuery()) {
            if (!rows.next()) throw new IllegalArgumentException("Mã đặt chỗ không tồn tại.");
            return checkIn(rows.getInt(1), rows.getString(2), rows.getString(3), booking, staff);
        }
    }

    public int checkIn(int lot, String bay, String plate, Integer booking, int staff) throws SQLException {
        return transact(conn -> {
            String size = lockEditableBay(conn, lot, bay);
            if (exists(conn, "SELECT 1 FROM PARKINGBAY WHERE lot_id = ? AND bay_number = ? AND bay_status = 'MAINTENANCE'",
                    lot, bay)) {
                throw new IllegalArgumentException("Ô đang bảo trì.");
            }
            Vehicle vehicle;
            try (var statement = query(conn, """
                    SELECT VehicleID, VehicleSize FROM VEHICLE WHERE LicensePlate = ? FOR UPDATE
                    """, plate); var rows = statement.executeQuery()) {
                if (!rows.next()) throw new IllegalArgumentException("Biển số chưa được đăng ký.");
                vehicle = new Vehicle(rows.getInt(1), rows.getString(2));
            }
            if (exists(conn, "SELECT 1 FROM PARKINGLOGS WHERE VehicleID = ? AND check_out_time IS NULL",
                    vehicle.id())) {
                throw new IllegalArgumentException("Xe đã có lượt gửi đang mở.");
            }
            if (!exists(conn, "SELECT 1 FROM VEHICLE_BAY_SIZE WHERE vehicle_size = ? AND bay_size = ?",
                    vehicle.size(), size)) {
                throw new IllegalArgumentException("Kích thước xe không phù hợp với ô.");
            }
            if (booking != null) {
                if (!exists(conn, """
                        SELECT 1 FROM BOOKING WHERE BookingID = ? AND lot_id = ? AND bay_number = ?
                          AND VehicleID = ? AND BookingStatus IN ('PENDING', 'CONFIRMED')
                          AND StartTime <= CURRENT_TIMESTAMP AND EndTime > CURRENT_TIMESTAMP
                        FOR UPDATE
                        """, booking, lot, bay, vehicle.id())) {
                    throw new IllegalArgumentException("Mã đặt chỗ không khớp hoặc ngoài khung giờ.");
                }
            } else if (exists(conn, """
                    SELECT 1 FROM BOOKING WHERE lot_id = ? AND bay_number = ?
                      AND BookingStatus IN ('PENDING', 'CONFIRMED')
                      AND StartTime <= CURRENT_TIMESTAMP AND EndTime > CURRENT_TIMESTAMP
                    """, lot, bay)) {
                throw new IllegalArgumentException("Ô đang có lịch. Nhập mã đặt chỗ để check-in.");
            }
            try (var statement = conn.prepareStatement("""
                    INSERT INTO PARKINGLOGS (lot_id, bay_number, VehicleID, BookingID, UserID)
                    VALUES (?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS)) {
                bind(statement, lot, bay, vehicle.id(), booking, staff);
                statement.executeUpdate();
                try (var keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Missing parking ticket ID.");
                    update(conn, """
                            UPDATE PARKINGBAY SET bay_status = 'OCCUPIED'
                            WHERE lot_id = ? AND bay_number = ?
                            """, lot, bay);
                    return keys.getInt(1);
                }
            }
        });
    }

    public BigDecimal checkOut(String plate, Integer ticket) throws SQLException {
        return transact(conn -> {
            var byPlate = new CustomHashMap<String, Visit>();
            var byTicket = new CustomHashMap<Integer, Visit>();
            try (var statement = query(conn, """
                    SELECT p.log_id, p.lot_id, p.bay_number, p.BookingID, p.check_in_time, v.LicensePlate
                    FROM PARKINGLOGS p JOIN VEHICLE v ON v.VehicleID = p.VehicleID
                    WHERE p.check_out_time IS NULL AND p.bay_number IS NOT NULL
                    """); var rows = statement.executeQuery()) {
                while (rows.next()) {
                    var visit = new Visit(rows.getInt(1), rows.getInt(2), rows.getString(3),
                            rows.getObject(4, Integer.class), rows.getObject(5, LocalDateTime.class));
                    byPlate.put(normalizePlate(rows.getString(6)), visit);
                    byTicket.put(visit.ticket(), visit);
                }
            }
            Visit visit = ticket == null ? byPlate.get(plate) : byTicket.get(ticket);
            if (visit == null || (!plate.isEmpty() && !visit.equals(byPlate.get(plate)))) {
                throw new IllegalArgumentException("Không tìm thấy lượt gửi đang mở khớp thông tin.");
            }
            if (!exists(conn, """
                    SELECT 1 FROM PARKINGBAY WHERE lot_id = ? AND bay_number = ?
                      AND bay_status = 'OCCUPIED' FOR UPDATE
                    """, visit.lot(), visit.bay()) || !exists(conn, """
                    SELECT 1 FROM PARKINGLOGS WHERE log_id = ? AND check_out_time IS NULL FOR UPDATE
                    """, visit.ticket())) {
                throw new IllegalArgumentException("Trạng thái ô hoặc vé đã thay đổi. Hãy tải lại.");
            }
            LocalDateTime exit;
            try (var statement = query(conn, "SELECT CURRENT_TIMESTAMP"); var rows = statement.executeQuery()) {
                rows.next();
                exit = rows.getObject(1, LocalDateTime.class);
            }
            var duration = new Booking();
            duration.setLotId(visit.lot());
            duration.setStartTime(Timestamp.valueOf(visit.entry()));
            duration.setEndTime(Timestamp.valueOf(exit));
            BigDecimal fee = BookingPricing.total(conn, duration);
            update(conn, "UPDATE PARKINGLOGS SET check_out_time = ?, parking_fee = ? WHERE log_id = ?",
                    exit, fee, visit.ticket());
            update(conn, "UPDATE PARKINGBAY SET bay_status = 'AVAILABLE' WHERE lot_id = ? AND bay_number = ?",
                    visit.lot(), visit.bay());
            if (visit.booking() != null) {
                update(conn, """
                        UPDATE BOOKING SET BookingStatus = 'COMPLETED'
                        WHERE BookingID = ? AND BookingStatus IN ('PENDING', 'CONFIRMED')
                        """, visit.booking());
            }
            return fee;
        });
    }

    public List<Revenue> revenue() throws SQLException {
        List<Revenue> result = new ArrayList<>();
        try (var conn = DBConnection.getConnection(); var statement = query(conn, """
                SELECT p.log_id, p.lot_id, p.bay_number, v.LicensePlate, p.check_out_time, p.parking_fee
                FROM PARKINGLOGS p JOIN VEHICLE v ON v.VehicleID = p.VehicleID
                WHERE p.parking_fee IS NOT NULL
                """); var rows = statement.executeQuery()) {
            while (rows.next()) {
                result.add(new Revenue(rows.getInt(1), rows.getInt(2), rows.getString(3),
                        rows.getString(4), rows.getObject(5, LocalDateTime.class), rows.getBigDecimal(6)));
            }
        }
        return result;
    }

    public static String normalizePlate(String plate) {
        return plate.strip().toUpperCase(java.util.Locale.ROOT);
    }

    private static String lockEditableBay(Connection conn, int lot, String bay) throws SQLException {
        try (var statement = query(conn, """
                SELECT bay_status, bay_size FROM PARKINGBAY WHERE lot_id = ? AND bay_number = ? FOR UPDATE
                """, lot, bay); var rows = statement.executeQuery()) {
            if (!rows.next() || "OCCUPIED".equals(rows.getString(1))) {
                throw new IllegalArgumentException("Ô không tồn tại hoặc đang có xe.");
            }
            return rows.getString(2);
        }
    }

    private static boolean exists(Connection conn, String sql, Object... args) throws SQLException {
        try (var statement = query(conn, sql, args); var rows = statement.executeQuery()) {
            return rows.next();
        }
    }

    private static void update(Connection conn, String sql, Object... args) throws SQLException {
        try (var statement = query(conn, sql, args)) {
            statement.executeUpdate();
        }
    }

    private static PreparedStatement query(Connection conn, String sql, Object... args) throws SQLException {
        var statement = conn.prepareStatement(sql);
        try {
            bind(statement, args);
            return statement;
        } catch (SQLException ex) {
            statement.close();
            throw ex;
        }
    }

    private static void bind(PreparedStatement statement, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
    }

    @FunctionalInterface
    private interface Transaction<T> {
        T run(Connection conn) throws SQLException;
    }

    private static <T> T transact(Transaction<T> operation) throws SQLException {
        try (var conn = DBConnection.getConnection()) {
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            conn.setAutoCommit(false);
            try {
                T result = operation.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollback) {
                    ex.addSuppressed(rollback);
                }
                throw ex;
            }
        }
    }
}
