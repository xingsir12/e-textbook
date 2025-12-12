package ru.xing.springcourse.controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.xing.springcourse.models.QuizResult;
import ru.xing.springcourse.models.StudentProgress;
import ru.xing.springcourse.models.User;
import ru.xing.springcourse.repositories.UserRepository;
import ru.xing.springcourse.services.QuizResultService;
import ru.xing.springcourse.services.StudentProgressService;
import ru.xing.springcourse.services.UserService;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final StudentProgressService studentProgressService;
    private final QuizResultService quizResultService;

    @Autowired
    public AuthController(UserService userService, UserRepository userRepository, StudentProgressService studentProgressService, QuizResultService quizResultService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.studentProgressService = studentProgressService;
        this.quizResultService = quizResultService;
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("user", new User());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam("username") String username,
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("passwordConfirm") String passwordConfirm,
            @RequestParam("fullName") String fullName,
            Model model) {

        if (!password.equals(passwordConfirm)) {
            model.addAttribute("error", "Пароли не совпадают");
            return "auth/register";
        }

        if (password.length() < 6) {
            model.addAttribute("error", "Пароль должен быть не менее 6 символов");
            return "auth/register";
        }

        try {
            userService.registerUser(username, email, password, fullName);
            model.addAttribute("success", "Регистрация прошла успешно! Теперь войдите.");
            return "auth/login";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/login")
    public String loginForm() {
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam("username") String usernameOrEmail,  // Поменял имя параметра
                        @RequestParam("password") String password,
                        HttpSession session,
                        Model model) {

        // Ищем пользователя по username ИЛИ email
        Optional<User> userOptional = userRepository.findByUsername(usernameOrEmail)
                .or(() -> userRepository.findByEmail(usernameOrEmail));

        if (userOptional.isEmpty()) {
            model.addAttribute("error", "Пользователь не найден");
            return "auth/login";
        }

        User user = userOptional.get();

        if (!user.isEnabled()) {
            model.addAttribute("error", "Аккаунт заблокирован");
            return "auth/login";
        }

        if (!userService.checkPassword(password, user.getPassword())) {
            model.addAttribute("error", "Неверный пароль");
            return "auth/login";
        }


        // Сохраняем пользователя в сессию
        session.setAttribute("userId", user.getId());
        session.setAttribute("username", user.getUsername());
        session.setAttribute("userEmail", user.getEmail());
        session.setAttribute("userRole", user.getRole().name());
        session.setAttribute("userFullName", user.getFullName());

        return "redirect:/topics";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        // Проверяем, не учитель ли это
        String userRole = (String) session.getAttribute("userRole");
        if ("ADMIN".equals(userRole) || "SUPERADMIN".equals(userRole) || "TEACHER".equals(userRole)) {
            return "redirect:/teacher/students";
        }

        User user = userService.findOne(userId);
        if (user == null) {
            return "redirect:/auth/login";
        }

        // Получаем результаты тестов пользователя
        List<QuizResult> quizResults = quizResultService.getUserQuizResults(userId);

        model.addAttribute("user", user);
        model.addAttribute("quizResults", quizResults);

        return "auth/profile";
    }

    @PostMapping("/quiz-result/{id}/delete")
    public String deleteQuizResult(@PathVariable("id") Integer resultId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            quizResultService.deleteQuizResult(resultId, userId);
            redirectAttributes.addFlashAttribute("success", "Результат теста удален");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении результата");
        }

        return "redirect:/auth/profile";
    }
}
