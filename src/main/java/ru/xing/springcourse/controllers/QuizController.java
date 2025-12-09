package ru.xing.springcourse.controllers;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.xing.springcourse.models.Quiz;
import ru.xing.springcourse.services.QuizService;

import java.util.Map;

@Controller
@RequestMapping("/quizzes")
public class QuizController {

    private final QuizService quizService;

    @Autowired
    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping("/{id}")
    public String show(@PathVariable int id,
                       Model model,
                       HttpSession session) {

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        Quiz quiz = quizService.findOne(id);
        if (quiz == null) {
            return "redirect:/chapters";
        }

        model.addAttribute("quiz", quiz);
        model.addAttribute("questions", quiz.getQuestions());
        return "quizzes/show";
    }

    @PostMapping("/{id}/submit")
    public String submit(@PathVariable int id,
                         @RequestParam Map<String, String> params,
                         Model model,
                         HttpSession session) {

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        Quiz quiz = quizService.findOne(id);
        if (quiz == null) {
            return "redirect:/chapters";
        }

        // Проверяем ответы
        QuizService.QuizResult result = quizService.checkAnswers(quiz, params);

        // TODO: Сохранить результаты в БД (UserProgress)

        model.addAttribute("result", result);
        model.addAttribute("quiz", quiz);

        return "quizzes/results";
    }
}
