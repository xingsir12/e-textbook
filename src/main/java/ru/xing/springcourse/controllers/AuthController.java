package ru.xing.springcourse.controllers;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.xing.springcourse.models.User;
import ru.xing.springcourse.repositories.UserRepository;
import ru.xing.springcourse.services.UserService;

import java.util.Optional;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;

    @Autowired
    public AuthController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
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

        return "redirect:/";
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

        User user = userService.findOne(userId);
        if (user == null) {
            return "redirect:/auth/login";
        }

        model.addAttribute("user", user);
        return "auth/profile";
    }
}
