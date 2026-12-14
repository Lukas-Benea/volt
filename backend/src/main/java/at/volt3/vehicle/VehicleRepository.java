package at.volt3.vehicle;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class VehicleRepository implements PanacheRepositoryBase<Vehicle, UUID> {

    public List<Vehicle> listForUser(UUID userId) {
        return list("userId = ?1 order by active desc, createdAt", userId);
    }

    public Optional<Vehicle> findOwned(UUID id, UUID userId) {
        return find("id = ?1 and userId = ?2", id, userId).firstResultOptional();
    }

    public Optional<Vehicle> findActive(UUID userId) {
        return find("userId = ?1 and active = true", userId).firstResultOptional();
    }

    public void deactivateAll(UUID userId) {
        update("active = false where userId = ?1 and active = true", userId);
        getEntityManager().flush();
    }
}
