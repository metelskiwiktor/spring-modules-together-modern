package pl.wiktor.springmodulestogethermodern.repository;

import pl.wiktor.springmodulestogethermodern.model.User;

import java.util.Optional;

public interface UserRepository {
    User save(User user);
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
