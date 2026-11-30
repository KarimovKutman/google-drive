package dev.kutman.google_drivve.auth.controller;

import dev.kutman.google_drivve.auth.dto.AuthResponse;
import dev.kutman.google_drivve.auth.dto.LoginRequest;
import dev.kutman.google_drivve.auth.dto.RefreshTokenRequest;
import dev.kutman.google_drivve.auth.dto.RegisterRequest;
import dev.kutman.google_drivve.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    //реквест бади в параметрах автоматически берет данные из жсон тела и засовывает в объект RegisterRequest и мне не нужно будет писать мусорный код
    // аннотации-валидаторы сами по себе ничего не проверяют. Они только описывают правила. А @Valid запускает механизм проверки этих правил. получается нужно писать @Valid в параметрах над нужным полем
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        // я тут пишу статус криейтед и возвращаю тело из регистра который возвращает AuthReponse тоесть респонс энтити оно заворачивает это всё в себя и отправляется
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }


    // мы там старую онулировали и заного создаем через return createAuthResponse(user); в сервисе 71 первая строка и мы возвращаем новое убив старое
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }
}
