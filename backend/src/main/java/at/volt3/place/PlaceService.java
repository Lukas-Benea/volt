package at.volt3.place;

import at.volt3.common.error.ApiException;
import at.volt3.place.PlaceDtos.PlaceDto;
import at.volt3.place.PlaceDtos.PlaceRequest;
import at.volt3.place.PlaceDtos.RecentSearchDto;
import at.volt3.place.PlaceDtos.RecentSearchRequest;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class PlaceService {

    static final int RECENT_LIMIT = 10;

    @Transactional
    public List<PlaceDto> list(UUID userId) {
        return SavedPlace.<SavedPlace>list("userId = ?1 order by kind, label", userId)
                .stream().map(PlaceDto::of).toList();
    }

    @Transactional
    public PlaceDto create(UUID userId, PlaceRequest req) {
        ensureKindFree(userId, req.kind(), null);
        SavedPlace p = new SavedPlace();
        p.userId = userId;
        apply(p, req);
        p.persist();
        return PlaceDto.of(p);
    }

    @Transactional
    public PlaceDto update(UUID userId, UUID id, PlaceRequest req) {
        SavedPlace p = owned(userId, id);
        ensureKindFree(userId, req.kind(), id);
        apply(p, req);
        return PlaceDto.of(p);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        owned(userId, id).delete();
    }

    @Transactional
    public List<RecentSearchDto> recent(UUID userId) {
        return RecentSearch.<RecentSearch>find("userId = ?1 order by searchedAt desc", userId)
                .page(0, RECENT_LIMIT).list().stream().map(RecentSearchDto::of).toList();
    }

    /** Adds a search or moves an existing one to the top; keeps the newest ten. */
    @Transactional
    public RecentSearchDto addRecent(UUID userId, RecentSearchRequest req) {
        RecentSearch r = RecentSearch.<RecentSearch>find("userId = ?1 and label = ?2", userId, req.label().trim())
                .firstResult();
        if (r == null) {
            r = new RecentSearch();
            r.userId = userId;
            r.label = req.label().trim();
        }
        r.lat = req.lat();
        r.lon = req.lon();
        r.searchedAt = Instant.now();
        r.persist();
        List<RecentSearch> overflow = RecentSearch.<RecentSearch>find("userId = ?1 order by searchedAt desc", userId)
                .range(RECENT_LIMIT, Integer.MAX_VALUE).list();
        overflow.forEach(RecentSearch::delete);
        return RecentSearchDto.of(r);
    }

    @Transactional
    public void clearRecent(UUID userId) {
        RecentSearch.delete("userId", userId);
    }

    private SavedPlace owned(UUID userId, UUID id) {
        SavedPlace p = SavedPlace.find("id = ?1 and userId = ?2", id, userId).firstResult();
        if (p == null) {
            throw ApiException.notFound("Place");
        }
        return p;
    }

    private void ensureKindFree(UUID userId, SavedPlace.Kind kind, UUID exceptId) {
        if (kind == SavedPlace.Kind.CUSTOM) {
            return;
        }
        long taken = exceptId == null
                ? SavedPlace.count("userId = ?1 and kind = ?2", userId, kind)
                : SavedPlace.count("userId = ?1 and kind = ?2 and id <> ?3", userId, kind, exceptId);
        if (taken > 0) {
            throw ApiException.field(409, "PLACE_KIND_TAKEN", "kind",
                    "You already saved a place as " + kind.name().toLowerCase() + ". Edit that one instead.");
        }
    }

    private static void apply(SavedPlace p, PlaceRequest req) {
        p.kind = req.kind();
        p.label = req.label().trim();
        p.address = req.address().trim();
        p.lat = req.lat();
        p.lon = req.lon();
    }
}
