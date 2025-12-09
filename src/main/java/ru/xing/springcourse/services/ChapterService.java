package ru.xing.springcourse.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.xing.springcourse.models.Chapter;
import ru.xing.springcourse.repositories.ChapterRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ChapterService {
    private final ChapterRepository chapterRepository;

    @Autowired
    public ChapterService(ChapterRepository chapterRepository) {
        this.chapterRepository = chapterRepository;
    }

    public List<Chapter> findByTopic(int topicId) {
        return chapterRepository.findByTopicIdOrderByOrderIndex(topicId);
    }

    public Chapter findOne(int id) {
        return chapterRepository.findById(id).orElse(null);
    }

    @Transactional
    public void save(Chapter chapter) {
        chapterRepository.save(chapter);
    }

    @Transactional
    public void update(int id, Chapter updatedChapter) {
        updatedChapter.setId(id);
        chapterRepository.save(updatedChapter);
    }

    @Transactional
    public void delete(int id) {
        chapterRepository.deleteById(id);
    }
}
