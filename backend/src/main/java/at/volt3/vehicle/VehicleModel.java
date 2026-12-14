package at.volt3.vehicle;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Catalog entry from the seed migration; read only. */
@Entity
@Table(name = "vehicle_model")
public class VehicleModel extends PanacheEntityBase {

    @Id
    public Long id;

    public String make;
    public String model;
    public String variant;

    @Column(name = "year_from")
    public short yearFrom;

    @Column(name = "usable_battery_kwh")
    public BigDecimal usableBatteryKwh;

    @Column(name = "consumption_kwh_100km")
    public BigDecimal consumptionKwh100km;

    @Column(name = "max_dc_kw")
    public BigDecimal maxDcKw;

    @Column(name = "max_ac_kw")
    public BigDecimal maxAcKw;

    public String[] connectors;

    @Column(name = "mass_kg")
    public int massKg;
}
