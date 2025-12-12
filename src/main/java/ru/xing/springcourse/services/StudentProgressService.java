package ru.xing.springcourse.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.xing.springcourse.models.*;
import ru.xing.springcourse.repositories.StudentProgressRepository;
import ru.xing.springcourse.repositories.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class StudentProgressService {

    private final StudentProgressRepository progressRepository;
    private final UserRepository userRepository;

    @Autowired
    public StudentProgressService(StudentProgressRepository progressRepository,
                                  UserRepository userRepository) {
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
    }

    public List<StudentProgress> findByUser(int userId) {
        return progressRepository.findByUserIdOrderByStartedAtDesc(userId);
    }

    public Optional<StudentProgress> findByUserAndChapter(int userId, int chapterId) {
        return progressRepository.findByUserIdAndChapterId(userId, chapterId);
    }

    public List<StudentProgress> getStudentProgressWithChapter(Integer userId) {
        return progressRepository.findByUserIdWithDetails(userId);
    }

    @Transactional
    public StudentProgress startChapter(User user, Chapter chapter) {
        Optional<StudentProgress> existing = progressRepository.findByUserIdAndChapterId(user.getId(), chapter.getId());

        if (existing.isPresent()) {
            return existing.get();
        }

        StudentProgress progress = new StudentProgress();
        progress.setUser(user);
        progress.setChapter(chapter);
        progress.setStatus(ProgressStatus.IN_PROGRESS);
        progress.setStartedAt(LocalDateTime.now());

        return progressRepository.save(progress);
    }

    @Transactional
    public void completeChapter(int userId, int chapterId) {
        Optional<StudentProgress> progressOpt = progressRepository.findByUserIdAndChapterId(userId, chapterId);

        if (progressOpt.isPresent()) {
            StudentProgress progress = progressOpt.get();
            progress.setStatus(ProgressStatus.COMPLETED);
            progress.setCompletedAt(LocalDateTime.now());
            progressRepository.save(progress);
        }
    }

    @Transactional
    public void teacherCheck(int progressId, boolean approved, String comment, User teacher) {
        StudentProgress progress = progressRepository.findById(progressId).orElseThrow();

        progress.setTeacherMark(approved);
        progress.setStatus(approved ? ProgressStatus.APPROVED : ProgressStatus.REJECTED);
        progress.setCheckedBy(teacher);
        progress.setTeacherComment(comment);
        progress.setCheckedAt(LocalDateTime.now());

        progressRepository.save(progress);
    }

    public List<StudentProgress> getPendingReviews() {
        return progressRepository.findByStatusOrderByCompletedAtDesc(ProgressStatus.COMPLETED);
    }

    // Новые методы для учителей
    public List<User> getAllStudents() {
        return userRepository.findByRole(Role.USER);
    }

    public List<User> searchStudents(String query) {
        return userRepository.findByRoleAndUsernameContainingIgnoreCaseOrRoleAndFullNameContainingIgnoreCase(
                Role.USER, query, Role.USER, query
        );
    }

    public StudentProgress findProgressById(int id) {
        return progressRepository.findById(id).orElse(null);
    }

    public List<StudentProgress> getStudentProgressByUserId(Integer userId) {
        return progressRepository.findByUserId(userId);
    }
}