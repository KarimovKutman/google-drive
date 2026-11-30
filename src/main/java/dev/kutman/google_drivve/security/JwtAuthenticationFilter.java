package dev.kutman.google_drivve.security;

import dev.kutman.google_drivve.entity.User;
import dev.kutman.google_drivve.entity.enums.Role;
import dev.kutman.google_drivve.service.UserService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;


/**
 * Вот главные вещи, которые хранит HttpServletRequest:
 * <p>
 * HTTP-метод (Method): Что нужно сделать? (GET — дай данные, POST — сохрани данные, DELETE — удали и т.д.).
 *<p>
 * Путь (URI / URL): Куда именно стучится клиент? (Например: /api/files/upload или /api/auth/login).
 *<p>
 * Заголовки (Headers): Служебная информация.
 *<p>
 * Тот самый Authorization: Bearer <токен> (благодаря которому твой фильтр узнает пользователя).
 *<p>
 * User-Agent (с какого устройства и браузера зашли, например, Chrome с телефона или Postman).
 *<p>
 * Content-Type (в каком формате отправлены данные, например, application/json).
 *<p>
 * Параметры и Query-строка: То, что передается в строке URL после знака вопроса (например, ?page=1&size=10).
 *<p>
 * Тело запроса (Body): Данные, которые клиент отправил на сервер (например, JSON с логином и паролем при регистрации).
 *<p>
 * Сетевая информация:
 *<p>
 * IP-адрес того, кто делает запрос (вот его-то и забирает WebAuthenticationDetailsSource).
 *<p>
 * Порт, протокол (HTTP или HTTPS) и т.д.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserService userService;

    public JwtAuthenticationFilter(JwtService jwtService, UserService userService) {
        this.jwtService = jwtService;
        this.userService = userService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7);

        try {
            String email = jwtService.extractUsername(token);

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                User userDetails = userService.getUserByEmail(email);
                String role = jwtService.extractRole(token);



                if (jwtService.isTokenValid(token, userDetails)) {
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role))
                    );

                    // buildDetail из HttpServlet берет данные которые написаны сверху. но не все. а все нужное и упаковывает remoteAddress (IP-адрес) — строка с айпишником того, кто отправил запрос (например, "127.0.0.1" или внешний IP клиента).
                    //sessionId (ID сессии) — уникальный номер HTTP-сессии (тот самый JSESSIONID), если она была создана на сервере. В твоём случае с JWT там будет просто null
                    // в новый специальный объект который предназначен для сервлета
                    // в прошлых проектах я не писал дитейлс так как он был не нужен
                    //Разработчики Spring задумали это поле как «свободный кармашек» для дополнительной информации о самом процессе входа:
                    //Если юзер входит по веб-форме или JWT — туда кладут объект WebAuthenticationDetails (где лежит IP-адрес).
                    //Если бы это была авторизация через LDAP или OAuth2, туда положили бы настройки сервера авторизации.
                    //А если бы ты сам захотел, мог бы засунуть туда даже просто строку authenticationToken.setDetails("зашел с мобилки") — и код бы скомпилировался.


                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException exception) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
