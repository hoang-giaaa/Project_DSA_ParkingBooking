package service;

import dao.ParkingLotDAO;
import dao.ParkingBayDAO;
import dao.ParkingOperationsDAO;
import java.math.BigDecimal;
import model.ParkingBay;
import dsa.ParkingTrie;
import dsa.SortingAlgorithms;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import model.ParkingLot;

public final class ParkingManagerService {
    private final ParkingLotDAO lotDAO = new ParkingLotDAO();

    private final ParkingBayDAO bays = new ParkingBayDAO();
    private final ParkingOperationsDAO operations = new ParkingOperationsDAO();

    public List<ParkingBay> getAdminBays() throws SQLException {
        return bays.getAllParkingBays().stream().sorted(Comparator.comparingInt(ParkingBay::getLotId)
                .thenComparing(ParkingBay::getBayNumber)).toList();
    }

    public void saveBay(ParkingBay bay, boolean create) throws SQLException {
        if (bay == null || bay.getLotId() <= 0) {
            throw new IllegalArgumentException("Hãy chọn bãi đỗ hợp lệ.");
        }
        if (!List.of("SMALL", "MEDIUM", "LARGE").contains(bay.getBaySize() == null ? "" : bay.getBaySize())
                || !List.of("STANDARD", "VIP", "EV_CHARGING", "DISABLED")
                        .contains(bay.getBayType() == null ? "" : bay.getBayType())
                || !List.of("AVAILABLE", "MAINTENANCE")
                        .contains(bay.getBayStatus() == null ? "" : bay.getBayStatus())) {
            throw new IllegalArgumentException("Kích cỡ, loại hoặc trạng thái ô không hợp lệ. Nhận/trả xe qua chức năng xe vào/ra.");
        }
        bay.setBayNumber(bayNumber(bay.getBayNumber()));
        if (create) {
            bays.insertParkingBay(bay);
        } else {
            operations.editBay(bay.getLotId(), bay.getBayNumber(), bay.getBaySize(),
                    bay.getBayType(), "MAINTENANCE".equals(bay.getBayStatus()), false);
        }
    }

    public void deleteBay(ParkingBay bay) throws SQLException {
        operations.editBay(bay.getLotId(), bay.getBayNumber(), null, null, false, true);
    }

    public int checkIn(String lot, String bay, String plate, String booking, int staff) throws SQLException {
        String normalized = ParkingOperationsDAO.normalizePlate(plate);
        Integer bookingId = booking.isBlank() ? null : positiveId(booking);
        if (bookingId != null && lot.isBlank() && bay.isBlank() && normalized.isEmpty()) {
            return operations.checkInBooking(bookingId, staff);
        }
        if (normalized.isEmpty()) throw new IllegalArgumentException("Hãy nhập biển số hoặc chỉ nhập mã đặt chỗ.");
        return operations.checkIn(positiveId(lot), bayNumber(bay), normalized, bookingId, staff);
    }

    public BigDecimal checkOut(String plate, String ticket) throws SQLException {
        if (plate.isBlank() && ticket.isBlank()) {
            throw new IllegalArgumentException("Hãy nhập biển số hoặc mã vé.");
        }
        return operations.checkOut(ParkingOperationsDAO.normalizePlate(plate),
                ticket.isBlank() ? null : positiveId(ticket));
    }

    public List<ParkingOperationsDAO.Revenue> getRevenue(boolean quick) throws SQLException {
        var items = operations.revenue().toArray(ParkingOperationsDAO.Revenue[]::new);
        var order = Comparator.comparing(ParkingOperationsDAO.Revenue::fee).reversed()
                .thenComparingInt(ParkingOperationsDAO.Revenue::ticket);
        if (quick) SortingAlgorithms.quickSort(items, order);
        else SortingAlgorithms.mergeSort(items, order);
        return List.of(items);
    }

    public static int positiveId(String value) {
        try {
            int id = Integer.parseInt(value.strip());
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {
            // Use the same message for invalid and out-of-range identifiers.
        }
        throw new IllegalArgumentException("Mã phải là số nguyên dương.");
    }

    private static String bayNumber(String value) {
        String number = value == null ? "" : value.strip();
        if (number.isEmpty() || number.length() > 20) {
            throw new IllegalArgumentException("Mã ô cần từ 1 đến 20 ký tự.");
        }
        return number;
    }

    public List<ParkingLot> suggestLots(String prefix, int limit) throws SQLException {
        var index = new ParkingTrie<ParkingLot>();
        for (ParkingLot lot : lotDAO.getAllParkingLots()) {
            index.insert(lot.getLotName(), lot);
            if (lot.getAddress() != null) index.insert(lot.getAddress(), lot);
        }
        return index.searchPrefix(prefix, limit);
    }

    public List<ParkingLot> getLotsSortedByName() throws SQLException {
        ParkingLot[] lots = lotDAO.getAllParkingLots().toArray(ParkingLot[]::new);
        SortingAlgorithms.quickSort(lots,
                Comparator.comparing(ParkingLot::getLotName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(ParkingLot::getLotId));
        return List.of(lots);
    }
}
