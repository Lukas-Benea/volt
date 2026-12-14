package at.volt3.user;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "user_settings")
public class UserSettings extends PanacheEntityBase {

    public enum UnitSystem { KM, MI }

    public enum Theme { SYSTEM, LIGHT, DARK }

    @Id
    @Column(name = "user_id")
    public UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit_system", nullable = false)
    public UnitSystem unitSystem = UnitSystem.KM;

    @Column(name = "avoid_highways", nullable = false)
    public boolean avoidHighways;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Theme theme = Theme.SYSTEM;

    @Column(name = "default_reserve_pct", nullable = false)
    public short defaultReservePct = 15;

    @Column(name = "default_charge_target_pct", nullable = false)
    public short defaultChargeTargetPct = 80;

    @Column(name = "price_home_kwh", nullable = false)
    public BigDecimal priceHomeKwh = new BigDecimal("0.30");

    @Column(name = "price_ac_kwh", nullable = false)
    public BigDecimal priceAcKwh = new BigDecimal("0.49");

    @Column(name = "price_dc_kwh", nullable = false)
    public BigDecimal priceDcKwh = new BigDecimal("0.69");

    @Column(nullable = false, length = 3)
    public String currency = "EUR";

    @Column(nullable = false)
    public String locale = "en";

    public static UserSettings defaultsFor(UUID userId) {
        UserSettings s = new UserSettings();
        s.userId = userId;
        return s;
    }
}
