package dev.kutman.google_drivve.entity.account;

import jakarta.persistence.*;

import java.time.Instant;


// Table это схема для бд что бы жпа построил всё как здесь написано
// в аннотации я создаю name (кастомное имя которое жпа должно присвоить в таблицу)

//B-tree это отсортированое дерево. он ищет по нему прыгая по индексам. и так, у б дерева есть корневые индексы
// например 500 или 600 а нам нужен например 583 он прыгает пниз а там уменьшается и это не подходит он идет
// назад и прыгает на другую ветвь и увеличивается. прыгает пока не найдет, и кстати ему не прийдется находить
// сами корневые ветви там итак всё написано типа если это 1 из корневых ветвей 100 или такая определенная
// хуйня то тогда считай что это корневая ветвь, там всё сложнее а не просто если это 100 то это корень.
// в этих ветвях есть адрес на обычную таблицу бд TID (0,6) и так постгрескл не хранит всё огромной таблицей
// а он хранит это блоками по 8 кб и ветвь указывает на блок 0 и запись шестая вот как именно находится всё
// это быстро. кароче индекс это отдельный объект помогающий находить индекс его название name это и есть имя
// таблицы B-tree это структура по которому находится а user_id это нзвание смого столбца
@Entity
@Table(
        name = "refresh_tokens",
        indexes = @Index(name = "idx_refresh_tokens_user_id", columnList = "user_id")
)
public class RefreshToken {

    public RefreshToken() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    //  в таблице рефрештокена будет находится юзер айди ManyToOne тоесть много рефрешов к одному юзеру
    //  Many — много объектов класса, в котором написана аннотация (RefreshToken).
    //  One — один объект типа поля (User).

    // JoinColumn это присоединяет user_id колонку в текущую таблицу рефреш. аесли бы было JoinTable там создалась бы нновая таблица и туда юзерайдишку  добавили бы
    //optional = true — связь необязательна. У RefreshToken может не быть User.
    //optional = false — связь обязательна. У каждого RefreshToken должен быть User.
    //LAZY — загружает User только тогда, когда ты обращаешься к нему.
    //EAGER — загружает User сразу при загрузке RefreshToken.
    // допустим я обращаюсь к токенхешу и бд нужно знать загружать ли пользователя сразу вот например тебе нужно првоерить сущевствует ли рефреш токен? вот зачем одновременно загружать юзера  и тратить ресурсы? вместо этого он создает прокси класса без юзера и загружает именно этот прокси без поля юзер
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant revokedAt;

    public RefreshToken(User user, String tokenHash, Instant expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
