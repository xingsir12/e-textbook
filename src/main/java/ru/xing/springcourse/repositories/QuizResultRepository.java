package ru.xing.springcourse.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.xing.springcourse.models.QuizResult;
import java.util.List;

@Repository
public interface QuizResultRepository extends JpaRepository<QuizResult, Integer> {

    List<QuizResult> findByUserIdAndDeletedFalseOrderByCompletedAtDesc(Integer userId);

    List<QuizResult> findByUserIdAndQuizIdAndDeletedFalse(Integer userId, Integer quizId);

    @Query("SELECT COUNT(qr) FROM QuizResult qr WHERE qr.user.id = :userId AND qr.quiz.id = :quizId")
    Integer countAttemptsByUserAndQuiz(@Param("userId") Integer userId, @Param("quizId") Integer quizId);

    @Modifying
    @Query("UPDATE QuizResult qr SET qr.deleted = true WHERE qr.id = :id AND qr.user.id = :userId")
    void softDeleteByIdAndUserId(@Param("id") Integer id, @Param("userId") Integer userId);

    // УПРОЩЕННЫЙ запрос - убрали загрузку вопросов и ответов
    @Query("SELECT DISTINCT qr FROM QuizResult qr " +
            "LEFT JOIN FETCH qr.user " +
            "LEFT JOIN FETCH qr.quiz q " +
            "LEFT JOIN FETCH q.topic " +
            "WHERE qr.user.id = :userId " +
            "AND qr.deleted = false " +
            "ORDER BY qr.completedAt DESC")
    List<QuizResult> findActiveResultsByUser(@Param("userId") Integer userId);

    // Альтернативный вариант с одним JOIN FETCH
    @Query("SELECT DISTINCT qr FROM QuizResult qr " +
            "LEFT JOIN FETCH qr.user " +
            "LEFT JOIN FETCH qr.quiz q " +
            "WHERE qr.user.id = :userId " +
            "AND qr.deleted = false " +
            "ORDER BY qr.completedAt DESC")
    List<QuizResult> findActiveResultsByUserSimple(@Param("userId") Integer userId);
}