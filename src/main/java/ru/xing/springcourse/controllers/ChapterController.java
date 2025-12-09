package ru.xing.springcourse.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.xing.springcourse.models.Chapter;
import ru.xing.springcourse.models.Topic;
import ru.xing.springcourse.repositories.ContentBlockRepository;
import ru.xing.springcourse.repositories.MediaRepository;
import ru.xing.springcourse.services.ChapterService;
import ru.xing.springcourse.services.TopicService;

import java.util.List;

@Controller
@RequestMapping("/chapters")
public class ChapterController {

    private final TopicService topicService;
    private final ChapterService chapterService;
    private final ContentBlockRepository contentBlockRepository;
    private final MediaRepository mediaRepository;

    @Autowired
    public ChapterController(TopicService topicService,
                             ChapterService chapterService,
                             ContentBlockRepository contentBlockRepository,
                             MediaRepository mediaRepository) {
        this.topicService = topicService;
        this.chapterService = chapterService;
        this.contentBlockRepository = contentBlockRepository;
        this.mediaRepository = mediaRepository;
    }

    @GetMapping("/new")
    public String newChapter(@RequestParam("topicId") int topicId, Model model) {
        Topic topic = topicService.findOne(topicId);
        model.addAttribute("topic", topic);
        model.addAttribute("chapter", new Chapter());
        return "chapters/new";
    }

    @PostMapping
    public String create(@RequestParam("topicId") int topicId,
                         @ModelAttribute("chapter") Chapter chapter) {
        Topic topic = topicService.findOne(topicId);
        chapter.setTopic(topic);
        chapterService.save(chapter);
        return "redirect:/topics/" + topicId;
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public String show(@PathVariable("id") int id, Model model) {
        Chapter chapter = chapterService.findOne(id);
        List<Chapter> allChapters = chapterService.findByTopic(chapter.getTopic().getId());

        model.addAttribute("chapter", chapter);
        model.addAttribute("contentBlocks", contentBlockRepository.findByChapterId(id));
        model.addAttribute("media", mediaRepository.findByChapterId(id));

        // Навигация между главами - ИСПРАВЛЕННАЯ ВЕРСИЯ
        int currentIndex = -1;
        for (int i = 0; i < allChapters.size(); i++) {
            if (allChapters.get(i).getId() == id) {
                currentIndex = i;
                break;
            }
        }

        if (currentIndex != -1) {
            if (currentIndex > 0) {
                model.addAttribute("previousChapter", allChapters.get(currentIndex - 1));
            }
            if (currentIndex < allChapters.size() - 1) {
                model.addAttribute("nextChapter", allChapters.get(currentIndex + 1));
            }
        }

        return "chapters/show";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") int id, Model model) {
        Chapter chapter = chapterService.findOne(id);
        model.addAttribute("chapter", chapter);
        model.addAttribute("topic", chapter.getTopic());
        return "chapters/edit";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable("id") int id,
                         @ModelAttribute("chapter") Chapter updatedChapter) {
        Chapter existing = chapterService.findOne(id);
        if (existing != null) {
            existing.setTitle(updatedChapter.getTitle());
            existing.setOrderIndex(updatedChapter.getOrderIndex());
            existing.setSummary(updatedChapter.getSummary());
            chapterService.save(existing);
            return "redirect:/chapters/" + id;
        }
        return "redirect:/topics"; // fallback если глава не найдена
    }

    @GetMapping("/{id}/delete")
    public String delete(@PathVariable("id") int id) {
        Chapter chapter = chapterService.findOne(id);
        if (chapter != null) {
            int topicId = chapter.getTopic().getId();
            chapterService.delete(id);
            return "redirect:/topics/" + topicId;
        }
        return "redirect:/topics";
    }
}
