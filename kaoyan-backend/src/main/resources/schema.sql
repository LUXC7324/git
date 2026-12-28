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

CREATE TABLE IF NOT EXISTS school (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(20),
    province VARCHAR(30) NOT NULL,
    city VARCHAR(30) NOT NULL,
    tags VARCHAR(100),
    school_type VARCHAR(30),
    website VARCHAR(255),
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS school_program (
    id BIGINT NOT NULL AUTO_INCREMENT,
    school_id BIGINT NOT NULL,
    college_name VARCHAR(120) NOT NULL,
    major_code VARCHAR(20) NOT NULL,
    major_name VARCHAR(120) NOT NULL,
    category VARCHAR(40) NOT NULL,
    degree_type VARCHAR(20) NOT NULL,
    study_mode VARCHAR(20) NOT NULL,
    exam_subjects VARCHAR(500) NOT NULL,
    reference_books VARCHAR(2000),
    tuition VARCHAR(100),
    duration VARCHAR(30),
    campus VARCHAR(60),
    source_name VARCHAR(120) NOT NULL,
    source_url VARCHAR(500),
    data_note VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_program_school FOREIGN KEY (school_id) REFERENCES school (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS admission_stat (
    id BIGINT NOT NULL AUTO_INCREMENT,
    program_id BIGINT NOT NULL,
    stat_year INT NOT NULL,
    enrollment_count INT,
    recommended_exempt_count INT,
    reexam_line INT,
    admission_min_score INT,
    admission_avg_score DECIMAL(5, 1),
    application_admit_ratio DECIMAL(6, 2),
    source_name VARCHAR(120) NOT NULL,
    source_url VARCHAR(500),
    note VARCHAR(500),
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_admission_stat_program_year UNIQUE (program_id, stat_year),
    CONSTRAINT fk_admission_stat_program FOREIGN KEY (program_id) REFERENCES school_program (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS program_favorite (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    program_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_program_favorite_user_program UNIQUE (user_id, program_id),
    CONSTRAINT fk_program_favorite_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_program_favorite_program FOREIGN KEY (program_id) REFERENCES school_program (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS user_notification (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type VARCHAR(30) NOT NULL,
    title VARCHAR(150) NOT NULL,
    content VARCHAR(500) NOT NULL,
    related_program_id BIGINT,
    is_read TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_user_notification_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS program_change_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    program_id BIGINT NOT NULL,
    change_type VARCHAR(30) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    old_value VARCHAR(1000),
    new_value VARCHAR(1000),
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_program_change_log_program FOREIGN KEY (program_id) REFERENCES school_program (id) ON DELETE CASCADE
);
