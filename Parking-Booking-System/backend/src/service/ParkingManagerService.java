package service;

import dao.ParkingLotDAO;
import dsa.ParkingTrie;
import dsa.SortingAlgorithms;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import model.ParkingLot;

public final class ParkingManagerService {
    private final ParkingLotDAO lotDAO = new ParkingLotDAO();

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
