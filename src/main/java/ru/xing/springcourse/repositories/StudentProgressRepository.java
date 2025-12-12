package ru.xing.springcourse.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.xing.springcourse.models.StudentProgress;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentProgressRepository extends JpaRepository<StudentProgress, Integer> {

    List<StudentProgress> findByUserId(int userId);

    List<StudentProgress> findByUserIdOrderByStartedAtDesc(int userId);

    Optional<StudentProgress> findByUserIdAndChapterId(int userId, int chapterId);

    List<StudentProgress> findByChapterId(int chapterId);

    // Для учителя: найти все работы, ожидающие проверки
    List<StudentProgress> findByStatusOrderByCompletedAtDesc(ru.xing.springcourse.models.ProgressStatus status);

    // Улучшенный запрос с JOIN FETCH для всех связей
    @Query("SELECT DISTINCT sp FROM StudentProgress sp " +
            "LEFT JOIN FETCH sp.user " +
            "LEFT JOIN FETCH sp.chapter c " +
            "LEFT JOIN FETCH c.topic " +
            "LEFT JOIN FETCH sp.checkedBy " +
            "WHERE sp.user.id = :userId " +
            "ORDER BY sp.startedAt DESC")
    List<StudentProgress> findByUserIdWithDetails(@Param("userId") Integer userId);
}