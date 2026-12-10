package dev.kutman.google_drivve.service;

import dev.kutman.google_drivve.dto.UserResponse;
import dev.kutman.google_drivve.entity.account.User;
import dev.kutman.google_drivve.exception.UserNotFoundException;
import dev.kutman.google_drivve.repository.account.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// да хуй знает вообще нахуя нужен этот интерфейс просто смирись с этим. кароче интерфейс нужен когда ты пишешь несколько методов и чета там поменять надо в методе а потом весь проект прийдется менять. ну ты можешь просто не задумываясь писать новые интерфейсы
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getProfileByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(UserNotFoundException::new);
        return UserResponse.from(user);
    }
    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(UserNotFoundException::new);
    }
}
