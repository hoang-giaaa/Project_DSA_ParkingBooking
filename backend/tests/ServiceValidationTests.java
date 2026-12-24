import model.ParkingBay;
import service.ParkingManagerService;

/** Reject invalid bay edits before attempting any database operation. */
public final class ServiceValidationTests {
    public static void main(String[] args) throws Exception {
        var service = new ParkingManagerService();
        invalid(() -> service.saveBay(null, true));
        invalid(() -> service.saveBay(new ParkingBay(0, "A", "AVAILABLE", "MEDIUM", "STANDARD"), true));
        invalid(() -> service.saveBay(new ParkingBay(1, "A", "OCCUPIED", "MEDIUM", "STANDARD"), true));
        invalid(() -> service.saveBay(new ParkingBay(1, null, "AVAILABLE", "MEDIUM", "STANDARD"), true));
        invalid(() -> service.saveBay(new ParkingBay(1, "A", "AVAILABLE", "UNKNOWN", "STANDARD"), true));
        invalid(() -> service.saveBay(new ParkingBay(1, "A", "AVAILABLE", "MEDIUM", "UNKNOWN"), false));
        invalid(() -> ParkingManagerService.positiveId("2147483648"));
        invalid(() -> ParkingManagerService.positiveId("-1"));
        if (ParkingManagerService.positiveId(" 12 ") != 12) throw new AssertionError("Valid ID rejected");
        System.out.println("Service validation tests passed (no MySQL required).");
    }

    private static void invalid(Action action) throws Exception {
        try { action.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("Invalid operation accepted");
    }
    @FunctionalInterface private interface Action { void run() throws Exception; }
}
