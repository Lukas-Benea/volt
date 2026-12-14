package at.volt3.user;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

@ApplicationScoped
public class UserSettingsRepository implements PanacheRepositoryBase<UserSettings, UUID> {

    /** Settings row for the user; created with defaults if it is missing. */
    public UserSettings forUser(UUID userId) {
        UserSettings settings = findById(userId);
        if (settings == null) {
            settings = UserSettings.defaultsFor(userId);
            persist(settings);
        }
        return settings;
    }
}
