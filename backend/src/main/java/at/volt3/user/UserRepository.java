package at.volt3.user;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class UserRepository implements PanacheRepositoryBase<User, UUID> {

    public Optional<User> findByEmail(String email) {
        return find("email", email.trim()).firstResultOptional();
    }

    public boolean emailTaken(String email, UUID exceptId) {
        return exceptId == null
                ? count("email", email.trim()) > 0
                : count("email = ?1 and id <> ?2", email.trim(), exceptId) > 0;
    }
}
