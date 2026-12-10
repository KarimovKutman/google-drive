package dev.kutman.google_drivve.service.file.impl;

import dev.kutman.google_drivve.entity.account.User;
import dev.kutman.google_drivve.entity.files.File;
import dev.kutman.google_drivve.exception.EmptyFileException;
import dev.kutman.google_drivve.exception.FileTooLargeException;
import dev.kutman.google_drivve.exception.UserNotFoundException;
import dev.kutman.google_drivve.repository.file.FileRepository;
import dev.kutman.google_drivve.service.UserService;
import dev.kutman.google_drivve.service.file.FileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import dev.kutman.google_drivve.exception.FileNotFoundException;


import java.io.IOException;
import java.security.Principal;
import java.util.UUID;

@Service
public class FileServiceImpl implements FileService {

    private static final long MAX_SIZE = 100L * 1024 * 1024;
    private final S3Client s3Client;
    private final UserService userService;
    private final FileRepository fileRepository;



    public FileServiceImpl(S3Client s3Client, UserService userService, FileRepository fileRepository) {
        this.s3Client = s3Client;
        this.userService = userService;
        this.fileRepository= fileRepository;
    }



    // multipartfile это «многочастевые данные формы». кароче, когда я отправляю на сервер запрос, туда приходит JSON. Там только буквы и цифры. Но картинку или .pdf я засунуть не могу по этому придумали специальный способ упаковки запроса multipart/form-data это не ссылка. это типа image - тип/png - подтип. тип это категория данных а подтип это определенный формат. например .exe или png. ну кароче все что хранит изображение это картинки - типы. а подтипы уже понятно.
    // кароче в этом объекте есть 2 отсека 1 для текста.Отсек 1 (текст): там лежит имя файла оригинал нейм айла (имя файла а не тип) там проверки лежат типа isEmpty вся хуйня . Отсек 2 (файл): лежит сама картинка ava.png, её размер, тип (image/png) и её байты.
    @Transactional
    @Override
    public void upload(String email, MultipartFile multipartFile) {
        validateFile(multipartFile);

        User user = userService.getUserByEmail(email);

        //UUID (Universally Unique Identifier) — это 128-битный уникальный идентификатор, который с практически нулевой вероятностью совпадения генерируется без централизованного координатора. Выглядит как строка вида 550e8400-e29b-41d4-a716-446655440000.
        String storageKey = UUID.randomUUID().toString();


        // getOriginalFilename возвращает имя файла а не тип, тоесть обычный getName вернул бы "file" "doucement" "image" а нам нужно оригинальное имя файла типа "fladskfhlasfhklkjfdljh"
        // сторейдж кий это ориентир (а сам файл это метадата)
        // getContentType возвращает image/png MIME-тип содержимого файла — формат данных внутри файла в виде тип/подтип (например, image/png, application/pdf, text/plain, application/octet-stream).
        // ну мы тут возвращаем размер файла в байтах. потому что там было у меня написано long
        // и последней строчкой самого юзера (типа кому принадлежит этот файл)
        File file = new File(
                multipartFile.getOriginalFilename(),
                storageKey,
                multipartFile.getContentType(),
                multipartFile.getSize(),
                user
        );

        // это специальный объект контейнер который позволяет загрузить файл в Amazon S3. тоесть не сам файл а пока что мы настраиваем первый отсек (тот самый о котором мы говорили) кароче заполняем метаданными и способом как к нему обращаться
        // билдер это специальный объект который позволяет чтото постепенно строить прежде чем создать. тоесть методы ey bucket они все возвращают билдер
        // кароче если заглянем внутрь то мы увидим return new BuilderImpl(); а если мы ещё раз углубимся то мы увидим private BuilderImpl() {
        //            this.metadata = DefaultSdkAutoConstructMap.getInstance();
        //        }
        // тоесть он не создает какой то рандомный объект наполненй с дефолтными данными. он создает мапу для хранейний моих данных. тоесть мы создаем объект BuilderImpl (инициализатор билдера) именно туда попадают все данные так как он единственный инициализатор
        // кароче цепочка такая INSTANCE
        //
        //Создан единственный экземпляр DefaultSdkAutoConstructMap.
        //getInstance()
        //Возвращает ссылку на INSTANCE.
        //this.metadata
        //Получает ссылку на этот объект.
        //BuilderImpl
        //
        //Имеет стандартное начальное значение metadata.
        // получается создается автоматически через new на полях класса экземпляр DefaultSdkAutoConstructMap. он нужен для того что бы если пользователь не отправил метаданные то поля коректно обрабатывались для S3
        // кароче вутри есть Builder это внутренний интерфейс класса. и я его реализую BuilderImpl и внутри него хранятся данные (любые можно так как там плейсхолдер стоит K V) кароче это обычная мапа. и build это я получется возвращаю новый объект PutObjectRequest у которого внутри инициализированый билдер объект и я могу у PutObjectRequest вызвать билдер и от туда взять данные
        PutObjectRequest request = PutObjectRequest.builder()
                // нужно указать в какой именно Bucket внутри Amazon S3 ты сохраняешь файл. кароче я такой зарегался и создаю облако "kutman-drive" и я указываю это здесь куда именно сохраню потому что этих хранилищ может быть на аккаунте несколько
                .bucket("kutman-drive")
                // это тут уже понятно что это адрес на файл
                .key(storageKey)
                // это типы данных
                // Файл	           MIME-type
                //photo.png	       image/png
                //document.pdf	   application/pdf
                //video.mp4	       video/mp4
                //text.txt	       text/plain
                // ну типа какой именно файл.
                .contentType(multipartFile.getContentType())
                .build();

        try {

            // Эта строка получает содержимое файла в виде массива байтов и создаёт из него объект RequestBody.
            // кароче это само содержимое файла
            //- multipartFile.getBytes() — получает содержимое файла в виде byte[].
            //- RequestBody.fromBytes() — создаёт объект RequestBody на основе этих байтов.
            // тоесть берет фул байты и засовывает во временную память (он может весить 500 мб) и засунет в облако


            RequestBody body = RequestBody.fromBytes(multipartFile.getBytes());

            // и получается сюда передаются две ячейки (метаданные и сам файл) и пут обжект кладет это  в свое облако
            s3Client.putObject(request, body);

            try {

                fileRepository.save(file);
            } catch (RuntimeException e) {
                // если появилась ошибка то мы вручную достаем данные по ключу и бакету и удаляем
                s3Client.deleteObject(builder -> builder
                        .bucket("kutman-drive")
                        .key(storageKey));

                throw e;
            }

            // а тут сообщаем что е удалось загрузить файлы в облако 
        } catch (IOException e) {
            throw new RuntimeException("Failed to read uploaded file", e);
        }
    }

    @Override
    public void delete(File file) {
        s3Client.deleteObject(builder -> builder
                .bucket("kutman-drive")
                .key(file.getStorageKey()));

    }

    @Override
    public ResponseInputStream<GetObjectResponse> download(File file) {

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket("kutman-drive")
                .key(file.getStorageKey())
                .build();

        return s3Client.getObject(getObjectRequest);
    }


    @Override
    public File rename(Principal ownerEmail, String newName) {
        File file = fileRepository.findByOwnerEmail(ownerEmail.getName()).orElseThrow
                (UserNotFoundException::new);
        return fileRepository.changeFileName(file.getId(), ownerEmail.getName(), newName);
    }

    @Override
    public File getMetaData(Principal ownerEmail, Long fileId) {
        return fileRepository.findByIdAndOwnerEmail(
                fileId,
                ownerEmail.getName()
        ).orElseThrow(FileNotFoundException::new);
    }


    // кароче мультипарт файл это объект и сам по себе он не нулл. если я вызвал его сам upload(email, null). то сработает моя проверка. @RequestPart(required = false) или @RequestParam(required = false) @RequestParam — берёт данные из строки запроса (/upload?name=test) @RequestPart — работает только с частями multipart/form-data. создан для файлов. для работы с multipart у него те самые отсеки которые он хранит. и сам клиент туда нечего не передал то он может быть нулл
    // multipartFile.isEmpty() проверяет именно размер файла так как это сказал ии. например отпарвили файл пнг а его рамзер 0 и он пуст и не получится сохранить. но яндекс и гугл эту проверку не добавили так что я убрал эту втоую проверку
    //передал ли клиент тип файла (например, image/png, application/pdf, text/plain) если нет. то выкидываем ошибку

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new EmptyFileException();
        if (file.getSize() > MAX_SIZE) throw new FileTooLargeException();
        if (file.getContentType() == null) throw new IllegalArgumentException("Content type is missing");


    }
}
