package ru.xing.springcourse.controllers;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.xing.springcourse.models.*;
import ru.xing.springcourse.services.QuizResultService;
import ru.xing.springcourse.services.QuizService;
import ru.xing.springcourse.services.TopicService;

import java.util.*;

@Controller
@RequestMapping("/quizzes")
public class QuizController {

    private final QuizService quizService;
    private final TopicService topicService;
    private final QuizResultService quizResultService;

    @Autowired
    public QuizController(QuizService quizService, TopicService topicService, QuizResultService quizResultService) {
        this.quizService = quizService;
        this.topicService = topicService;
        this.quizResultService = quizResultService;
    }

    @GetMapping("/topic/{topicId}")
    public String listByTopic(@PathVariable("topicId") Integer topicId,
                              Model model,
                              HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        Topic topic = topicService.findOne(topicId);
        if (topic == null) {
            return "redirect:/topics";
        }

        List<Quiz> quizzes = quizService.findByTopicId(topicId);

        model.addAttribute("topic", topic);
        model.addAttribute("quizzes", quizzes);

        return "quizzes/list";
    }

    @GetMapping("/new")
    public String newQuiz(@RequestParam("topicId") Integer topicId,
                          Model model,
                          HttpSession session) {
        String userRole = (String) session.getAttribute("userRole");
        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole)) {
            return "redirect:/auth/login";
        }

        Topic topic = topicService.findOne(topicId);
        if (topic == null) {
            return "redirect:/topics";
        }

        model.addAttribute("topic", topic);
        model.addAttribute("quiz", new Quiz());
        return "quizzes/new";
    }

    // Создание теста (POST)
    @PostMapping("/create")
    public String create(@RequestParam("topicId") Integer topicId,
                         @RequestParam("title") String title,
                         @RequestParam(value = "description", required = false) String description,
                         @RequestParam("passingScore") int passingScore,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {

        String userRole = (String) session.getAttribute("userRole");
        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole)) {
            return "redirect:/auth/login";
        }

        Topic topic = topicService.findOne(topicId);
        if (topic == null) {
            redirectAttributes.addFlashAttribute("error", "Тема не найдена");
            return "redirect:/topics";
        }

        try {
            Quiz quiz = new Quiz();
            quiz.setTopic(topic);
            quiz.setTitle(title);
            quiz.setDescription(description);
            quiz.setPassingScore(passingScore);

            Quiz savedQuiz = quizService.save(quiz);

            redirectAttributes.addFlashAttribute("success", "Тест успешно создан!");
            return "redirect:/quizzes/" + savedQuiz.getId() + "/edit";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при создании теста: " + e.getMessage());
            return "redirect:/quizzes/new?topicId=" + topicId;
        }
    }

    @GetMapping("/{id}")
    public String show(@PathVariable("id") Integer id,
                       Model model,
                       HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        Quiz quiz = quizService.findOne(id);
        if (quiz == null) {
            return "redirect:/topics";
        }

        model.addAttribute("quiz", quiz);
        model.addAttribute("questions", quiz.getQuestions());
        return "quizzes/show";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") Integer id,
                       Model model,
                       HttpSession session) {
        String userRole = (String) session.getAttribute("userRole");
        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole)) {
            return "redirect:/auth/login";
        }

        Quiz quiz = quizService.findOne(id);
        if (quiz == null) {
            return "redirect:/topics";
        }

        model.addAttribute("quiz", quiz);
        return "quizzes/edit";
    }

    @PostMapping("/{id}/submit")
    public String submit(@PathVariable("id") Integer id,
                             @RequestParam Map<String, String> params,
                             HttpSession session,
                             Model model,
                             RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/auth/login";
        }

        Quiz quiz = quizService.findOne(id);
        if (quiz == null) {
            return "redirect:/topics";
        }

        // Проверяем ответы
        QuizService.QuizResult checkResult = quizService.checkAnswers(quiz, params);

        // Сохраняем результат в БД
        try {
            QuizResult savedResult = quizResultService.saveQuizResult(
                    userId, id,
                    checkResult.getPercentage(),
                    checkResult.getCorrectAnswers(),
                    checkResult.getTotalQuestions(),
                    checkResult.isPassed()
            );

            System.out.println("Результат теста сохранен: ID=" + savedResult.getId() +
                    ", Процент=" + checkResult.getPercentage() +
                    ", Пройден=" + checkResult.isPassed());

            redirectAttributes.addFlashAttribute("resultSaved", true);
            redirectAttributes.addFlashAttribute("quizResultId", savedResult.getId());

        } catch (Exception e) {
            System.err.println("Ошибка при сохранении результата: " + e.getMessage());
            redirectAttributes.addFlashAttribute("saveError",
                    "Не удалось сохранить результат. Попробуйте еще раз.");
        }

        model.addAttribute("result", checkResult);
        model.addAttribute("quiz", quiz);

        return "quizzes/results";
    }

    @PostMapping("/{id}/add-question")
    public String addQuestion(@PathVariable("id") Integer id,
                              @RequestParam("text") String questionText,
                              @RequestParam("type") String questionType,
                              @RequestParam(value = "answerText[]", required = false) String[] answerTexts,
                              @RequestParam(value = "answerCorrect[]", required = false) String[] answerCorrectIndexes,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        String userRole = (String) session.getAttribute("userRole");
        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole)) {
            return "redirect:/auth/login";
        }

        Quiz quiz = quizService.findOne(id);
        if (quiz == null) {
            return "redirect:/topics";
        }

        Question question = new Question();
        question.setQuiz(quiz);
        question.setText(questionText);
        question.setType(questionType);
        question.setOrderIndex(quiz.getQuestions().size() + 1);

        // Создаём ответы
        List<Answer> answers = new ArrayList<>();
        if (answerTexts != null) {
            Set<String> correctIndexes = new HashSet<>();
            if (answerCorrectIndexes != null) {
                correctIndexes.addAll(Arrays.asList(answerCorrectIndexes));
            }

            for (int i = 0; i < answerTexts.length; i++) {
                if (answerTexts[i] != null && !answerTexts[i].trim().isEmpty()) {
                    Answer answer = new Answer();
                    answer.setQuestion(question);
                    answer.setText(answerTexts[i].trim());
                    answer.setCorrect(correctIndexes.contains(String.valueOf(i)));
                    answer.setOrderIndex(i + 1);
                    answers.add(answer);
                }
            }
        }

        question.setAnswers(answers);
        quiz.getQuestions().add(question);
        quizService.save(quiz);

        redirectAttributes.addFlashAttribute("success", "Вопрос успешно добавлен!");
        return "redirect:/quizzes/" + id + "/edit";
    }

    @GetMapping("/{id}/delete")
    public String deleteQuiz(@PathVariable("id") int id,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        String userRole = (String) session.getAttribute("userRole");
        if (!"ADMIN".equals(userRole) && !"SUPERADMIN".equals(userRole)) {
            return "redirect:/auth/login";
        }

        Quiz quiz = quizService.findOne(id);
        if (quiz != null) {
            int topicId = quiz.getTopic().getId();
            quizService.delete(id);
            redirectAttributes.addFlashAttribute("success", "Тест успешно удален!");
            return "redirect:/topics/" + topicId;
        }

        return "redirect:/topics";
    }
}