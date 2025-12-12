package ru.xing.springcourse.controllers;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.xing.springcourse.models.*;
import ru.xing.springcourse.services.*;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/teacher")
public class TeacherController {

    private final StudentProgressService progressService;
    private final UserService userService;
    private final StudentAnswerFileService answerFileService;
    private final QuizResultService quizResultService;

    private static final Logger logger = LoggerFactory.getLogger(TeacherController.class);

    @Autowired
    public TeacherController(StudentProgressService progressService,
                             UserService userService,
                             StudentAnswerFileService answerFileService,
                             QuizResultService quizResultService) {
        this.progressService = progressService;
        this.userService = userService;
        this.answerFileService = answerFileService;
        this.quizResultService = quizResultService;
    }

    // Проверка прав доступа
    private boolean isTeacher(HttpSession session) {
        String role = (String) session.getAttribute("userRole");
        return "ADMIN".equals(role) || "SUPERADMIN".equals(role) || "TEACHER".equals(role);
    }

    @GetMapping("/students")
    public String studentsList(@RequestParam(value = "search", required = false) String search,
                               HttpSession session,
                               Model model) {
        logger.info("=== СПИСОК УЧЕНИКОВ ===");

        if (!isTeacher(session)) {
            logger.warn("Доступ запрещен для роли: {}", session.getAttribute("userRole"));
            return "redirect:/auth/login";
        }

        List<User> students;
        if (search != null && !search.trim().isEmpty()) {
            logger.info("Поиск учеников по запросу: {}", search);
            students = progressService.searchStudents(search);
            model.addAttribute("search", search);
        } else {
            logger.info("Загрузка всех учеников");
            students = progressService.getAllStudents();
        }

        logger.info("Найдено учеников: {}", students.size());
        model.addAttribute("students", students);
        return "teacher/students";
    }

    @GetMapping("/students/{studentId}")
    public String viewStudentDetail(@PathVariable("studentId") Integer studentId,
                                    HttpSession session,
                                    Model model) {

        logger.info("=== ПРОСМОТР УЧЕНИКА ID={} ===", studentId);

        if (!isTeacher(session)) {
            logger.warn("Доступ запрещен для роли: {}", session.getAttribute("userRole"));
            return "redirect:/auth/login";
        }

        User student = userService.findOne(studentId);
        if (student == null) {
            logger.error("Ученик с ID {} не найден", studentId);
            return "redirect:/teacher/students";
        }

        logger.info("Найден ученик: ID={}, username={}, email={}",
                student.getId(), student.getUsername(), student.getEmail());

        try {
            // 1. Прогресс по главам
            List<StudentProgress> progressList = progressService.getStudentProgressWithChapter(studentId);
            logger.info("Загружено записей прогресса: {}", progressList.size());

            // 2. Загруженные файлы ответов
            List<StudentAnswerFile> answerFiles = answerFileService.getUserAnswerFiles(studentId);
            logger.info("Загружено файлов ответов: {}", answerFiles.size());

            // 3. Результаты тестов - используем УПРОЩЕННЫЙ метод
            List<QuizResult> quizResults = quizResultService.getUserQuizResultsSimple(studentId);
            logger.info("Загружено результатов тестов: {}", quizResults.size());

            model.addAttribute("student", student);
            model.addAttribute("progressList", progressList);
            model.addAttribute("answerFiles", answerFiles);
            model.addAttribute("quizResults", quizResults);

        } catch (Exception e) {
            logger.error("Ошибка при загрузке данных ученика: ", e);
            // Пробуем загрузить без результатов тестов
            try {
                List<StudentProgress> progressList = progressService.getStudentProgressWithChapter(studentId);
                List<StudentAnswerFile> answerFiles = answerFileService.getUserAnswerFiles(studentId);

                model.addAttribute("student", student);
                model.addAttribute("progressList", progressList);
                model.addAttribute("answerFiles", answerFiles);
                model.addAttribute("quizResults", new ArrayList<QuizResult>());
                model.addAttribute("warning", "Не удалось загрузить результаты тестов: " + e.getMessage());

            } catch (Exception ex) {
                logger.error("Критическая ошибка при загрузке: ", ex);
                throw new RuntimeException("Ошибка при загрузке данных ученика", ex);
            }
        }

        logger.info("=== КОНЕЦ ПРОСМОТРА УЧЕНИКА ===");
        return "teacher/student-detail";
    }

    @PostMapping("/progress/{progressId}/check")
    public String checkProgress(@PathVariable("progressId") int progressId,
                                @RequestParam("approved") boolean approved,
                                @RequestParam(value = "comment", required = false) String comment,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {

        logger.info("=== ПРОВЕРКА ПРОГРЕССА ID={} ===", progressId);

        if (!isTeacher(session)) {
            return "redirect:/auth/login";
        }

        Integer teacherId = (Integer) session.getAttribute("userId");
        User teacher = userService.findOne(teacherId);

        StudentProgress progress = progressService.findProgressById(progressId);
        if (progress != null) {
            logger.info("Найден прогресс для ученика ID={}", progress.getUser().getId());
            progressService.teacherCheck(progressId, approved, comment, teacher);
            redirectAttributes.addFlashAttribute("success", "Оценка успешно сохранена");
            return "redirect:/teacher/students/" + progress.getUser().getId();
        }

        logger.error("Прогресс с ID {} не найден", progressId);
        redirectAttributes.addFlashAttribute("error", "Прогресс не найден");
        return "redirect:/teacher/students";
    }

    @GetMapping("/students/{studentId}/delete")
    public String deleteStudent(@PathVariable("studentId") int studentId,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {

        logger.info("=== УДАЛЕНИЕ УЧЕНИКА ID={} ===", studentId);

        String role = (String) session.getAttribute("userRole");
        if (!"SUPERADMIN".equals(role)) {
            redirectAttributes.addFlashAttribute("error", "Недостаточно прав");
            return "redirect:/teacher/students";
        }

        User student = userService.findOne(studentId);
        if (student != null && student.getRole() == Role.USER) {
            userService.deleteUser(studentId);
            logger.info("Ученик ID={} удален", studentId);
            redirectAttributes.addFlashAttribute("success", "Ученик успешно удален");
        } else {
            logger.error("Ученик с ID {} не найден или не является USER", studentId);
            redirectAttributes.addFlashAttribute("error", "Ученик не найден");
        }

        return "redirect:/teacher/students";
    }

    @GetMapping("/students/{studentId}/files")
    public String viewStudentFiles(@PathVariable("studentId") Integer studentId,
                                   HttpSession session,
                                   Model model) {

        logger.info("=== ПРОСМОТР ФАЙЛОВ УЧЕНИКА ID={} ===", studentId);

        if (!isTeacher(session)) {
            return "redirect:/auth/login";
        }

        User student = userService.findOne(studentId);
        if (student == null) {
            logger.error("Ученик с ID {} не найден", studentId);
            return "redirect:/teacher/students";
        }

        List<StudentAnswerFile> files = answerFileService.getUserAnswerFiles(studentId);
        logger.info("Найдено файлов ученика: {}", files.size());

        model.addAttribute("student", student);
        model.addAttribute("answerFiles", files);

        return "teacher/student-files";
    }

    @GetMapping("/students/{studentId}/quiz-results")
    public String viewStudentQuizResults(@PathVariable("studentId") Integer studentId,
                                         HttpSession session,
                                         Model model) {

        logger.info("=== ПРОСМОТР РЕЗУЛЬТАТОВ ТЕСТОВ УЧЕНИКА ID={} ===", studentId);

        if (!isTeacher(session)) {
            return "redirect:/auth/login";
        }

        User student = userService.findOne(studentId);
        if (student == null) {
            return "redirect:/teacher/students";
        }

        List<QuizResult> quizResults = quizResultService.getUserQuizResults(studentId);
        logger.info("Найдено результатов тестов: {}", quizResults.size());

        model.addAttribute("student", student);
        model.addAttribute("quizResults", quizResults);

        return "teacher/student-quiz-results";
    }

    @PostMapping("/students/{studentId}/quiz-results/{resultId}/delete")
    public String deleteStudentQuizResult(@PathVariable("studentId") Integer studentId,
                                          @PathVariable("resultId") Integer resultId,
                                          HttpSession session,
                                          RedirectAttributes redirectAttributes) {

        logger.info("=== УДАЛЕНИЕ РЕЗУЛЬТАТА ТЕСТА ID={} ДЛЯ УЧЕНИКА ID={} ===", resultId, studentId);

        if (!isTeacher(session)) {
            return "redirect:/auth/login";
        }

        try {
            QuizResult result = quizResultService.getQuizResultById(resultId);
            if (result != null && result.getUser().getId() == studentId) {
                quizResultService.deleteQuizResult(resultId, studentId);
                logger.info("Результат теста ID={} удален", resultId);
                redirectAttributes.addFlashAttribute("success", "Результат теста удален");
            } else {
                logger.error("Результат теста ID={} не найден или не принадлежит ученику ID={}", resultId, studentId);
                redirectAttributes.addFlashAttribute("error", "Результат теста не найден");
            }
        } catch (Exception e) {
            logger.error("Ошибка при удалении результата теста: ", e);
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении: " + e.getMessage());
        }

        return "redirect:/teacher/students/" + studentId + "/quiz-results";
    }
}