package ma.uir.awd.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "rentals")
public class Rental {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", unique = true)
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id")
    private AppUser agent;

    @Column(nullable = false)
    private LocalDate pickupDate;

    @Column(nullable = false)
    private int pickupMileage;

    @Column(nullable = false)
    private int pickupFuel;

    private LocalDate returnDate;

    private Integer returnMileage;

    private Integer returnFuel;

    public Rental() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Reservation getReservation() { return reservation; }
    public void setReservation(Reservation reservation) { this.reservation = reservation; }
    public AppUser getAgent() { return agent; }
    public void setAgent(AppUser agent) { this.agent = agent; }
    public LocalDate getPickupDate() { return pickupDate; }
    public void setPickupDate(LocalDate pickupDate) { this.pickupDate = pickupDate; }
    public int getPickupMileage() { return pickupMileage; }
    public void setPickupMileage(int pickupMileage) { this.pickupMileage = pickupMileage; }
    public int getPickupFuel() { return pickupFuel; }
    public void setPickupFuel(int pickupFuel) { this.pickupFuel = pickupFuel; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public Integer getReturnMileage() { return returnMileage; }
    public void setReturnMileage(Integer returnMileage) { this.returnMileage = returnMileage; }
    public Integer getReturnFuel() { return returnFuel; }
    public void setReturnFuel(Integer returnFuel) { this.returnFuel = returnFuel; }
}
