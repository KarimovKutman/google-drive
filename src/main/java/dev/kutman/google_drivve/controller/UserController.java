package dev.kutman.google_drivve.controller;

import dev.kutman.google_drivve.dto.UserResponse;
import dev.kutman.google_drivve.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // аннотация @AuthenticationPrincipal смотрит на наличие нулл в объекте ну я удалил так как я сам проверяю принципал этот. по этому он тут не нужен
    @GetMapping("/me")
    public UserResponse getCurrentUser(Principal principal) {
        return userService.getProfileByEmail(principal.getName());
    }
}
