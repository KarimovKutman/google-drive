package dev.kutman.google_drivve.repository.file;

import dev.kutman.google_drivve.entity.files.File;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface FileRepository extends JpaRepository<File, Long> {

    List<File> findAllByOwnerId(Long ownerId);
    Optional<File> findByOwnerEmail(String email);


    @Modifying
    @Transactional
    @Query("""
    UPDATE File f
    SET f.name = :newName
    WHERE f.id = :fileId
    AND f.owner.email = :ownerEmail
""")
    File changeFileName(Long fileId, String ownerEmail, String newName);

    Optional<File> findByIdAndOwnerEmail(Long fileId, String name);
}
