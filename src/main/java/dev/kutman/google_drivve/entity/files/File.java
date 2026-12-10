package dev.kutman.google_drivve.entity.files;


import dev.kutman.google_drivve.entity.account.User;
import dev.kutman.google_drivve.entity.enums.FileStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "files")
public class File {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // nullable = false означает что поле не может быть нул
    @Column(nullable = false, length = 100)
    private String name;

    // сторейдж кий это уникальный ключ по которому мы находим файл в облаке. а сам ключ хранится в postgresql в метаданных. тоесть мы хотим скачать файл и нам нужен этот ключ. обычно он создается из смешивании "путь/имя/random и это всё хешируем"
    // либо можно сгенерировать рандомный юид
    @Column(nullable = false, unique = true, length = 100)
    private String storageKey;

    @Column(nullable = false, length = 255)
    private String contentType;

    @Column(nullable = false)
    private long size;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private FileStatus fileStatus;

    public File(String name, String storageKey, String contentType, long size, User owner) {
        this.name = name;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.size = size;
        this.owner = owner;
    }

    public File() {
    }

    public FileStatus getFileStatus() {
        return fileStatus;
    }

    public void setFileStatus(FileStatus fileStatus) {
        this.fileStatus = fileStatus;
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public void setStorageKey(String storageKey) {
        this.storageKey = storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = Instant.now();
        this.fileStatus = FileStatus.ACTIVE;

    }
}
