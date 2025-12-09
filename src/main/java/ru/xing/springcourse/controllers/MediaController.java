package ru.xing.springcourse.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.xing.springcourse.config.SpringConfig;
import ru.xing.springcourse.models.Chapter;
import ru.xing.springcourse.models.Media;
import ru.xing.springcourse.repositories.MediaRepository;
import ru.xing.springcourse.services.ChapterService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Controller
@RequestMapping("/media")
public class MediaController {

    private final MediaRepository mediaRepository;
    private final ChapterService chapterService;

    @Autowired
    public MediaController(MediaRepository mediaRepository, ChapterService chapterService) {
        this.mediaRepository = mediaRepository;
        this.chapterService = chapterService;
    }

    @GetMapping("/new")
    public String newMedia(@RequestParam("chapterId") int chapterId, Model model) {
        Chapter chapter = chapterService.findOne(chapterId);
        model.addAttribute("chapter", chapter);
        model.addAttribute("media", new Media());
        return "media/new";
    }

    @PostMapping("/upload")
    public String uploadMedia(@RequestParam("chapterId") int chapterId,
                              @RequestParam("file") MultipartFile file,
                              @RequestParam("mediaType") String mediaType,
                              @RequestParam("title") String title,
                              @RequestParam("description") String description,
                              RedirectAttributes redirectAttributes) {

        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Файл не выбран");
            return "redirect:/media/new?chapterId=" + chapterId;
        }

        try {
            // Получаем директорию для загрузки
            String uploadDir = SpringConfig.getUploadPath();
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // Генерируем уникальное имя файла
            String originalFileName = file.getOriginalFilename();
            String fileName = UUID.randomUUID() + "_" + originalFileName;
            Path filePath = dir.toPath().resolve(fileName);

            // Сохраняем файл на диск
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Сохраняем информацию в БД
            Chapter chapter = chapterService.findOne(chapterId);

            Media media = new Media();
            media.setChapter(chapter);
            media.setMediaType(mediaType);
            media.setFilePath("/uploads/" + fileName);
            media.setTitle(title);
            media.setDescription(description);
            media.setMimeType(file.getContentType());

            mediaRepository.save(media);

            return "redirect:/chapters/" + chapterId;

        } catch (IOException e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка загрузки файла: " + e.getMessage());
            return "redirect:/media/new?chapterId=" + chapterId;
        }
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") int id, Model model) {
        Media media = mediaRepository.findById(id).orElse(null);
        if (media != null) {
            model.addAttribute("media", media);
            model.addAttribute("chapter", media.getChapter());
            return "media/edit";
        }
        return "redirect:/chapters";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable("id") int id, @ModelAttribute Media media) {
        Media existing = mediaRepository.findById(id).orElse(null);
        if (existing != null) {
            existing.setTitle(media.getTitle());
            existing.setDescription(media.getDescription());
            existing.setMediaType(media.getMediaType());
            mediaRepository.save(existing);
            return "redirect:/chapters/" + existing.getChapter().getId();
        }
        return "redirect:/chapters";
    }

    @GetMapping("/{id}/delete")
    public String delete(@PathVariable("id") int id) {
        Media media = mediaRepository.findById(id).orElse(null);
        if (media != null) {
            int chapterId = media.getChapter().getId();

            // Удаляем файл с диска
            try {
                String uploadDir = SpringConfig.getUploadPath();
                String filePath = media.getFilePath().replace("/uploads/", "");
                File file = new File(uploadDir + File.separator + filePath);
                if (file.exists()) {
                    file.delete();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            // Удаляем из БД
            mediaRepository.delete(media);
            return "redirect:/chapters/" + chapterId;
        }
        return "redirect:/chapters";
    }
}
