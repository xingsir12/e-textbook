package ru.xing.springcourse.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.xing.springcourse.models.ContentBlock;

import java.util.List;

@Repository
public interface ContentBlockRepository extends JpaRepository<ContentBlock, Integer> {
    List<ContentBlock> findByChapterId(int chapterId);
}
