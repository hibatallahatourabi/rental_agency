package ma.uir.awd.dao;

import ma.uir.awd.entity.Invoice;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InvoiceDao extends JpaRepository<Invoice, Long> {

    @Query("select i from Invoice i where i.rental.reservation.customer.username = :username order by i.issuedAt desc")
    List<Invoice> findByCustomer(@Param("username") String username);

    List<Invoice> findAllByOrderByIssuedAtDesc(Pageable pageable);

    @Query("select i.issuedAt, i.total from Invoice i")
    List<Object[]> findDatesAndTotals();

    @Query("select c.name, sum(i.total) from Invoice i join i.rental r join r.reservation res "
            + "join res.vehicle v join v.category c group by c.name order by sum(i.total) desc")
    List<Object[]> revenueByCategory();
}
