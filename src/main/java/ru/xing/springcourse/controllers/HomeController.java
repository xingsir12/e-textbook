package ru.xing.springcourse.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.xing.springcourse.models.Topic;
import ru.xing.springcourse.services.TopicService;

import java.util.List;

@Controller
@Transactional(readOnly = true)
public class HomeController {

    private final TopicService topicService;

    @Autowired
    public HomeController(TopicService topicService) {
        this.topicService = topicService;
    }

    @GetMapping("/")
    public String index(Model model) {
        List<Topic> topics = topicService.findAll();
        // Инициализируем lazy коллекции
        for (Topic topic : topics) {
            if (topic.getChapters() != null) {
                topic.getChapters().size(); // Инициализируем коллекцию
            }
        }
        model.addAttribute("topics", topics);
        return "index";
    }
}