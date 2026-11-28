package ma.uir.awd.dao;

import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface ReservationDao extends JpaRepository<Reservation, Long> {

    /** Number of active reservations of this vehicle that overlap [start, end] (parameterised query). */
    @Query("select count(r) from Reservation r where r.vehicle.id = :vehicleId "
            + "and r.status in :statuses and r.startDate <= :end and r.endDate >= :start")
    long countConflicts(@Param("vehicleId") Long vehicleId,
                        @Param("statuses") Collection<ReservationStatus> statuses,
                        @Param("start") LocalDate start,
                        @Param("end") LocalDate end);

    List<Reservation> findByCustomerUsernameOrderByStartDateDesc(String username);

    List<Reservation> findByStatusOrderByStartDateAsc(ReservationStatus status);
}
