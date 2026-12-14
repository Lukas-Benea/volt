package at.volt3.vehicle;

import at.volt3.planning.core.Connector;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class VehicleDtos {

    private VehicleDtos() {}

    public record VehicleRequest(
            Long modelId,
            @Size(max = 40) String nickname,
            @NotBlank @Size(max = 40) String make,
            @NotBlank @Size(max = 60) String model,
            @NotNull @DecimalMin("10") @DecimalMax("250") BigDecimal usableBatteryKwh,
            @NotNull @DecimalMin("8") @DecimalMax("50") BigDecimal consumptionKwh100km,
            @NotNull @DecimalMin("0") @DecimalMax("500") BigDecimal maxDcKw,
            @NotNull @DecimalMin("2") @DecimalMax("43") BigDecimal maxAcKw,
            @NotEmpty Set<Connector> connectors,
            @Min(600) @Max(4000) int massKg,
            @Min(0) @Max(100) int lastSocPct) {}

    public record SocRequest(@Min(0) @Max(100) int socPct) {}

    public record VehicleDto(
            UUID id,
            Long modelId,
            String nickname,
            String make,
            String model,
            String label,
            BigDecimal usableBatteryKwh,
            BigDecimal consumptionKwh100km,
            BigDecimal maxDcKw,
            BigDecimal maxAcKw,
            Set<Connector> connectors,
            int massKg,
            int lastSocPct,
            int ratedRangeKm,
            boolean active) {

        public static VehicleDto of(Vehicle v) {
            return new VehicleDto(v.id, v.modelId, v.nickname, v.make, v.model, v.label(), v.usableBatteryKwh,
                    v.consumptionKwh100km, v.maxDcKw, v.maxAcKw, parseConnectors(v.connectors), v.massKg, v.lastSocPct,
                    v.ratedRangeKm(), v.active);
        }
    }

    public record VehicleModelDto(
            Long id,
            String make,
            String model,
            String variant,
            int yearFrom,
            BigDecimal usableBatteryKwh,
            BigDecimal consumptionKwh100km,
            BigDecimal maxDcKw,
            BigDecimal maxAcKw,
            Set<Connector> connectors,
            int massKg) {

        public static VehicleModelDto of(VehicleModel m) {
            return new VehicleModelDto(m.id, m.make, m.model, m.variant, m.yearFrom, m.usableBatteryKwh,
                    m.consumptionKwh100km, m.maxDcKw, m.maxAcKw, parseConnectors(m.connectors), m.massKg);
        }
    }

    static Set<Connector> parseConnectors(String[] raw) {
        return Arrays.stream(raw).map(Connector::valueOf).collect(Collectors.toCollection(
                () -> java.util.EnumSet.noneOf(Connector.class)));
    }
}
