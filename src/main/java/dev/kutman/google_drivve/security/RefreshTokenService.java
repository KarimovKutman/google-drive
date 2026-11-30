package dev.kutman.google_drivve.security;

import dev.kutman.google_drivve.entity.RefreshToken;
import dev.kutman.google_drivve.entity.User;
import dev.kutman.google_drivve.exception.InvalidRefreshTokenException;
import dev.kutman.google_drivve.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    // что бы защищатся от человеческой не внимательности и иньекции ( когда злоумышленник хочет заменить этот секюр рандом на более слабый. ну всмсле пользователь не сможет поменять букавально .java class строку но есть фреймворки которые через свой рефлекшон способны подменять ну типа 1 из них это json/xml да. те самые ккоробки. они поптаются "оживить" джава объекты и поменять их например через {"secureRandom": {"@class": "java.util.Random"}}
    // final нужен ещё при работе с потоками. ты же сам видел как работают потоки? типа 10 потокам я дал задание посчитать до 100 и 5-10 цифр потерялись. тут точно так же. потоков несколько они могут несколько раз обратится к одному и тому же объекту
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    // это настройка по дефолту. типа оно итак переходит по ссылке если что то произошло оно создает по дефолту значение то что после:
    @Value("${app.jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;


    /**
     * 1. Base64
     * Это просто название инструмента. Как если бы ты сказал "возьми молоток". Сам молоток. Больше ничего не делает, просто точка входа.
     * <p>
     * 2. .getUrlEncoder()
     * У Base64 есть несколько видов переводчиков. Этот метод говорит: "Выбери тот переводчик, который умеет работать с адресами в интернете (URL)".
     * Зачем: В обычном Base64 есть символы + и /. Но если твой токен попадёт в адрес сайта (типа site.com?token=abc+def), то:
     * + браузер превратит в пробел
     * / браузер подумает, что это папка
     * И токен сломается. getUrlEncoder() заменяет их на - и _ — эти символы в URL живут спокойно.
     * По-простому: "Дай мне переводчика, который знает, что токен может попасть в ссылку, и не использует опасные символы".
     * <p>
     * 3. .withoutPadding()
     * Base64 любит, чтобы длина строки была кратна 4. Если байтов не хватает, он дописывает в конец символы = — это называется padding (подкладка, набивка).
     * Например:
     * Было: abc123
     * Base64 добавил: abc123==
     * Эти = ничего не значат, они просто для красоты длины. Но они делают токен длиннее. .withoutPadding() говорит: "Не надо, убери эти хвосты".
     * По-простому: "Убери лишние = в конце, они только место занимают".
     * <p>
     * 4. .encodeToString(randomBytes)
     * А вот это сама магия. Этот метод берёт массив байтов (randomBytes — твоя каша из случайных чисел) и превращает её в обычную строку из букв и цифр.
     * Байты — это то, как компьютер хранит данные внутри себя. Строка — это то, что можно отправить по сети, сохранить в файл, показать человеку.
     * По-простому: "Переведи мою кашу из байтов в нормальную строку, которую можно отправить".
     * @param user
     * @return
     */
    @Transactional
    public String createRefreshToken(User user) {
        byte[] randomBytes = new byte[64];
        secureRandom.nextBytes(randomBytes);
        // кароче это просто переводчик Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes); там кароче [45, 127, 8, 203, ...] этот секюрити рандом мне загрузил а этот Base64 — это просто переводчик. он переводит байты в символы
        //Было: [45, 127, 8, 203] (каша, нельзя отправить)
        //Стало: "LS2H" (нормальная строка, можно кидать куда угодно)

        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshToken refreshToken = new RefreshToken(
                user,
                hashToken(rawToken),
                Instant.now().plusMillis(refreshTokenExpirationMs)
        );
        // далее мы возвращаем клиенту токен (сырой) и сам хеш сохраняем в бд тоесть браузер пользователя сам сохранит там у себя в памяти мой сырой токен который я вернул польщователю благодаря специальным командам который отправит мой сервер типа set-token или чета там
        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    // это уже то что берет токен пользователя и зашифровывает его и потом идет в базу данных искать по совпадению отпечатков (тоесть хешей)  тоесть вот сам метод findByTokenHashForUpdate
    @Transactional
    public User consumeAndRotate(String rawToken) {
        // получается мы берем текущий хеш-отпечаток
        RefreshToken current = refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);

        Instant now = Instant.now();
        if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenException();
        }

        // тоесть так как мы там поменяли сейчас то нужно изменить дату revoked = отозван, аннулирован, убит
        current.setRevokedAt(now);
        // ревок это обновление рефреш токена. тоесть мы обновляем одну колонку в бд и сохраняем в бд а потом когда злоумышленник попробует воспользоваться токеном ещё раз что бы ещё что то по открывать то сайт просто выкинет его из за проверки выше тоесть рефреш токен не сгорает а он просто физически больше теперь не сможет пройти через ту проверку if

        // там я хз как работает мне гемини написал данную хуйню:
        //Ты сидишь на сайте. У тебя в браузере лежит Токен_1. В базе у него revoked_at = null.Вор ворует Токен_1 из твоего браузера. Теперь один и тот же Токен_1 есть и у тебя, и у вора.У тебя истекает Access-токен (через 15 минут). Твой браузер автоматически (ты даже не нажимаешь кнопку, это делает сам фронтенд в фоне) отправляет Токен_1 на сервер, чтобы продлить сессию.Сервер запускает твой метод:Ставит Токен_1.revoked_at = 21:40.Выдаёт твоему браузеру новый Токен_2 (в базе появляется новая строка с revoked_at = null).Через минуту вор пытается зайти на твой аккаунт, отправляя украденный Токен_1.Сервер проверяет Токен_1 в базе $\rightarrow$ видит, что там уже стоит revoked_at = 21:40 (не null) $\rightarrow$ кидает ошибку. Вор не зашёл.
        refreshTokenRepository.save(current);
        return current.getUser();
    }

    //поле revokedAt равно null только в один единственный момент — когда токен только что создали.
    //
    //Зачем нужен null?
    //В базах данных и программировании null — это стандартный способ сказать: «этого события ещё не произошло».

    // мы просто обновляем дату RevokedAt. это может прозвучать бесмысленно но оно нужна когда пользователь нажимает кнопку «Выйти» в приложении, клиент отправляет этот рефреш-токен на сервер, чтобы сказать: «Всё, я закончил сессию, убей этот токен». ну кароче оно просто ревокед здесь ставит ну ты понял.. обновляет здесь ревокед, ну тут нечего не значит это как энум.
    @Transactional
    public void revoke(String rawToken) {
        refreshTokenRepository.findByTokenHash(hashToken(rawToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    // тут мы хешируем токен. ну тоесть сырой токен которые мы получили из createRefreshToken мы тут именно захешировали вы параметре конструктора рефрештокена и мы обратились сююда за  хешем.
    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
