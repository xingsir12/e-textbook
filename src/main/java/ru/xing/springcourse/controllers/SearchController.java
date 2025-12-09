package ru.xing.springcourse.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.xing.springcourse.models.Chapter;
import ru.xing.springcourse.models.Topic;
import ru.xing.springcourse.repositories.ChapterRepository;
import ru.xing.springcourse.repositories.TopicRepository;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/search")
public class SearchController {

    private final TopicRepository topicRepository;
    private final ChapterRepository chapterRepository;

    @Autowired
    public SearchController(TopicRepository topicRepository,
                            ChapterRepository chapterRepository) {
        this.topicRepository = topicRepository;
        this.chapterRepository = chapterRepository;
    }

    @GetMapping
    public String search(@RequestParam(value = "query", required = false) String query, Model model) {

        List<Topic> topics = new ArrayList<>();
        List<Chapter> chapters = new ArrayList<>();
        int totalResults = 0;

        if (query != null && !query.trim().isEmpty()) {
            try {
                // Поиск по темам
                topics = topicRepository.findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                        query, query
                );

                // Поиск по главам
                chapters = chapterRepository.findByTitleContainingIgnoreCaseOrSummaryContainingIgnoreCase(
                        query, query
                );



                totalResults = topics.size() + chapters.size();

            } catch (Exception e) {
                e.printStackTrace();
                model.addAttribute("error", "Ошибка при выполнении поиска: " + e.getMessage());
            }
        }

        model.addAttribute("topics", topics);
        model.addAttribute("chapters", chapters);
        model.addAttribute("query", query != null ? query : "");
        model.addAttribute("totalResults", totalResults);

        return "search/results";
    }
}