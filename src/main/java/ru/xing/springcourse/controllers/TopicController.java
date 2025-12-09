package ru.xing.springcourse.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.xing.springcourse.models.Chapter;
import ru.xing.springcourse.models.Topic;
import ru.xing.springcourse.services.ChapterService;
import ru.xing.springcourse.services.TopicService;

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/topics")
public class TopicController {

    private final TopicService topicService;
    private final ChapterService chapterService;

    @Autowired
    public TopicController(TopicService topicService, ChapterService chapterService) {
        this.topicService = topicService;
        this.chapterService = chapterService;
    }

    @GetMapping()
    public String index(Model model) {
        List<Topic> topics = topicService.findAllWithChapters();
        topics.sort(Comparator.comparing(Topic::getId));
        model.addAttribute("topics", topics);
        return "topics/index";
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public String show(@PathVariable("id") int id, Model model) {
        Topic topic = topicService.findOne(id);
        List<Chapter> chapters = chapterService.findByTopic(id);

        model.addAttribute("topic", topic);
        model.addAttribute("chapters", chapters);
        return "topics/show";
    }

    @GetMapping("/new")
    public String newTopic(@ModelAttribute("topic") Topic topic) {
        return "topics/new";
    }

    @PostMapping()
    public String create(@ModelAttribute("topic") Topic topic) {
        topicService.save(topic);
        return "redirect:/topics";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") int id, Model model) {
        Topic topic = topicService.findOne(id);
        model.addAttribute("topic", topic);
        return "topics/edit";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable("id") int id,
                         @ModelAttribute("topic") Topic topic) {
        Topic existing = topicService.findOne(id);
        if (existing != null) {
            existing.setTitle(topic.getTitle());
            existing.setDescription(topic.getDescription());
            topicService.save(existing);
        }
        return "redirect:/topics/" + id;
    }

    @GetMapping("/{id}/delete")
    public String delete(@PathVariable("id") int id) {
        topicService.delete(id);
        return "redirect:/topics";
    }
}
