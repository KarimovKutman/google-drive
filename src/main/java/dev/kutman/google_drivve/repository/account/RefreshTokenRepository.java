package dev.kutman.google_drivve.repository.account;

import dev.kutman.google_drivve.entity.account.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;


/**
 * Сценарий 1: Логин (Вход в систему)
 * Запрос: Юзер отправляет логин и пароль на эндпоинт /api/auth/login.
 * <p>
 * Генерация: Бэкенд проверяет пароль. Если всё ок, сервер создает две вещи:
 * <p>
 * Access Token (короткоживущий, например, на 15 минут) — в нем зашиты права юзера, он летит клиенту в теле ответа.
 * <p>
 * Refresh Token (длинная случайная строка, живущая, например, 7 дней).
 * <p>
 * Хэширование: Сервер берет чистый Refresh Token и прогоняет его через SHA-256. Получается строка фиксированной длины — тот самый tokenHash.
 * <p>
 * Сохранение в БД: Сервер сохраняет в таблицу refresh_token запись: id, user_id, сам tokenHash (чистый токен в базу никогда не пишется) и время жизни (expires_at).
 * <p>
 * Отправка клиенту: Сервер упаковывает чистый (не захешированный) Refresh Token в специальный заголовок ответа Set-Cookie с флагами HttpOnly и Secure.
 * <p>
 * Итог: В базе лежит хэш (для проверки), а у пользователя в браузере в скрытой куке лежит чистый ключ.
 * <p>
 * Сценарий 2: Обновление Access-токена (Refresh Flow)
 * Когда у юзера через 15 минут протухает Access Token, фронтенду нужно получить новый без повторного ввода пароля.
 * <p>
 * Запрос: Фронтенд шлет запрос на /api/auth/refresh.
 * <p>
 * Передача куки: Браузер автоматически цепляет к этому запросу ту самую защищенную куку с чистым Refresh Token, которую ему дали при логине.
 * <p>
 * Хэширование на сервере: Бэкенд вытаскивает чистый токен из куки и мгновенно хэширует его через SHA-256, получая tokenHash.
 * <p>
 * Поиск в БД (findByTokenHash):
 * Бэкенд делает запрос в базу с блокировкой (тот самый метод с @Lock(LockModeType.PESSIMISTIC_WRITE)), чтобы защититься от параллельных запросов-двойников:
 * <p>
 * Java
 * refreshTokenRepository.findByTokenHashForUpdate(hashedToken)
 * Проверка и выдача:
 * <p>
 * Если база ничего не нашла (токен поддельный или уже удален) — ошибка 401 Unauthorized.
 * <p>
 * Если нашла, проверяет, не протух ли он по времени (expires_at).
 * <p>
 * Если всё валидно — генерирует новый Access Token (и опционально старый рефреш-токен удаляет/заменяет на новый — это называется Token Rotation).
 * <p>
 * Сценарий 3: Выход (Logout / Отзыв токена)
 * Когда юзер нажимает кнопку «Выйти» или «Завершить все сессии»:
 * <p>
 * Запрос: Клиент отправляет запрос на /api/auth/logout. Браузер вместе с ним отправляет куку с чистым Refresh Token.
 * <p>
 * Хэширование: Бэкенд снова хэширует прилетевший токен в tokenHash.
 * <p>
 * Удаление из БД: Бэкенд находит строку в базе по этому хэшу и удаляет её (DELETE FROM refresh_token WHERE token_hash = ...) или ставит флаг is_revoked = true.
 * <p>
 * Очистка куки: Сервер отправляет клиенту пустую куку с нулевым сроком жизни, чтобы браузер стер её у себя.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // кароче пользователь мне приносит чистый токен я хеширую и засовываю в бд что бы когда меня взломали, взломщики хуй пососали
    Optional<RefreshToken> findByTokenHash(String tokenHash);


    // там просто нахвание форапдейт в переменной на самом жеде в квери нету фор апдейт это просто обманка. ну типа там же итак лока стоит
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select refreshToken from RefreshToken refreshToken where refreshToken.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}
