package ru.xing.springcourse.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.xing.springcourse.models.Chapter;
import ru.xing.springcourse.models.ContentBlock;
import ru.xing.springcourse.repositories.ContentBlockRepository;
import ru.xing.springcourse.services.ChapterService;

@Controller
@RequestMapping("/content-blocks")
public class ContentBlockController {

    private final ContentBlockRepository contentBlockRepository;
    private final ChapterService chapterService;

    @Autowired
    public ContentBlockController(ContentBlockRepository contentBlockRepository,
                                  ChapterService chapterService) {
        this.contentBlockRepository = contentBlockRepository;
        this.chapterService = chapterService;
    }

    @GetMapping("/new")
    public String newContentBlock(@RequestParam("chapterId") int chapterId, Model model) {
        Chapter chapter = chapterService.findOne(chapterId);
        model.addAttribute("chapter", chapter);
        model.addAttribute("contentBlock", new ContentBlock());
        return "content-blocks/new";
    }

    @PostMapping
    public String create(@RequestParam("chapterId") int chapterId,
                         @ModelAttribute ContentBlock contentBlock) {
        Chapter chapter = chapterService.findOne(chapterId);
        contentBlock.setChapter(chapter);
        contentBlockRepository.save(contentBlock);
        return "redirect:/chapters/" + chapterId;
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") int id, Model model) {
        ContentBlock block = contentBlockRepository.findById(id).orElse(null);
        if (block != null) {
            model.addAttribute("contentBlock", block);
            model.addAttribute("chapter", block.getChapter());
            return "content-blocks/edit";
        }
        return "redirect:/chapters";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable("id") int id,
                         @ModelAttribute ContentBlock contentBlock) {
        ContentBlock existing = contentBlockRepository.findById(id).orElse(null);
        if (existing != null) {
            existing.setContentType(contentBlock.getContentType());
            existing.setContent(contentBlock.getContent());
            contentBlockRepository.save(existing);
            return "redirect:/chapters/" + existing.getChapter().getId();
        }
        return "redirect:/chapters";
    }

    @GetMapping("/{id}/delete")
    public String delete(@PathVariable("id") int id) {
        ContentBlock block = contentBlockRepository.findById(id).orElse(null);
        if (block != null) {
            int chapterId = block.getChapter().getId();
            contentBlockRepository.delete(block);
            return "redirect:/chapters/" + chapterId;
        }
        return "redirect:/chapters";
    }
}
