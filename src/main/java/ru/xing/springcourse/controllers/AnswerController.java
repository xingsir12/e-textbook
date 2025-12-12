package ru.xing.springcourse.controllers;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.xing.springcourse.models.AnswerStatus;
import ru.xing.springcourse.models.StudentAnswerFile;
import ru.xing.springcourse.models.User;
import ru.xing.springcourse.services.StudentAnswerFileService;
import ru.xing.springcourse.services.UserService;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/answers")
public class AnswerController {

    private final UserService userService;

    private final StudentAnswerFileService answerFileService;

    private static final Logger logger = LoggerFactory.getLogger(AnswerController.class);

    public AnswerController(UserService userService, StudentAnswerFileService answerFileService) {
        this.userService = userService;
        this.answerFileService = answerFileService;
    }

    // Страница загрузки файла ответа
    @GetMapping("/upload/{chapterId}")
    public String uploadAnswerForm(@PathVariable("chapterId") Integer chapterId,
                                   HttpSession session,
                                   Model model) {
        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/auth/login";
        }

        model.addAttribute("chapterId", chapterId);
        return "answers/upload";
    }

    // Загрузка файла ответа
    @PostMapping("/upload/{chapterId}")
    public String uploadAnswer(@PathVariable("chapterId") Integer chapterId,
                               @RequestParam("file") MultipartFile file,
                               @RequestParam(value = "description", required = false) String description,
                               HttpSession session,
                               Model model) {

        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            if (file.isEmpty()) {
                model.addAttribute("error", "Файл не выбран");
                return "answers/upload";
            }

            // Проверяем размер файла (например, максимум 10MB)
            if (file.getSize() > 10 * 1024 * 1024) {
                model.addAttribute("error", "Файл слишком большой. Максимальный размер: 10MB");
                return "answers/upload";
            }

            // Проверяем тип файла
            String contentType = file.getContentType();
            if (!isAllowedFileType(contentType)) {
                model.addAttribute("error", "Недопустимый тип файла. Разрешены: PDF, DOC, DOCX, TXT, ZIP, RAR");
                return "answers/upload";
            }

            // Сохраняем файл
            StudentAnswerFile savedFile = answerFileService.uploadAnswerFile(file, userId, chapterId, description);

            model.addAttribute("success", "Файл успешно загружен и отправлен на проверку!");
            model.addAttribute("fileName", savedFile.getOriginalFilename());

            return "redirect:/chapters/" + chapterId + "?uploadSuccess=true";

        } catch (IOException e) {
            model.addAttribute("error", "Ошибка при загрузке файла: " + e.getMessage());
            return "answers/upload";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "answers/upload";
        }
    }

    @GetMapping("/my-files")
    public String myAnswerFiles(HttpSession session, Model model) {
        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            logger.warn("Пользователь не авторизован");
            return "redirect:/auth/login";
        }

        logger.info("Запрос файлов для userId: {}", userId);

        List<StudentAnswerFile> files = answerFileService.getUserAnswerFiles(userId);

        // Проверка данных
        if (files != null) {
            logger.info("Найдено файлов: {}", files.size());
            for (StudentAnswerFile file : files) {
                if (file.getUser() == null) {
                    logger.error("Файл {} имеет null пользователя", file.getId());
                } else {
                    logger.info("Файл {}: пользователь={}, глава={}",
                            file.getId(), file.getUser().getId(),
                            file.getChapter() != null ? file.getChapter().getId() : "null");
                }
            }
        }

        model.addAttribute("answerFiles", files);
        return "answers/my-files";
    }

    // Для учителей: просмотр всех файлов для проверки
    @GetMapping("/for-review")
    public String filesForReview(HttpSession session, Model model) {
        String userRole = (String) session.getAttribute("userRole");

        // Проверяем, что пользователь - учитель или администратор
        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole) && !"TEACHER".equals(userRole)) {
            return "redirect:/auth/login";
        }

        List<StudentAnswerFile> files = answerFileService.getFilesForReview();
        model.addAttribute("filesForReview", files);

        return "answers/for-review";
    }

    // Форма оценки ответа (для учителей)
    @GetMapping("/evaluate/{fileId}")
    public String evaluateAnswerForm(@PathVariable("fileId") Integer fileId,
                                     HttpSession session,
                                     Model model) {
        String userRole = (String) session.getAttribute("userRole");

        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole) && !"TEACHER".equals(userRole)) {
            return "redirect:/auth/login";
        }

        // Получаем файл ответа по ID
        StudentAnswerFile file = answerFileService.getAnswerFileById(fileId); // Нужно добавить этот метод в сервис
        if (file == null) {
            return "redirect:/answers/for-review";
        }

        model.addAttribute("answerFile", file);
        return "answers/evaluate";
    }

    @PostMapping("/evaluate/{fileId}")
    public String evaluateAnswer(@PathVariable("fileId") Integer fileId,
                                 @RequestParam("mark") Integer mark,
                                 @RequestParam("comment") String comment,
                                 @RequestParam("status") AnswerStatus status,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) { // ← Используйте RedirectAttributes

        String userRole = (String) session.getAttribute("userRole");
        Integer teacherId = (Integer) session.getAttribute("userId");

        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole) && !"TEACHER".equals(userRole)) {
            return "redirect:/auth/login";
        }

        try {
            // Проверяем оценку (1-10)
            if (mark < 1 || mark > 10) {
                redirectAttributes.addFlashAttribute("error", "Оценка должна быть от 1 до 10");
                return "redirect:/answers/evaluate/" + fileId;
            }

            answerFileService.evaluateAnswer(fileId, teacherId, mark, comment, status);
            redirectAttributes.addFlashAttribute("success", "Ответ успешно оценен!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/answers/for-review";
    }

    // Получить файлы конкретного ученика (для учителей)
    @GetMapping("/student/{studentId}")
    public String studentAnswerFiles(@PathVariable("studentId") Integer studentId,
                                     HttpSession session,
                                     Model model) {
        String userRole = (String) session.getAttribute("userRole");

        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole) && !"TEACHER".equals(userRole)) {
            return "redirect:/auth/login";
        }

        // Получаем ученика
        User student = userService.findOne(studentId);
        if (student == null) {
            return "redirect:/teacher/students";
        }

        // Получаем файлы ученика
        List<StudentAnswerFile> files = answerFileService.getUserAnswerFiles(studentId);

        model.addAttribute("student", student);
        model.addAttribute("answerFiles", files);

        return "answers/student-files";
    }

    @PostMapping("/delete/{fileId}")
    public String deleteAnswerFile(@PathVariable("fileId") Integer fileId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            // Проверяем, что пользователь удаляет свой файл
            StudentAnswerFile file = answerFileService.getAnswerFileById(fileId);
            if (file.getUser().getId() == userId) {
                answerFileService.deleteAnswerFile(fileId);
                redirectAttributes.addFlashAttribute("success", "Файл успешно удален");
            } else {
                redirectAttributes.addFlashAttribute("error", "Нельзя удалить чужой файл");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении файла: " + e.getMessage());
        }

        return "redirect:/answers/my-files";
    }

    // Вспомогательный метод для проверки типа файла
    private boolean isAllowedFileType(String contentType) {
        return contentType != null && (
                contentType.equals("application/pdf") ||
                        contentType.equals("application/msword") ||
                        contentType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document") ||
                        contentType.equals("text/plain") ||
                        contentType.equals("application/zip") ||
                        contentType.equals("application/x-rar-compressed") ||
                        contentType.startsWith("image/")
        );
    }
}
