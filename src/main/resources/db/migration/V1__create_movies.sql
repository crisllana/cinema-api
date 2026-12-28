CREATE TABLE movies (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    title            VARCHAR(200) NOT NULL,
    synopsis         TEXT,
    genre            VARCHAR(50)  NOT NULL,
    duration_minutes INT          NOT NULL,
    age_rating       VARCHAR(10)  NOT NULL,
    poster_url       VARCHAR(500),
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_movies_title UNIQUE (title)
);
