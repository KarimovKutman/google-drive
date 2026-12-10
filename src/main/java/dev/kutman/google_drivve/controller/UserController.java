package dev.kutman.google_drivve.controller;

import dev.kutman.google_drivve.dto.UserResponse;
import dev.kutman.google_drivve.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;


/**
 * как работает Authentication. жсон запрос от пользователя прилетает и его засовывают в мой жвт фильтр я вызываю SecurityContext.getContext.setAuthentication(authentication) после проверки жвт (типа я его распакковываю смотрю внутренности и вставляю в authentication) и вставляю в SecurityContext (это специальное хранилище безопасности. ведь после жвт, спрингу же нужно где-то хрнаить данные
 * так вот, потом спринг направляет этот аунтхетикейшон (не хранит в своем апликейшон контексте а сразу направляет) вот в этот контроллер. принципал это 1 из параметров... щас покажу  UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
 *                             userDetails,
 *                             null,
 *                             List.of(new SimpleGrantedAuthority("ROLE_" + role))
 *                     ); когда я писал тут эти параметры (вот самый первый параметр userDetails это получается Principal 1 из параметров аунтхетикейшона) потом через doFilter доходит до моего UserController спринг знает что это потому что я сам указал что это @RestController
 *
 *
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }


    // @AuthenticationPrincipal это аннотация которая позволяет получить user прямо из аунтификации. тоесть сам взгляни в этот жвт фильтер я туда в принципалс вставил User под userdetails а эта аннотация просто возвращает мне ее в параметры а тут я используюю обычнй Principals потому что эта аннотация мне не нужна
    @GetMapping("/me")
    public UserResponse getCurrentUser(Principal principal) {
        return userService.getProfileByEmail(principal.getName());
    }
}
