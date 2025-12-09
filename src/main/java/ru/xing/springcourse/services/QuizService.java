package ru.xing.springcourse.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.xing.springcourse.models.Question;
import ru.xing.springcourse.models.Quiz;
import ru.xing.springcourse.repositories.QuestionRepository;
import ru.xing.springcourse.repositories.QuizRepository;

import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;

    @Autowired
    public QuizService(QuizRepository quizRepository, QuestionRepository questionRepository) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
    }

    public Quiz findOne(int id) {
        return quizRepository.findById(id).orElse(null);
    }

    public List<Quiz> findByChapterId(int chapterId) {
        return quizRepository.findByChapterId(chapterId);
    }

    public List<Question> getQuestionsByQuizId(int quizId) {
        return questionRepository.findByQuizIdOrderByOrderIndex(quizId);
    }

    /**
     * Проверяет ответы пользователя и возвращает результаты
     * @param quiz - тест
     * @param userAnswers - Map<question_id, answer_id> или Map<question_id, text>
     * @return QuizResult объект с результатами
     */
    public QuizResult checkAnswers(Quiz quiz, Map<String, String> userAnswers) {
        QuizResult result = new QuizResult();
        result.setQuizId(quiz.getId());
        result.setQuizTitle(quiz.getTitle());

        List<Question> questions = quiz.getQuestions();
        int correctAnswers = 0;
        int totalQuestions = questions.size();

        for (Question question : questions) {
            String userAnswer = userAnswers.get("question_" + question.getId());

            if (userAnswer == null) {
                continue;
            }

            boolean isCorrect = false;

            // Для single/multiple choice
            if ("single".equals(question.getType()) || "multiple".equals(question.getType())) {
                int answerId = Integer.parseInt(userAnswer);
                for (var answer : question.getAnswers()) {
                    if (answer.getId() == answerId && answer.isCorrect()) {
                        isCorrect = true;
                        break;
                    }
                }
            }
            // Для текстовых ответов
            else if ("text".equals(question.getType())) {
                for (var answer : question.getAnswers()) {
                    if (answer.getText().equalsIgnoreCase(userAnswer.trim()) && answer.isCorrect()) {
                        isCorrect = true;
                        break;
                    }
                }
            }

            if (isCorrect) {
                correctAnswers++;
            }

            result.addQuestionResult(new QuestionResult(
                    question.getId(),
                    question.getText(),
                    isCorrect
            ));
        }

        result.setCorrectAnswers(correctAnswers);
        result.setTotalQuestions(totalQuestions);
        result.setPercentage((int) ((double) correctAnswers / totalQuestions * 100));
        result.setPassed(result.getPercentage() >= quiz.getPassingScore());

        return result;
    }

    @Transactional
    public void save(Quiz quiz) {
        quizRepository.save(quiz);
    }

    @Transactional
    public void delete(int id) {
        quizRepository.deleteById(id);
    }

    // Вспомогательный класс для результатов
    public static class QuizResult {
        private int quizId;
        private String quizTitle;
        private int correctAnswers;
        private int totalQuestions;
        private int percentage;
        private boolean passed;
        private List<QuestionResult> questionResults = new java.util.ArrayList<>();

        // Getters and Setters
        public int getQuizId() { return quizId; }
        public void setQuizId(int quizId) { this.quizId = quizId; }

        public String getQuizTitle() { return quizTitle; }
        public void setQuizTitle(String quizTitle) { this.quizTitle = quizTitle; }

        public int getCorrectAnswers() { return correctAnswers; }
        public void setCorrectAnswers(int correctAnswers) { this.correctAnswers = correctAnswers; }

        public int getTotalQuestions() { return totalQuestions; }
        public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

        public int getPercentage() { return percentage; }
        public void setPercentage(int percentage) { this.percentage = percentage; }

        public boolean isPassed() { return passed; }
        public void setPassed(boolean passed) { this.passed = passed; }

        public List<QuestionResult> getQuestionResults() { return questionResults; }
        public void addQuestionResult(QuestionResult qr) { questionResults.add(qr); }
    }

    public static class QuestionResult {
        private int questionId;
        private String questionText;
        private boolean correct;

        public QuestionResult(int questionId, String questionText, boolean correct) {
            this.questionId = questionId;
            this.questionText = questionText;
            this.correct = correct;
        }

        public int getQuestionId() { return questionId; }
        public String getQuestionText() { return questionText; }
        public boolean isCorrect() { return correct; }
    }
}