package at.volt3.trip;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class TripRepository implements PanacheRepositoryBase<Trip, UUID> {

    public List<Trip> page(UUID userId, int page, int size) {
        return find("userId = ?1 order by createdAt desc", userId).page(Page.of(page, size)).list();
    }

    public long countFor(UUID userId) {
        return count("userId", userId);
    }

    public Optional<Trip> findOwned(UUID id, UUID userId) {
        return find("id = ?1 and userId = ?2", id, userId).firstResultOptional();
    }

    public Optional<Trip> findByShareToken(String token) {
        return find("shareToken", token).firstResultOptional();
    }

    /** km, CO₂ grams, trips, energy, stops for one user. */
    public Object[] totals(UUID userId) {
        return getEntityManager().createQuery("""
                        select coalesce(sum(t.distanceM), 0), coalesce(sum(t.co2SavedG), 0), count(t),
                               coalesce(sum(t.energyKwh), 0), coalesce(sum(size(t.stops)), 0)
                        from Trip t where t.userId = :user""", Object[].class)
                .setParameter("user", userId)
                .getSingleResult();
    }

    /** Rows of [yyyy-MM, distance m, trips] for the last twelve months, by departure date. */
    @SuppressWarnings("unchecked")
    public List<Object[]> monthly(UUID userId) {
        return getEntityManager().createNativeQuery("""
                        select to_char(date_trunc('month', departure_at), 'YYYY-MM') as month,
                               sum(distance_m), count(*)
                        from trip
                        where user_id = :user and departure_at >= date_trunc('month', now()) - interval '11 months'
                        group by 1 order by 1""")
                .setParameter("user", userId)
                .getResultList();
    }
}
