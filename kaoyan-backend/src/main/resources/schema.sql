CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    avatar VARCHAR(255),
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sys_user_username UNIQUE (username)
);

CREATE TABLE IF NOT EXISTS exam_profile (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    undergraduate_school VARCHAR(100),
    undergraduate_major VARCHAR(100),
    gpa DECIMAL(4, 2),
    english_level VARCHAR(30),
    math_level VARCHAR(30),
    target_major VARCHAR(100),
    target_region VARCHAR(100),
    prep_start_date DATE,
    daily_study_minutes INT,
    cross_major TINYINT,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_exam_profile_user UNIQUE (user_id),
    CONSTRAINT fk_exam_profile_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS admission_goal (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    version_no INT NOT NULL,
    target_school VARCHAR(100) NOT NULL,
    target_major VARCHAR(100) NOT NULL,
    target_score INT,
    exam_year INT NOT NULL,
    exam_subjects VARCHAR(255),
    daily_study_minutes INT,
    is_current TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_admission_goal_user_version UNIQUE (user_id, version_no),
    CONSTRAINT fk_admission_goal_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
);
