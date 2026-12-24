USE ParkingBookingSystem;

ALTER TABLE PARKINGLOGS
    ADD COLUMN bay_number VARCHAR(20) NULL,
    ADD COLUMN parking_fee DECIMAL(10,2) NULL,
    ADD CONSTRAINT fk_visit_bay FOREIGN KEY (lot_id, bay_number)
        REFERENCES PARKINGBAY(lot_id, bay_number) ON UPDATE CASCADE,
    ADD INDEX idx_visit_vehicle_exit (VehicleID, check_out_time),
    ADD INDEX idx_visit_booking_exit (BookingID, check_out_time);
