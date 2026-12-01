import dao.ParkingLotDAO;
import dao.VehicleDAO;
import database.DBConnection;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import model.Vehicle;
import service.AuthService;
import service.BookingService;

public final class CustomerFlowTests {
    public static void main(String[] args) throws Exception {
        check(Boolean.getBoolean("parking.customerTest"), "Run against an isolated demo database only.");
        var auth = new AuthService();
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String email = "customer-" + tag + "@example.invalid";
        String otherEmail = "other-" + tag + "@example.invalid";
        char[] password = ("Unit-test-" + tag).toCharArray();
        try {
            auth.register("Khách kiểm thử", email.toUpperCase(java.util.Locale.ROOT), password);
            auth.register("Khách thứ hai", otherEmail, password);
            expectInvalid(() -> auth.register("Tên khác", email, password));
            check(auth.login(email, "incorrect-password".toCharArray()).isEmpty(), "Wrong password accepted");
            check(auth.login("dsa-manager@example.invalid", password).isEmpty(), "Fixture accepted as customer");
            var customer = auth.login(email, password).orElseThrow();
            var other = auth.login(otherEmail, password).orElseThrow();
            int vehicle = new VehicleDAO().insertVehicle(
                    new Vehicle(0, "QA-" + tag, "Demo", "City", null, "CAR", customer.id()));
            int lot = new ParkingLotDAO().getAllParkingLots().stream()
                    .filter(item -> "DSA Central".equals(item.getLotName()))
                    .findFirst().orElseThrow().getLotId();
            int fullLot = new ParkingLotDAO().getAllParkingLots().stream()
                    .filter(item -> "DSA Riverside".equals(item.getLotName()))
                    .findFirst().orElseThrow().getLotId();
            LocalDate day;
            try (var connection = DBConnection.getConnection();
                 var statement = connection.createStatement();
                 var rows = statement.executeQuery("SELECT CURRENT_DATE + INTERVAL 1 DAY")) {
                rows.next();
                day = rows.getDate(1).toLocalDate();
            }
            var start = Timestamp.valueOf(day.atTime(9, 0));
            var end = Timestamp.valueOf(day.atTime(10, 0));
            var service = new BookingService();
            var full = service.preview(fullLot, vehicle, start, end);
            check(full.bays().size() == 20 && full.suggestedBay().isEmpty(), "Full-lot preview is incorrect");
            var preview = service.preview(lot, vehicle, start, end);
            String bay = preview.suggestedBay().orElseThrow().getBayNumber();
            check(preview.bays().stream().anyMatch(state -> bay.equals(state.bay().getBayNumber()) && state.canBook()),
                    "Suggested bay is not bookable");
            expectInvalid(() -> service.reserveForCustomer(other.id(), vehicle, lot, bay, start, end));

            var pool = Executors.newFixedThreadPool(2);
            try {
                var ready = new CountDownLatch(1);
                java.util.concurrent.Callable<Boolean> place = () -> {
                    ready.await();
                    try {
                        service.reserveForCustomer(customer.id(), vehicle, lot, bay, start, end);
                        return true;
                    } catch (IllegalArgumentException exception) {
                        if (!exception.getMessage().contains("already booked")) throw exception;
                        return false;
                    }
                };
                var first = pool.submit(place);
                var second = pool.submit(place);
                ready.countDown();
                check(first.get(30, TimeUnit.SECONDS) != second.get(30, TimeUnit.SECONDS), "Expected one reservation");
            } finally {
                pool.shutdownNow();
            }
            var history = service.customerHistory(customer.id());
            check(history.size() == 1 && history.get(0).getTotalAmount().signum() > 0, "History or price is invalid");
            check(service.customerHistory(other.id()).isEmpty(), "History leaked to another account");
            int id = history.get(0).getBookingID();
            check(!service.cancelForCustomer(other.id(), id), "Another customer could cancel");
            check(service.cancelForCustomer(customer.id(), id), "Owner could not cancel");
            check(!service.cancelForCustomer(customer.id(), id), "Cancellation succeeded twice");
            check("CANCELLED".equals(service.customerHistory(customer.id()).get(0).getBookingStatus()), "Missing cancelled state");
            check(service.preview(lot, vehicle, start, end).suggestedBay().orElseThrow().getBayNumber().equals(bay),
                    "Cancelled reservation did not release the bay");

            CustomerSwingChecks.run(email, password, day);
        } finally {
            Arrays.fill(password, '\0');
        }
        System.out.println("Customer service and Swing interaction checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expectInvalid(Action action) throws Exception {
        try {
            action.run();
            throw new AssertionError("Invalid operation succeeded");
        } catch (IllegalArgumentException expected) {
            // The service rejected the operation.
        }
    }

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }
}
