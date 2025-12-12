-- ===============================
-- TOPIC
-- ===============================
CREATE TABLE topic (
                       id SERIAL PRIMARY KEY,
                       title VARCHAR(255) NOT NULL,
                       description TEXT
);

-- ===============================
-- CHAPTER
-- ===============================
CREATE TABLE chapter (
                         id SERIAL PRIMARY KEY,
                         topic_id INT NOT NULL REFERENCES topic(id) ON DELETE CASCADE,
                         title VARCHAR(255) NOT NULL,
                         order_index INT NOT NULL
);

-- ===============================
-- CONTENT_BLOCK
-- ===============================
CREATE TABLE content_block (
                               id SERIAL PRIMARY KEY,
                               chapter_id INT NOT NULL REFERENCES chapter(id) ON DELETE CASCADE,
                               content_type VARCHAR(50) NOT NULL,     -- text, html, code, formula
                               content TEXT NOT NULL
);

-- ===============================
-- MEDIA
-- ===============================
CREATE TABLE media (
                       id SERIAL PRIMARY KEY,
                       chapter_id INT NOT NULL REFERENCES chapter(id) ON DELETE CASCADE,
                       media_type VARCHAR(50) NOT NULL,       -- image, video, audio, animation
                       file_path TEXT NOT NULL,
                       description TEXT
);

ALTER TABLE chapter ADD COLUMN summary VARCHAR(500);

-- ============================================
-- Таблица пользователей
-- ============================================
CREATE TABLE users (
                       id SERIAL PRIMARY KEY,
                       username VARCHAR(50) UNIQUE NOT NULL,
                       email VARCHAR(100) UNIQUE NOT NULL,
                       password VARCHAR(255) NOT NULL,
                       full_name VARCHAR(150),
                        role VARCHAR(50),
                       enabled BOOLEAN DEFAULT true,
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Индексы для users
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);

-- ============================================
-- Таблица тестов
-- ============================================
CREATE TABLE quiz (
                      id SERIAL PRIMARY KEY,
                      chapter_id INTEGER NOT NULL,
                      title VARCHAR(255) NOT NULL,
                      description TEXT,
                      passing_score INTEGER DEFAULT 70,
                      created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                      CONSTRAINT fk_quiz_chapter FOREIGN KEY (chapter_id)
                          REFERENCES chapter(id) ON DELETE CASCADE
);

ALTER TABLE quiz ADD COLUMN topic_id INT REFERENCES topic(id) ON DELETE CASCADE;

-- Индекс для quiz
CREATE INDEX idx_quiz_chapter_id ON quiz(chapter_id);

-- ============================================
-- Таблица вопросов
-- ============================================
CREATE TABLE question (
                          id SERIAL PRIMARY KEY,
                          quiz_id INTEGER NOT NULL,
                          text TEXT NOT NULL,
                          question_type VARCHAR(50) DEFAULT 'single',
                          order_index INTEGER DEFAULT 0,
                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                          CONSTRAINT fk_question_quiz FOREIGN KEY (quiz_id)
                              REFERENCES quiz(id) ON DELETE CASCADE
);

-- Индексы для question
CREATE INDEX idx_question_quiz_id ON question(quiz_id);
CREATE INDEX idx_question_order ON question(quiz_id, order_index);

-- ============================================
-- Таблица ответов
-- ============================================
CREATE TABLE answer (
                        id SERIAL PRIMARY KEY,
                        question_id INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        is_correct BOOLEAN DEFAULT false,
                        order_index INTEGER DEFAULT 0,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT fk_answer_question FOREIGN KEY (question_id)
                            REFERENCES question(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS student_answer_files (
                                                    id SERIAL PRIMARY KEY,
                                                    user_id INTEGER NOT NULL,
                                                    chapter_id INTEGER NOT NULL,
                                                    original_filename VARCHAR(255) NOT NULL,
                                                    stored_filename VARCHAR(255) NOT NULL,
                                                    file_path TEXT NOT NULL,
                                                    file_size BIGINT,
                                                    mime_type VARCHAR(100),
                                                    description TEXT,
                                                    status VARCHAR(50) DEFAULT 'PENDING',
                                                    teacher_comment TEXT,
                                                    teacher_mark INTEGER,
                                                    checked_by INTEGER,
                                                    checked_at TIMESTAMP,
                                                    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                                                    CONSTRAINT fk_student_file_user FOREIGN KEY (user_id)
                                                        REFERENCES users(id) ON DELETE CASCADE,
                                                    CONSTRAINT fk_student_file_chapter FOREIGN KEY (chapter_id)
                                                        REFERENCES chapter(id) ON DELETE CASCADE,
                                                    CONSTRAINT fk_student_file_checked_by FOREIGN KEY (checked_by)
                                                        REFERENCES users(id) ON DELETE SET NULL
);

-- Создайте индекс для быстрого поиска
CREATE INDEX idx_student_files_user ON student_answer_files(user_id);
CREATE INDEX idx_student_files_chapter ON student_answer_files(chapter_id);
CREATE INDEX idx_student_files_status ON student_answer_files(status);

-- Индексы для answer
CREATE INDEX idx_answer_question_id ON answer(question_id);
CREATE INDEX idx_answer_is_correct ON answer(question_id, is_correct);

-- ============================================
-- Таблица прогресса пользователей
-- ============================================
CREATE TABLE user_progress (
                               id SERIAL PRIMARY KEY,
                               user_id INTEGER NOT NULL,
                               quiz_id INTEGER NOT NULL,
                               score INTEGER,
                               correct_answers INTEGER,
                               total_questions INTEGER,
                               percentage INTEGER,
                               passed BOOLEAN DEFAULT false,
                               completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                               CONSTRAINT fk_user_progress_user FOREIGN KEY (user_id)
                                   REFERENCES users(id) ON DELETE CASCADE,
                               CONSTRAINT fk_user_progress_quiz FOREIGN KEY (quiz_id)
                                   REFERENCES quiz(id) ON DELETE CASCADE,
                               CONSTRAINT uk_user_quiz UNIQUE(user_id, quiz_id)
);

-- Индексы для user_progress
CREATE INDEX idx_user_progress_user_id ON user_progress(user_id);
CREATE INDEX idx_user_progress_quiz_id ON user_progress(quiz_id);
CREATE INDEX idx_user_progress_completed ON user_progress(completed_at);

-- ============================================
-- Таблица настроек пользователя
-- ============================================
CREATE TABLE user_settings (
                               id SERIAL PRIMARY KEY,
                               user_id INTEGER UNIQUE NOT NULL,
                               language VARCHAR(10) DEFAULT 'ru',
                               theme VARCHAR(20) DEFAULT 'light',
                               sound_enabled BOOLEAN DEFAULT true,
                               notifications_enabled BOOLEAN DEFAULT true,
                               updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                               CONSTRAINT fk_user_settings_user FOREIGN KEY (user_id)
                                   REFERENCES users(id) ON DELETE CASCADE
);

-- Индекс для user_settings
CREATE INDEX idx_user_settings_user_id ON user_settings(user_id);

CREATE TABLE student_progress (
                                  id SERIAL PRIMARY KEY,
                                  user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                  chapter_id INT NOT NULL REFERENCES chapter(id) ON DELETE CASCADE,
                                  status VARCHAR(50) NOT NULL DEFAULT 'NOT_STARTED',
                                  teacher_mark BOOLEAN,
                                  checked_by INT REFERENCES users(id),
                                  teacher_comment TEXT,
                                  started_at TIMESTAMP,
                                  completed_at TIMESTAMP,
                                  checked_at TIMESTAMP,
                                  UNIQUE(user_id, chapter_id)
);

CREATE TABLE quiz_results (
                              id SERIAL PRIMARY KEY,
                              user_id INTEGER NOT NULL,
                              quiz_id INTEGER NOT NULL,
                              score_percentage INTEGER NOT NULL,
                              correct_answers INTEGER NOT NULL,
                              total_questions INTEGER NOT NULL,
                              passed BOOLEAN NOT NULL,
                              completed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              attempt_number INTEGER DEFAULT 1,
                              deleted BOOLEAN DEFAULT FALSE,

                              CONSTRAINT fk_quiz_result_user FOREIGN KEY (user_id)
                                  REFERENCES users(id) ON DELETE CASCADE,
                              CONSTRAINT fk_quiz_result_quiz FOREIGN KEY (quiz_id)
                                  REFERENCES quiz(id) ON DELETE CASCADE
);

-- Индекс для быстрого поиска по пользователю
CREATE INDEX idx_quiz_results_user ON quiz_results(user_id) WHERE NOT deleted;
-- ============================================
-- ПРИМЕРЫ ДАННЫХ ДЛЯ ТЕСТИРОВАНИЯ
-- ============================================

-- Пример пользователя (пароль: password123 -> BCrypt хеш)
INSERT INTO users (username, email, password, full_name, enabled)
VALUES (
           'testuser',
           'test@example.com',
           '$2a$10$SlVZQkYzL1d3WDd3dWQyZOJ3d3d3d3d3d3d3d3d3d3d3d3d3d3d3d',
           'Test User',
           true
       );

-- Пример теста для главы (предполагается, что chapter с id=1 существует)
INSERT INTO quiz (chapter_id, title, description, passing_score)
VALUES (
           1,
           'Тест: Основные концепции БД',
           'Проверьте свои знания по основным концепциям баз данных',
           70
       );

-- Примеры вопросов для теста (предполагается, что quiz с id=1 существует)

-- Вопрос 1: Single choice
INSERT INTO question (quiz_id, text, question_type, order_index)
VALUES (
           1,
           'Что такое нормализация базы данных?',
           'single',
           1
       );

-- Ответы на вопрос 1
INSERT INTO answer (question_id, text, is_correct, order_index)
VALUES
    (1, 'Процесс оптимизации структуры БД для уменьшения избыточности данных', true, 1),
    (1, 'Процесс резервного копирования данных', false, 2),
    (1, 'Процесс шифрования базы данных', false, 3),
    (1, 'Процесс восстановления данных после сбоя', false, 4);

-- Вопрос 2: Multiple choice
INSERT INTO question (quiz_id, text, question_type, order_index)
VALUES (
           1,
           'Выберите правильные формы нормализации:',
           'multiple',
           2
       );

-- Ответы на вопрос 2
INSERT INTO answer (question_id, text, is_correct, order_index)
VALUES
    (2, '1NF (Первая нормальная форма)', true, 1),
    (2, '2NF (Вторая нормальная форма)', true, 2),
    (2, '3NF (Третья нормальная форма)', true, 3),
    (2, '5NF (Пятая нормальная форма)', false, 4);

-- Вопрос 3: Text answer
INSERT INTO question (quiz_id, text, question_type, order_index)
VALUES (
           1,
           'Назовите основного создателя SQL (без учёта регистра):',
           'text',
           3
       );

-- Ответы на вопрос 3
INSERT INTO answer (question_id, text, is_correct, order_index)
VALUES
    (3, 'Donald Chamberlin', true, 1),
    (3, 'Ed Codd', false, 2),
    (3, 'Raymond Boyce', false, 3);

-- ============================================
-- ПРЕДСТАВЛЕНИЯ (VIEWS) ДЛЯ УДОБСТВА
-- ============================================

-- Представление для статистики пользователя
CREATE VIEW v_user_statistics AS
SELECT
    u.id,
    u.username,
    u.email,
    COUNT(DISTINCT up.quiz_id) as quizzes_passed,
    AVG(up.percentage) as avg_score,
    MAX(up.percentage) as max_score,
    COUNT(DISTINCT CASE WHEN up.passed THEN up.quiz_id END) as quizzes_completed
FROM users u
         LEFT JOIN user_progress up ON u.id = up.user_id
GROUP BY u.id, u.username, u.email;

-- Представление для информации о тестах
CREATE VIEW v_quiz_statistics AS
SELECT
    q.id,
    q.title,
    c.title as chapter_title,
    t.title as topic_title,
    COUNT(DISTINCT que.id) as total_questions,
    COUNT(DISTINCT up.user_id) as users_passed,
    AVG(up.percentage) as avg_score
FROM quiz q
         JOIN chapter c ON q.chapter_id = c.id
         JOIN topic t ON c.topic_id = t.id
         LEFT JOIN question que ON q.id = que.quiz_id
         LEFT JOIN user_progress up ON q.id = up.quiz_id AND up.passed = true
GROUP BY q.id, q.title, c.title, t.title;

-- ============================================
-- ПРОЦЕДУРЫ И ФУНКЦИИ
-- ============================================

-- Функция для подсчёта процента в тесте
CREATE OR REPLACE FUNCTION calculate_percentage(correct_answers INTEGER, total_questions INTEGER)
    RETURNS INTEGER AS $$
BEGIN
    IF total_questions = 0 THEN
        RETURN 0;
    END IF;
    RETURN ROUND((correct_answers::NUMERIC / total_questions) * 100)::INTEGER;
END;
$$ LANGUAGE plpgsql;

-- Функция для обновления прогресса пользователя
CREATE OR REPLACE FUNCTION update_user_progress(
    p_user_id INTEGER,
    p_quiz_id INTEGER,
    p_correct_answers INTEGER,
    p_total_questions INTEGER
)
    RETURNS BOOLEAN AS $$
DECLARE
    v_percentage INTEGER;
    v_passing_score INTEGER;
BEGIN
    -- Получаем требуемый балл для этого теста
    SELECT passing_score INTO v_passing_score FROM quiz WHERE id = p_quiz_id;

    -- Вычисляем процент
    v_percentage := calculate_percentage(p_correct_answers, p_total_questions);

    -- Вставляем или обновляем прогресс
    INSERT INTO user_progress (user_id, quiz_id, correct_answers, total_questions, percentage, passed)
    VALUES (p_user_id, p_quiz_id, p_correct_answers, p_total_questions, v_percentage, v_percentage >= v_passing_score)
    ON CONFLICT (user_id, quiz_id)
        DO UPDATE SET
                      correct_answers = p_correct_answers,
                      total_questions = p_total_questions,
                      percentage = v_percentage,
                      passed = v_percentage >= v_passing_score,
                      completed_at = CURRENT_TIMESTAMP;

    RETURN TRUE;
END;
$$ LANGUAGE plpgsql;

-- ============================================
-- ТРИГГЕРЫ
-- ============================================

-- Триггер для создания настроек пользователя при регистрации
CREATE OR REPLACE FUNCTION create_user_settings()
    RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO user_settings (user_id, language, theme)
    VALUES (NEW.id, 'ru', 'light');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_create_user_settings
    AFTER INSERT ON users
    FOR EACH ROW
EXECUTE FUNCTION create_user_settings();

-- ============================================
-- КОММЕНТАРИИ К ТАБЛИЦАМ
-- ============================================

COMMENT ON TABLE users IS 'Таблица пользователей';
COMMENT ON TABLE quiz IS 'Таблица тестов по главам';
COMMENT ON TABLE question IS 'Таблица вопросов в тестах';
COMMENT ON TABLE answer IS 'Таблица ответов на вопросы';
COMMENT ON TABLE user_progress IS 'Таблица прогресса прохождения тестов';
COMMENT ON TABLE user_settings IS 'Таблица персональных настроек пользователя';

COMMENT ON COLUMN users.username IS 'Уникальный логин пользователя';
COMMENT ON COLUMN users.email IS 'Электронная почта пользователя';
COMMENT ON COLUMN users.password IS 'Хеш пароля (BCrypt)';
COMMENT ON COLUMN users.enabled IS 'Активирован ли аккаунт';

COMMENT ON COLUMN quiz.passing_score IS 'Минимальный процент для прохождения теста';
COMMENT ON COLUMN question.question_type IS 'Тип вопроса: single, multiple, text';
COMMENT ON COLUMN answer.is_correct IS 'Является ли ответ правильным';

COMMENT ON COLUMN user_progress.percentage IS 'Процент правильных ответов';
COMMENT ON COLUMN user_progress.passed IS 'Пройден ли тест';

-- Вставка пользователя с ролью ADMIN
-- Пароль: admin123 (BCrypt хеш)
INSERT INTO users (username, email, password, full_name, role, enabled, created_at)
VALUES (
           'admin',
           'admin@example.com',
           '$2a$10$xLGfYvH6d.NqV9xPQJ9ZPeSrU6F7j5cAWLlGkZl1jF9v9pJBFR3Ma',
           'Administrator',
           'ADMIN',
           true,
           CURRENT_TIMESTAMP
       );

-- Вставка пользователя с ролью SUPERADMIN
-- Пароль: superadmin123 (BCrypt хеш)
INSERT INTO users (username, email, password, full_name, role, enabled, created_at)
VALUES (
           'superadmin',
           'superadmin@example.com',
           '$2a$10$N9qo8uLOickgx2ZMRZoMye.L4J6zVTJHcG.1F.JJQjT8E7fKHN8R2',
           'Super Administrator',
           'SUPERADMIN',
           true,
           CURRENT_TIMESTAMP
       );
