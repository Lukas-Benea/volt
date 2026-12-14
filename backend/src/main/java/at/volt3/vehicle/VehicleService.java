package at.volt3.vehicle;

import at.volt3.common.error.ApiException;
import at.volt3.planning.core.Connector;
import at.volt3.vehicle.VehicleDtos.VehicleDto;
import at.volt3.vehicle.VehicleDtos.VehicleModelDto;
import at.volt3.vehicle.VehicleDtos.VehicleRequest;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@ApplicationScoped
public class VehicleService {

    @Inject
    VehicleRepository vehicles;

    @Transactional
    public List<VehicleDto> list(UUID userId) {
        return vehicles.listForUser(userId).stream().map(VehicleDto::of).toList();
    }

    @Transactional
    public VehicleDto create(UUID userId, VehicleRequest req) {
        Vehicle v = new Vehicle();
        v.userId = userId;
        apply(v, req);
        v.active = vehicles.findActive(userId).isEmpty();
        vehicles.persist(v);
        return VehicleDto.of(v);
    }

    @Transactional
    public VehicleDto update(UUID userId, UUID id, VehicleRequest req) {
        Vehicle v = owned(userId, id);
        apply(v, req);
        return VehicleDto.of(v);
    }

    @Transactional
    public VehicleDto updateSoc(UUID userId, UUID id, int socPct) {
        Vehicle v = owned(userId, id);
        v.lastSocPct = (short) socPct;
        return VehicleDto.of(v);
    }

    /** Deleting the active vehicle hands "active" to the oldest remaining one. */
    @Transactional
    public void delete(UUID userId, UUID id) {
        Vehicle v = owned(userId, id);
        boolean wasActive = v.active;
        vehicles.delete(v);
        vehicles.flush();
        if (wasActive) {
            vehicles.listForUser(userId).stream().findFirst().ifPresent(next -> next.active = true);
        }
    }

    @Transactional
    public VehicleDto activate(UUID userId, UUID id) {
        Vehicle v = owned(userId, id);
        if (!v.active) {
            vehicles.deactivateAll(userId);
            v.active = true;
        }
        return VehicleDto.of(v);
    }

    @Transactional
    public Vehicle activeOrThrow(UUID userId, UUID requestedId) {
        if (requestedId != null) {
            return owned(userId, requestedId);
        }
        return vehicles.findActive(userId).orElseThrow(() ->
                new ApiException(409, "NO_VEHICLE", "Add a vehicle in your garage before planning a trip."));
    }

    public List<VehicleModelDto> models(String query) {
        if (query == null || query.isBlank()) {
            return VehicleModel.<VehicleModel>listAll(Sort.by("make").and("model").and("variant"))
                    .stream().map(VehicleModelDto::of).toList();
        }
        String like = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
        return VehicleModel.<VehicleModel>list(
                        "lower(make || ' ' || model || ' ' || variant) like ?1",
                        Sort.by("make").and("model").and("variant"), like)
                .stream().map(VehicleModelDto::of).toList();
    }

    private Vehicle owned(UUID userId, UUID id) {
        return vehicles.findOwned(id, userId).orElseThrow(() -> ApiException.notFound("Vehicle"));
    }

    private static void apply(Vehicle v, VehicleRequest req) {
        v.modelId = req.modelId();
        v.nickname = req.nickname() == null || req.nickname().isBlank() ? null : req.nickname().trim();
        v.make = req.make().trim();
        v.model = req.model().trim();
        v.usableBatteryKwh = req.usableBatteryKwh();
        v.consumptionKwh100km = req.consumptionKwh100km();
        v.maxDcKw = req.maxDcKw();
        v.maxAcKw = req.maxAcKw();
        v.connectors = req.connectors().stream().map(Connector::name).sorted().toArray(String[]::new);
        v.massKg = req.massKg();
        v.lastSocPct = (short) req.lastSocPct();
    }
}
