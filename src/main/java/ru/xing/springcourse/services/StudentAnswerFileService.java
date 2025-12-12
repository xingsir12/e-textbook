package ru.xing.springcourse.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.xing.springcourse.controllers.TeacherController;
import ru.xing.springcourse.models.*;
import ru.xing.springcourse.repositories.StudentAnswerFileRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class StudentAnswerFileService {

    @Value("${file.upload-dir:uploads/answers}")
    private String uploadDir;

    @Autowired
    private StudentAnswerFileRepository answerFileRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private ChapterService chapterService;

    private static final Logger logger = LoggerFactory.getLogger(StudentAnswerFileService.class);


    // Загрузка файла ответа
    public StudentAnswerFile uploadAnswerFile(MultipartFile file,
                                              Integer userId,
                                              Integer chapterId,
                                              String description) throws IOException {

        // Создаем директорию, если не существует
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Генерируем уникальное имя файла
        String originalFilename = file.getOriginalFilename();
        String fileExtension = getFileExtension(originalFilename);
        String storedFilename = UUID.randomUUID().toString() + fileExtension;
        String filePath = uploadPath.resolve(storedFilename).toString();

        // Сохраняем файл
        Files.copy(file.getInputStream(), Paths.get(filePath), StandardCopyOption.REPLACE_EXISTING);

        // Создаем запись в БД
        StudentAnswerFile answerFile = new StudentAnswerFile();

        User user = userService.findOne(userId);
        Chapter chapter = chapterService.findOne(chapterId);

        answerFile.setUser(user);
        answerFile.setChapter(chapter);
        answerFile.setOriginalFilename(originalFilename);
        answerFile.setStoredFilename(storedFilename);
        answerFile.setFilePath("/uploads/answers/" + storedFilename); // URL для доступа
        answerFile.setFileSize(file.getSize());
        answerFile.setMimeType(file.getContentType());
        answerFile.setDescription(description);
        answerFile.setStatus(AnswerStatus.PENDING);
        answerFile.setUploadedAt(LocalDateTime.now());

        return answerFileRepository.save(answerFile);
    }

    // Получить файлы ответов пользователя
    public List<StudentAnswerFile> getUserAnswerFiles(Integer userId) {
        logger.info("Получение файлов для пользователя: {}", userId);

        List<StudentAnswerFile> files = answerFileRepository.findByUserIdWithDetails(userId);

        logger.info("Найдено файлов: {}", files.size());
        for (StudentAnswerFile file : files) {
            logger.info("Файл: id={}, название={}, пользователь={}",
                    file.getId(), file.getOriginalFilename(),
                    file.getUser() != null ? file.getUser().getId() : "null");
        }

        return files;
    }

    // Получить файлы ответов по главе
    public List<StudentAnswerFile> getChapterAnswerFiles(Integer chapterId) {
        return answerFileRepository.findByChapterId(chapterId);
    }

    // Получить последний файл ответа пользователя по главе
    public StudentAnswerFile getLatestUserAnswerForChapter(Integer userId, Integer chapterId) {
        return answerFileRepository.findFirstByUserIdAndChapterIdOrderByUploadedAtDesc(userId, chapterId)
                .orElse(null);
    }

    // Оценить ответ
    @Transactional
    public StudentAnswerFile evaluateAnswer(Integer answerFileId,
                                            Integer teacherId,
                                            Integer mark,
                                            String comment,
                                            AnswerStatus status) {

        StudentAnswerFile answerFile = answerFileRepository.findById(answerFileId)
                .orElseThrow(() -> new IllegalArgumentException("Файл ответа не найден"));

        User teacher = userService.findOne(teacherId);

        answerFile.setTeacherMark(mark);
        answerFile.setTeacherComment(comment);
        answerFile.setStatus(status);
        answerFile.setCheckedBy(teacher);
        answerFile.setCheckedAt(LocalDateTime.now());

        return answerFileRepository.save(answerFile);
    }

    // Получить файлы для проверки (для учителей)
    public List<StudentAnswerFile> getFilesForReview() {
        return answerFileRepository.findFilesForReview();
    }

    // Удалить файл ответа
    @Transactional
    public void deleteAnswerFile(Integer answerFileId) throws IOException {
        StudentAnswerFile answerFile = answerFileRepository.findById(answerFileId)
                .orElseThrow(() -> new IllegalArgumentException("Файл ответа не найден"));

        // Удаляем физический файл
        Path filePath = Paths.get(uploadDir, answerFile.getStoredFilename());
        Files.deleteIfExists(filePath);

        // Удаляем запись из БД
        answerFileRepository.delete(answerFile);
    }

    // Вспомогательный метод для получения расширения файла
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }

    public StudentAnswerFile getAnswerFileById(Integer fileId) {
        return answerFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("Файл ответа не найден"));
    }
}
