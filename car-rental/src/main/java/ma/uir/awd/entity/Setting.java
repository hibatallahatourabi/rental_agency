package ma.uir.awd.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "app_settings")
public class Setting {

    @Id
    private Long id;

    @Column(nullable = false, precision = 6, scale = 4)
    private BigDecimal vatRate;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal lateFeeRate;

    public Setting() { }

    public Setting(Long id, BigDecimal vatRate, BigDecimal lateFeeRate) {
        this.id = id; this.vatRate = vatRate; this.lateFeeRate = lateFeeRate;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getVatRate() { return vatRate; }
    public void setVatRate(BigDecimal vatRate) { this.vatRate = vatRate; }
    public BigDecimal getLateFeeRate() { return lateFeeRate; }
    public void setLateFeeRate(BigDecimal lateFeeRate) { this.lateFeeRate = lateFeeRate; }
}
