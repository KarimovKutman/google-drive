package dev.kutman.google_drivve.config;

import dev.kutman.google_drivve.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;


/**
 * 1. Что делает @PreAuthorize?
 * Она говорит Spring: "Перед тем как выполнить этот метод, проверь права текущего пользователя. Если прав нет — выброси исключение и не выполняй код".
 * <p>
 * 2. Почему без @EnableMethodSecurity @PreAuthorize не работает?
 * Потому что Spring по умолчанию не сканирует методы на наличие аннотаций безопасности. Это стоит ресурсов (нужно создавать прокси-объекты для каждого бина, перехватывать вызовы). Поэтому эта функция выключена по умолчанию.
 * <p>
 * 3. Почему разделили на две аннотации?
 * Чтобы ты мог выбирать. Если тебе не нужна защита на уровне методов — ты не платишь за неё производительностью. Если нужна — включаешь одной строкой.
 * <p>
 * 4. Нахуя тебе @EnableMethodSecurity, если ты не используешь @PreAuthorize?
 * Никак. Она тебе не нужна. Можешь смело удалить эту строку из конфига. Ничего не сломается.
 * <p>
 * Все эти аннотации:
 * @PreAuthorize
 * @PostAuthorize
 * @Secured
 * @RolesAllowed
 * Без @EnableMethodSecurity они не работают. Spring их просто игнорирует, как обычные комментарии.
 * <p>
 * @EXCEPTION_HANDLING (Обработка ошибок аутентификации)
 * <p>
 * ПРОБЛЕМА (Поведение Spring по умолчанию):
 * Если неавторизованный пользователь обращается к защищенному URL,
 * стандартный Spring Security пытается сделать HTTP-редирект (код 302) на страницу "/login"
 * или добавляет заголовок "WWW-Authenticate", что вызывает системное всплывающее окно ввода пароля в браузере.
 * Для REST API это критично: фронтенд ломается, получая HTML-редирект вместо ожидаемого ответа об ошибке.
 * <p>
 * РЕШЕНИЕ (Этот код):
 * Мы переопределяем стандартный AuthenticationEntryPoint.
 * Теперь при отсутствии или невалидности JWT Spring НЕ делает редирект и не показывает окна.
 * Он принудительно формирует и возвращает чистый HTTP-ответ:
 * статус 401 (SC_UNAUTHORIZED) и текст "Unauthorized".
 * Это дает фронтенду предсказуемый, корректный ответ для обработки (например, чтобы показать сообщение "Войдите в систему").
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // ну просто лишние проверки которые мешают перыый это ты сам знаешь второй это при добавлении фронта оно само создает форму логина и это можно выключить а третье это защищенный хттп запрос так как я использую свой это тоже можно выключить и вообще оно не мешает и не дублирует
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)


                // ну эта хуйня хранит инфу о пользователе. "кто делает запрос" а с жвт это не нужно а ещё сессия временной памяти озу хранится из за чего грузит сервер стейтлесс это отключка сессии что бы ее небыло
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/auth/**", "/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                // объяснение на 17 строчке 
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized")
                        )
                )

                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
