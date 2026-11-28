package ma.uir.awd.dao;

import ma.uir.awd.entity.Rental;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RentalDao extends JpaRepository<Rental, Long> {

    Optional<Rental> findByReservationId(Long reservationId);

    /** Rentals not yet returned (car is out). */
    List<Rental> findByReturnDateIsNullOrderByPickupDateAsc();

    List<Rental> findByAgentUsername(String username, Pageable pageable);

    /** Whole history, read through the DAO to train the ML model. Oldest first. */
    @Query("select r from Rental r join fetch r.reservation res join fetch res.vehicle v "
            + "join fetch v.category join fetch res.customer "
            + "where r.returnDate is not null order by res.startDate, r.id")
    List<Rental> findCompletedForTraining();

    @Query("select count(r) from Rental r where r.reservation.customer.id = :customerId and r.returnDate is not null")
    long countCompletedByCustomer(@Param("customerId") Long customerId);

    @Query("select count(r) from Rental r where r.reservation.customer.id = :customerId "
            + "and r.returnDate is not null and r.returnDate > r.reservation.endDate")
    long countLateByCustomer(@Param("customerId") Long customerId);
}
