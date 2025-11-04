package pl.wiktor.springmodulestogethermodern.service;

import org.springframework.stereotype.Service;
import pl.wiktor.springmodulestogethermodern.dto.RegisterRequest;
import pl.wiktor.springmodulestogethermodern.exception.UserAlreadyExistsException;
import pl.wiktor.springmodulestogethermodern.model.User;
import pl.wiktor.springmodulestogethermodern.repository.UserRepository;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User registerUser(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Username already exists");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email already exists");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(request.getPassword());
        user.setEmail(request.getEmail());

        return userRepository.save(user);
    }
}
