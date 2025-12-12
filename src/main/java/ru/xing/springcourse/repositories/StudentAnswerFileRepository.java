package ru.xing.springcourse.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.xing.springcourse.models.StudentAnswerFile;
import ru.xing.springcourse.models.User;

import java.util.List;
import java.util.Optional;

public interface StudentAnswerFileRepository extends JpaRepository<StudentAnswerFile, Integer> {

    List<StudentAnswerFile> findByUser(User user);

    // Исправленный запрос с JOIN FETCH для всех связей
    @Query("SELECT DISTINCT f FROM StudentAnswerFile f " +
            "LEFT JOIN FETCH f.user " +
            "LEFT JOIN FETCH f.chapter c " +
            "LEFT JOIN FETCH c.topic " +
            "LEFT JOIN FETCH f.checkedBy " +
            "WHERE f.user.id = :userId " +
            "ORDER BY f.uploadedAt DESC")
    List<StudentAnswerFile> findByUserIdWithDetails(@Param("userId") Integer userId);

    List<StudentAnswerFile> findByChapterId(Integer chapterId);

    List<StudentAnswerFile> findByUserIdAndChapterId(Integer userId, Integer chapterId);

    Optional<StudentAnswerFile> findFirstByUserIdAndChapterIdOrderByUploadedAtDesc(Integer userId, Integer chapterId);

    // Для учителей: найти все файлы, ожидающие проверки
    @Query("SELECT DISTINCT f FROM StudentAnswerFile f " +
            "LEFT JOIN FETCH f.user " +
            "LEFT JOIN FETCH f.chapter c " +
            "LEFT JOIN FETCH c.topic " +
            "WHERE f.status = 'PENDING' OR f.status = 'UNDER_REVIEW' " +
            "ORDER BY f.uploadedAt DESC")
    List<StudentAnswerFile> findFilesForReview();

    // Найти файлы конкретного ученика по теме
    @Query("SELECT DISTINCT f FROM StudentAnswerFile f " +
            "LEFT JOIN FETCH f.user " +
            "LEFT JOIN FETCH f.chapter c " +
            "LEFT JOIN FETCH c.topic " +
            "WHERE f.user.id = :userId AND f.chapter.topic.id = :topicId")
    List<StudentAnswerFile> findByUserIdAndTopicId(@Param("userId") Integer userId, @Param("topicId") Integer topicId);

    // Базовый запрос для учителей
    @Query("SELECT DISTINCT f FROM StudentAnswerFile f " +
            "LEFT JOIN FETCH f.user " +
            "LEFT JOIN FETCH f.chapter c " +
            "LEFT JOIN FETCH c.topic " +
            "WHERE f.user.id = :userId " +
            "ORDER BY f.uploadedAt DESC")
    List<StudentAnswerFile> findFilesByUserId(@Param("userId") Integer userId);
}