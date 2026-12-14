package at.volt3.trip;

import at.volt3.planning.core.Connector;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "trip_charging_stop")
public class TripChargingStop extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id")
    public Trip trip;

    @Column(nullable = false)
    public short position;

    @Column(name = "ocm_id")
    public Long ocmId;

    @Column(nullable = false)
    public String name;

    public String operator;
    public double lat;
    public double lon;

    @Column(name = "power_kw", nullable = false)
    public BigDecimal powerKw;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Connector connector;

    @Column(name = "route_km", nullable = false)
    public BigDecimal routeKm;

    @Column(name = "arrive_soc_pct")
    public short arriveSocPct;

    @Column(name = "depart_soc_pct")
    public short departSocPct;

    @Column(name = "charge_s")
    public int chargeS;

    @Column(name = "cost_estimate", nullable = false)
    public BigDecimal costEstimate;
}
