package at.volt3.vehicle;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vehicle")
public class Vehicle extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    public UUID userId;

    @Column(name = "model_id")
    public Long modelId;

    public String nickname;

    @Column(nullable = false)
    public String make;

    @Column(nullable = false)
    public String model;

    @Column(name = "usable_battery_kwh", nullable = false)
    public BigDecimal usableBatteryKwh;

    @Column(name = "consumption_kwh_100km", nullable = false)
    public BigDecimal consumptionKwh100km;

    @Column(name = "max_dc_kw", nullable = false)
    public BigDecimal maxDcKw;

    @Column(name = "max_ac_kw", nullable = false)
    public BigDecimal maxAcKw;

    @Column(nullable = false)
    public String[] connectors;

    @Column(name = "mass_kg", nullable = false)
    public int massKg;

    @Column(name = "last_soc_pct", nullable = false)
    public short lastSocPct = 80;

    @Column(nullable = false)
    public boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();

    /** Range on a full battery at rated consumption, in km. */
    public int ratedRangeKm() {
        return usableBatteryKwh.multiply(BigDecimal.valueOf(100))
                .divide(consumptionKwh100km, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public String label() {
        String base = make + " " + model;
        return nickname == null || nickname.isBlank() ? base : nickname + " (" + base + ")";
    }
}
