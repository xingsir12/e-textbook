package ru.xing.springcourse.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.xing.springcourse.models.Topic;
import ru.xing.springcourse.repositories.TopicRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TopicService {
    private final TopicRepository topicRepository;

    @Autowired
    public TopicService(TopicRepository topicRepository) {
        this.topicRepository = topicRepository;
    }

    public List<Topic> findAll() {
        return topicRepository.findAll();
    }

    public List<Topic> findAllWithChapters() {
        return topicRepository.findAllWithChapters();
    }

    public Topic findOne(int id) {
        return topicRepository.findById(id).orElse(null);
    }

    @Transactional
    public void save(Topic topic) {
        topicRepository.save(topic);
    }

    @Transactional
    public void update(int id, Topic updatedTopic) {
        updatedTopic.setId(id);
        topicRepository.save(updatedTopic);
    }

    @Transactional
    public void delete(int id) {
        topicRepository.deleteById(id);
    }
}
