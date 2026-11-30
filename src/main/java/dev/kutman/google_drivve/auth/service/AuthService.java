package dev.kutman.google_drivve.auth.service;

import dev.kutman.google_drivve.auth.dto.AuthResponse;
import dev.kutman.google_drivve.auth.dto.LoginRequest;
import dev.kutman.google_drivve.auth.dto.RegisterRequest;
import dev.kutman.google_drivve.dto.UserResponse;
import dev.kutman.google_drivve.entity.User;
import dev.kutman.google_drivve.exception.EmailAlreadyExistsException;
import dev.kutman.google_drivve.exception.InvalidCredentialsException;
import dev.kutman.google_drivve.exception.UsernameAlreadyExistsException;
import dev.kutman.google_drivve.repository.UserRepository;
import dev.kutman.google_drivve.security.JwtService;
import dev.kutman.google_drivve.security.RefreshTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    // registerRequest просит необходимые данные для заполнения User зачем мы всё засовываем в юзера а перед эти мы вырезаем лишние пробелы
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        String username = normalize(request.username());

        User user = new User(
                username,
                email,
                passwordEncoder.encode(request.password()),
                request.name().strip(),
                request.surname().strip()
        );

        User savedUser = userRepository.save(user);
        return createAuthResponse(savedUser);
    }

    // просит небходимые данные для вхождения в аккаунт
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        return createAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        User user = refreshTokenService.consumeAndRotate(rawRefreshToken);
        return createAuthResponse(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }


    // что бы каждый раз не писать то что находится в это методе мы создаем метод который готовит AuthResponse
    private AuthResponse createAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);  // без обёртки
        String refreshToken = refreshTokenService.createRefreshToken(user);

        // первое там возвращается тип тоакена и это бирер это определение схемы я выбрал бирер. ты можешь посмотреть в жвтфильтер там будет код if startWith("bearer) снизу  я написал ещё другие схемы. и так бирер это схема которое заставляет присылать токен с данными и я его проверяю могу использовать при жвт аунтификации аксес токен рест апи мобилки
        // аксес и рефреш токен это ключ для взаимодействия с моим сайтом
        //  jwtService.getAccessTokenExpirationSeconds() это срок жизни действия аксес токена и в самом эксес токене есть exp но тут написано что бы сказать пользователю типа сколько ему секунд осталось прежде чем токен обновится это никак не повлияет на работу сервера ну не для самого юзера нужно а для хз для чегото нужно кароче для фронта нужно передавать это удобная хуйня бекенд явно сообщает срок жизни жвт фронту что бы фронт послал сигнал удалить
        // UserResponse.from(user)); это тоже удобная хуйня которая хранит в себе
        //         Long id,
        //         name,
        //         surname,
        //         username,
        //         email,
        //         role,
        //         createdAt
        return new AuthResponse("Bearer", accessToken, refreshToken,
                jwtService.getAccessTokenExpirationSeconds(), UserResponse.from(user));
    }

    /*
     * Схема	Что предъявляет клиент	Где применяется
     * Basic	Логин и пароль	Простые API
     * Bearer	Токен	JWT, OAuth
     * Digest	Challenge-response	Старые системы
     * Negotiate	Токен согласования	Корпоративные сети
     * AWS SigV4	Подписанный запрос	AWS
     */

    // что бы не вырезать заного каждую строку а просто каждый раз писать метод normalize()
    private String normalize(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }
}
