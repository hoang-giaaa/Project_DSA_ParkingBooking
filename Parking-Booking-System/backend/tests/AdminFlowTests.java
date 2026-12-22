import dao.BookingDAO;
import dao.ParkingLotDAO;
import dao.VehicleDAO;
import database.DBConnection;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.UUID;
import model.Booking;
import model.ParkingBay;
import model.Vehicle;
import service.AuthService;
import service.BookingService;
import service.ParkingManagerService;

public final class AdminFlowTests {
    public static void main(String[] args) throws Exception {
        check(Boolean.getBoolean("parking.adminTest"), "Run against an isolated demo database only.");
        var auth = new AuthService();
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String email = "admin-qa-" + tag + "@example.invalid";
        char[] password = ("Admin-test-" + tag).toCharArray();
        try {
            auth.register("Quản trị kiểm thử", email, password);
            int user = auth.login(email, password).orElseThrow().id();
            try (var conn = DBConnection.getConnection(); var promote = conn.prepareStatement(
                    "UPDATE USER SET account_role = 'ADMIN' WHERE UserID = ?")) {
                promote.setInt(1, user);
                promote.executeUpdate();
            }
            check(auth.login(email, password).isEmpty(), "Admin entered customer route");
            check(auth.loginAccount(email, password).orElseThrow() instanceof AuthService.Admin admin && admin.id() == user, "Admin login failed");
            String plate = "AD-" + tag;
            int vehicle = new VehicleDAO().insertVehicle(
                    new Vehicle(0, plate, "Demo", "City", null, "CAR", user));
            int lot = new ParkingLotDAO().getAllParkingLots().stream()
                    .filter(item -> "DSA Central".equals(item.getLotName()))
                    .findFirst().orElseThrow().getLotId();
            String number = "QA-" + tag, temporary = "DEL-" + tag;
            var bay = new ParkingBay(lot, number, "AVAILABLE", "MEDIUM", "STANDARD");
            var service = new ParkingManagerService();
            service.saveBay(bay, true);
            var unused = new ParkingBay(lot, temporary, "AVAILABLE", "MEDIUM", "STANDARD");
            service.saveBay(unused, true);
            service.deleteBay(unused);
            bay.setBayStatus("MAINTENANCE");
            service.saveBay(bay, false);
            invalid(() -> service.checkIn(Integer.toString(lot), number, plate, "", user));
            bay.setBayStatus("AVAILABLE");
            bay.setBayType("VIP");
            service.saveBay(bay, false);
            var bookings = new BookingService();
            Timestamp now;
            try (var conn = DBConnection.getConnection(); var statement = conn.createStatement();
                 var rows = statement.executeQuery("SELECT CURRENT_TIMESTAMP")) {
                rows.next();
                now = rows.getTimestamp(1);
            }
            var reservation = new Booking(0, Timestamp.valueOf(now.toLocalDateTime().minusMinutes(5)),
                    Timestamp.valueOf(now.toLocalDateTime().plusHours(1)), null, null, null,
                    user, vehicle, lot, number);
            check(new BookingDAO().insertBooking(reservation), "Could not seed current reservation");
            int booking = reservation.getBookingID();
            invalid(() -> service.checkIn(Integer.toString(lot), number, plate, "", user));
            int ticket = service.checkIn("", "", "", Integer.toString(booking), user);
            invalid(() -> service.deleteBay(bay));
            check(!bookings.cancelForCustomer(user, booking), "Booking cancelled after check-in");
            // Simulate elapsed time without making the test sleep for a full parking session.
            try (var conn = DBConnection.getConnection(); var adjust = conn.prepareStatement("""
                    UPDATE PARKINGLOGS SET check_in_time = CURRENT_TIMESTAMP - INTERVAL 2 MINUTE
                    WHERE log_id = ?
                    """)) {
                adjust.setInt(1, ticket);
                adjust.executeUpdate();
            }
            var restarted = new ParkingManagerService();
            var fee = restarted.checkOut("", Integer.toString(ticket));
            check(fee.signum() > 0, "A chargeable stay produced no parking fee");
            invalid(() -> service.checkOut(plate, ""));
            service.checkIn(Integer.toString(lot), number, plate, "", user);
            restarted.checkOut(plate, "");
            var future = new Booking(0, Timestamp.valueOf(now.toLocalDateTime().plusDays(2)),
                    Timestamp.valueOf(now.toLocalDateTime().plusDays(2).plusHours(1)), null, null, null,
                    user, vehicle, lot, number);
            check(new BookingDAO().insertBooking(future), "Could not seed future reservation");
            invalid(() -> service.checkIn(Integer.toString(lot), number, plate, "", user));
            check(bookings.cancelForCustomer(user, future.getBookingID()), "Could not cancel future reservation");
            check(bookings.customerHistory(user).stream().anyMatch(item -> item.getBookingID() == booking
                    && "COMPLETED".equals(item.getBookingStatus())), "Booking not completed");
            var report = service.getRevenue(false);
            check(report.equals(service.getRevenue(true)), "Sorting algorithms disagree");
            check(report.stream().anyMatch(row -> row.ticket() == ticket && fee.equals(row.fee())),
                    "Missing persisted parking fee");
            check(service.getAdminBays().stream().anyMatch(item -> number.equals(item.getBayNumber())
                    && "AVAILABLE".equals(item.getBayStatus()) && "VIP".equals(item.getBayType())),
                    "Bay update or release missing");
            AdminSwingChecks.run(email, password);
        } finally {
            Arrays.fill(password, '\0');
        }
        System.out.println("Admin authentication, CRUD, gate and revenue checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void invalid(Action action) throws Exception {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected validation failure");
    }

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }
}
