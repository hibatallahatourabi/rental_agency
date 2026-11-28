package ma.uir.awd.service;

import ma.uir.awd.dao.EquipmentDao;
import ma.uir.awd.dao.ReservationDao;
import ma.uir.awd.dao.UserDao;
import ma.uir.awd.dao.VehicleDao;
import ma.uir.awd.entity.*;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.impl.ReservationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationServiceImplTest {

    private ReservationDao reservationDao;
    private VehicleDao vehicleDao;
    private UserDao userDao;
    private ReservationServiceImpl service;
    private Vehicle vehicle;
    private final LocalDate start = LocalDate.now().plusDays(2);
    private final LocalDate end = LocalDate.now().plusDays(5);

    @BeforeEach
    void setUp() {
        reservationDao = mock(ReservationDao.class);
        vehicleDao = mock(VehicleDao.class);
        userDao = mock(UserDao.class);
        service = new ReservationServiceImpl(reservationDao, vehicleDao, userDao, mock(EquipmentDao.class));

        AppUser customer = new AppUser();
        customer.setUsername("customer1");
        when(userDao.findByUsername("customer1")).thenReturn(Optional.of(customer));

        vehicle = new Vehicle();
        vehicle.setStatus(VehicleStatus.AVAILABLE);
        when(vehicleDao.lockById(1L)).thenReturn(Optional.of(vehicle));
    }

    @Test
    void overlappingReservationIsRefused() {
        when(reservationDao.countConflicts(eq(1L), any(), eq(start), eq(end))).thenReturn(1L);

        assertThrows(BusinessException.class,
                () -> service.create("customer1", 1L, start, end, List.of()));
        verify(reservationDao, never()).save(any(Reservation.class));
    }

    @Test
    void vehicleUnderMaintenanceCannotBeBooked() {
        vehicle.setStatus(VehicleStatus.MAINTENANCE);

        assertThrows(BusinessException.class,
                () -> service.create("customer1", 1L, start, end, List.of()));
        verify(reservationDao, never()).countConflicts(anyLong(), any(), any(), any());
        verify(reservationDao, never()).save(any(Reservation.class));
    }

    @Test
    void freeVehicleIsBooked() {
        when(reservationDao.countConflicts(eq(1L), any(), eq(start), eq(end))).thenReturn(0L);
        when(reservationDao.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation r = service.create("customer1", 1L, start, end, List.of());

        assertEquals(ReservationStatus.CONFIRMED, r.getStatus());
        assertEquals(start, r.getStartDate());
    }

    @Test
    void returnDateBeforePickupIsRefused() {
        assertThrows(BusinessException.class,
                () -> service.create("customer1", 1L, end, start, List.of()));
    }
}
