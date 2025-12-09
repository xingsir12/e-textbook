package ru.xing.springcourse.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.xing.springcourse.models.Topic;

import java.util.List;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Integer> {
    List<Topic> findByTitleIgnoreCaseContainingOrDescriptionIgnoreCaseContaining(
            String title, String description
    );

    @Query("SELECT DISTINCT t FROM Topic t LEFT JOIN FETCH t.chapters")
    List<Topic> findAllWithChapters();

    List<Topic> findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String title, String description
    );
}
