package dev.kutman.google_drivve.dto;

import dev.kutman.google_drivve.entity.account.User;
import dev.kutman.google_drivve.entity.enums.Role;

import java.time.Instant;

// тут тоже самое что и в ApiError но тут есть статический метод. from кароче он нужен что бы переобразовать из User ну типа там же из юзер из бд берется и нужно переобразовать в userResponse что бы такая хуйня типа в контроллер передалась
public record UserResponse(
        Long id,
        String name,
        String surname,
        String username,
        String email,
        Role role,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getSurname(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
