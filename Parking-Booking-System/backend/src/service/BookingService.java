package service;

import dao.BookingDAO;
import dao.ParkingBayDAO;
import dsa.BookingIntervalTree;
import dsa.BookingIntervalTree.Interval;
import dsa.CustomHashMap;
import dsa.SlotMinHeap;
import model.Booking;
import model.ParkingBay;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Comparator;
import java.time.Instant;
import dsa.SortingAlgorithms;

public class BookingService {
    public record BayAvailability(ParkingBay bay, boolean overlaps, boolean compatible) {
        public boolean canBook() {
            return compatible && !overlaps && !"MAINTENANCE".equals(bay.getBayStatus());
        }
    }

    public record Availability(List<BayAvailability> bays, Optional<ParkingBay> suggestedBay) {}

    private final BookingDAO bookingDAO;

    public BookingService() {
        this.bookingDAO = new BookingDAO();
    }

    // 1. VALIDATE BOOKING
    private void validateBooking(Booking booking)
            throws IllegalArgumentException {

        if (booking == null) {
            throw new IllegalArgumentException(
                    "Booking cannot be null.");
        }

        if (booking.getUserID() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid User ID.");
        }

        if (booking.getVehicleID() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid Vehicle ID.");
        }

        if (booking.getLotId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid Parking Lot ID.");
        }

        if (booking.getBayNumber() == null
                || booking.getBayNumber().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Parking bay number cannot be empty.");
        }

        if (booking.getStartTime() == null
                || booking.getEndTime() == null) {
            throw new IllegalArgumentException(
                    "Booking time cannot be empty.");
        }

        if (!booking.getEndTime().after(
                booking.getStartTime())) {
            throw new IllegalArgumentException(
                    "End time must be after start time.");
        }
    }

    // 3. CHECK BOOKING AVAILABILITY
    public boolean checkAvailability(Booking booking)
            throws SQLException {

        validateBooking(booking);

        return !bookingDAO.hasOverlappingBooking(
                booking.getLotId(),
                booking.getBayNumber(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getBookingID()
        );
    }

    public Optional<ParkingBay> suggestBay(int lotId, int vehicleId, Timestamp start, Timestamp end)
            throws SQLException {
        return preview(lotId, vehicleId, start, end).suggestedBay();
    }

    public Availability preview(int lotId, int vehicleId, Timestamp start, Timestamp end)
            throws SQLException {
        if (lotId <= 0 || vehicleId <= 0) {
            throw new IllegalArgumentException("Lot and vehicle IDs must be positive.");
        }
        if (start == null || end == null || !start.before(end)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        var bayDAO = new ParkingBayDAO();
        var ranks = new CustomHashMap<String, Integer>();
        for (var candidate : bayDAO.getCompatibleBays(lotId, vehicleId)) {
            ranks.put(candidate.bay().getBayNumber(), candidate.fitRank());
        }
        var startInstant = start.toInstant();
        var endInstant = end.toInstant();
        var schedules = new CustomHashMap<String, BookingIntervalTree>();

        // Build a fresh scheduling index. The booking transaction validates the final choice again.
        for (Booking booking : bookingDAO.getActiveBookingsForLot(lotId)) {
            var schedule = schedules.get(booking.getBayNumber());
            if (schedule == null) {
                schedule = new BookingIntervalTree();
                schedules.put(booking.getBayNumber(), schedule);
            }
            schedule.insert(new Interval(booking.getBookingID(),
                    booking.getStartTime().toInstant(), booking.getEndTime().toInstant()));
        }

        var available = new ArrayList<SlotMinHeap.Candidate>();
        var states = new ArrayList<BayAvailability>();
        for (var bay : bayDAO.getBaysByLotId(lotId)) {
            var schedule = schedules.get(bay.getBayNumber());
            Integer rank = ranks.get(bay.getBayNumber());
            boolean overlaps = schedule != null && schedule.hasOverlap(startInstant, endInstant, 0);
            var state = new BayAvailability(bay, overlaps, rank != null);
            states.add(state);
            if (state.canBook()) available.add(new SlotMinHeap.Candidate(bay, rank));
        }
        states.sort(Comparator.comparing(state -> state.bay().getBayNumber()));
        var suggestion = Optional.ofNullable(new SlotMinHeap(available).peek()).map(SlotMinHeap.Candidate::bay);
        return new Availability(List.copyOf(states), suggestion);
    }

    public Booking reserveForCustomer(int userId, int vehicleId, int lotId, String bayNumber,
                                      Timestamp start, Timestamp end) throws SQLException {
        if (start == null || !start.toInstant().isAfter(Instant.now())) {
            throw new IllegalArgumentException("Giờ bắt đầu phải ở tương lai.");
        }
        var booking = new Booking(0, start, end, null, null, null, userId, vehicleId, lotId, bayNumber);
        if (!createBooking(booking)) throw new SQLException("Không thể lưu lượt đặt chỗ.");
        return booking;
    }

    public boolean cancelForCustomer(int userId, int bookingId) throws SQLException {
        if (userId <= 0 || bookingId <= 0) throw new IllegalArgumentException("Mã tài khoản hoặc lượt đặt không hợp lệ.");
        return bookingDAO.cancelBookingForUser(bookingId, userId);
    }

    public List<Booking> customerHistory(int userId) throws SQLException {
        var records = getBookingsByUserId(userId).toArray(Booking[]::new);
        SortingAlgorithms.mergeSort(records, Comparator.comparing(Booking::getStartTime).reversed());
        return List.of(records);
    }

    public boolean createBooking(Booking booking) throws SQLException {
        validateBooking(booking);
        booking.setBookingStatus("PENDING");
        return bookingDAO.insertBooking(booking);
    }

    // 5. GET ALL BOOKINGS
    public List<Booking> getAllBookings()
            throws SQLException {

        return bookingDAO.getAllBookings();
    }

    // 6. GET BOOKING BY ID
    public Booking getBookingById(int bookingID)
            throws SQLException {

        if (bookingID <= 0) {
            throw new IllegalArgumentException(
                    "Invalid Booking ID.");
        }

        return bookingDAO.getBookingById(bookingID);
    }

    // 7. GET BOOKINGS BY USER
    public List<Booking> getBookingsByUserId(int userID)
            throws SQLException {

        if (userID <= 0) {
            throw new IllegalArgumentException(
                    "Invalid User ID.");
        }

        return bookingDAO.getBookingsByUserId(userID);
    }

    // 8. GET BOOKINGS BY STATUS
    public List<Booking> getBookingsByStatus(String status)
            throws SQLException {

        validateStatus(status);

        return bookingDAO.getBookingsByStatus(status);
    }

    public boolean updateBooking(Booking booking) throws SQLException {
        validateBooking(booking);
        if (booking.getBookingID() <= 0) {
            throw new IllegalArgumentException("Invalid booking ID.");
        }
        return bookingDAO.updateBooking(booking);
    }

    public boolean cancelBooking(int bookingID) throws SQLException {
        if (bookingID <= 0) {
            throw new IllegalArgumentException("Invalid booking ID.");
        }
        return bookingDAO.cancelBooking(bookingID);
    }

    // 11. UPDATE BOOKING STATUS
    public boolean updateBookingStatus(
            int bookingID,
            String status) throws SQLException {

        if (bookingDAO.getBookingById(bookingID) == null) {
            throw new IllegalArgumentException(
                    "Booking does not exist.");
        }

        validateStatus(status);

        return bookingDAO.updateBookingStatus(
                bookingID, status.toUpperCase(java.util.Locale.ROOT));
    }

    // 12. VALIDATE STATUS
    private void validateStatus(String status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Booking status cannot be empty.");
        }

        String value = status.toUpperCase(java.util.Locale.ROOT);

        if (!value.equals("PENDING")
                && !value.equals("CONFIRMED")
                && !value.equals("COMPLETED")
                && !value.equals("CANCELLED")
                && !value.equals("EXPIRED")) {

            throw new IllegalArgumentException(
                    "Invalid booking status.");
        }
    }
}
