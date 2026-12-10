package dev.kutman.google_drivve.service.file;

import dev.kutman.google_drivve.entity.files.File;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.security.Principal;

public interface FileService {


    void upload(String email,MultipartFile file);
    void delete(File file);
    ResponseInputStream<GetObjectResponse> download(File file);
    File rename(Principal ownerId, String newName);
    File getMetaData(Principal ownerEmail, Long fileId);
}
