package at.volt3.trip;

import at.volt3.planning.core.RouteProfile.ElevationSample;
import at.volt3.planning.core.Strategy;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A saved plan. Stores a snapshot, so it still shows what was planned when stations change. */
@Entity
@Table(name = "trip")
public class Trip extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    public UUID userId;

    @Column(name = "vehicle_id")
    public UUID vehicleId;

    @Column(name = "vehicle_label", nullable = false)
    public String vehicleLabel;

    @Column(nullable = false)
    public String title;

    @Column(name = "origin_label", nullable = false)
    public String originLabel;

    @Column(name = "origin_lat")
    public double originLat;

    @Column(name = "origin_lon")
    public double originLon;

    @Column(name = "destination_label", nullable = false)
    public String destinationLabel;

    @Column(name = "destination_lat")
    public double destinationLat;

    @Column(name = "destination_lon")
    public double destinationLon;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Strategy strategy;

    @Column(name = "start_soc_pct")
    public short startSocPct;

    @Column(name = "reserve_pct")
    public short reservePct;

    @Column(name = "arrival_soc_pct")
    public short arrivalSocPct;

    @Column(name = "distance_m")
    public int distanceM;

    @Column(name = "drive_s")
    public int driveS;

    @Column(name = "charge_s")
    public int chargeS;

    @Column(name = "energy_kwh", nullable = false)
    public BigDecimal energyKwh;

    @Column(name = "cost_estimate", nullable = false)
    public BigDecimal costEstimate;

    @Column(nullable = false, length = 3)
    public String currency;

    @Column(name = "co2_saved_g")
    public int co2SavedG;

    @Column(name = "temperature_c")
    public BigDecimal temperatureC;

    @Column(nullable = false)
    public String geometry;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "elevation_profile", nullable = false)
    public List<ElevationSample> elevationProfile = new ArrayList<>();

    @Column(name = "share_token")
    public String shareToken;

    @Column(name = "departure_at", nullable = false)
    public OffsetDateTime departureAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    public List<TripWaypoint> waypoints = new ArrayList<>();

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    public List<TripChargingStop> stops = new ArrayList<>();
}
