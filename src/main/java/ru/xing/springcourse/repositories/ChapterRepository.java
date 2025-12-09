package ru.xing.springcourse.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.xing.springcourse.models.Chapter;

import java.util.List;

public interface ChapterRepository extends JpaRepository<Chapter, Integer> {
    List<Chapter> findByTopicIdOrderByOrderIndex(int topicId);

    List<Chapter> findByTitleContainingIgnoreCaseOrSummaryContainingIgnoreCase(
            String title, String summary
    );

    List<Chapter> findByTopicIdOrderByOrderIndexAsc(Integer topicId);
}
