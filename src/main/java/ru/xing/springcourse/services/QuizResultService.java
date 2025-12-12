package ru.xing.springcourse.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.xing.springcourse.models.*;
import ru.xing.springcourse.repositories.QuizResultRepository;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class QuizResultService {

    @Autowired
    private QuizResultRepository quizResultRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private QuizService quizService;

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(QuizResultService.class);

    @Transactional
    public QuizResult saveQuizResult(Integer userId, Integer quizId,
                                     Integer scorePercentage, Integer correctAnswers,
                                     Integer totalQuestions, Boolean passed) {

        User user = userService.findOne(userId);
        Quiz quiz = quizService.findOne(quizId);

        if (user == null || quiz == null) {
            throw new IllegalArgumentException("Пользователь или тест не найден");
        }

        Integer attemptNumber = quizResultRepository.countAttemptsByUserAndQuiz(userId, quizId) + 1;

        QuizResult quizResult = new QuizResult(user, quiz, scorePercentage,
                correctAnswers, totalQuestions, passed);
        quizResult.setAttemptNumber(attemptNumber);

        return quizResultRepository.save(quizResult);
    }

    public List<QuizResult> getUserQuizResults(Integer userId) {
        logger.info("Получение результатов тестов для пользователя ID={}", userId);
        List<QuizResult> results = quizResultRepository.findActiveResultsByUser(userId);

        // Инициализируем необходимые поля отдельно
        for (QuizResult result : results) {
            if (result.getQuiz() != null) {
                // Инициализируем только то, что нужно для отображения
                result.getQuiz().getTitle(); // Инициализация lazy поля
                if (result.getQuiz().getTopic() != null) {
                    result.getQuiz().getTopic().getTitle(); // Инициализация topic
                }
            }
        }

        logger.info("Найдено результатов: {}", results.size());
        return results;
    }

    public QuizResult getQuizResultById(Integer resultId) {
        return quizResultRepository.findById(resultId).orElse(null);
    }

    @Transactional
    public void deleteQuizResult(Integer resultId, Integer userId) {
        quizResultRepository.softDeleteByIdAndUserId(resultId, userId);
    }

    public List<QuizResult> getQuizResultsByUserAndQuiz(Integer userId, Integer quizId) {
        return quizResultRepository.findByUserIdAndQuizIdAndDeletedFalse(userId, quizId);
    }

    public QuizResult getBestQuizResult(Integer userId, Integer quizId) {
        List<QuizResult> results = quizResultRepository.findByUserIdAndQuizIdAndDeletedFalse(userId, quizId);
        return results.stream()
                .max((r1, r2) -> Integer.compare(r1.getScorePercentage(), r2.getScorePercentage()))
                .orElse(null);
    }

    // Упрощенный метод без множественных JOIN FETCH
    public List<QuizResult> getUserQuizResultsSimple(Integer userId) {
        return quizResultRepository.findActiveResultsByUserSimple(userId);
    }
}