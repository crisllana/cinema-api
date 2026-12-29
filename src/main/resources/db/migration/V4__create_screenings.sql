-- Times are in the cinema time zone; end_time already includes the cleaning time
CREATE TABLE screenings (
    id         BIGINT         AUTO_INCREMENT PRIMARY KEY,
    movie_id   BIGINT         NOT NULL,
    room_id    BIGINT         NOT NULL,
    start_time DATETIME       NOT NULL,
    end_time   DATETIME       NOT NULL,
    price      DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_screenings_movie FOREIGN KEY (movie_id) REFERENCES movies (id),
    CONSTRAINT fk_screenings_room FOREIGN KEY (room_id) REFERENCES rooms (id),
    CONSTRAINT ck_screenings_times CHECK (end_time > start_time),
    CONSTRAINT ck_screenings_price CHECK (price > 0)
);

-- Overlap check: screenings of one room around a time window
CREATE INDEX idx_screenings_room_time ON screenings (room_id, start_time, end_time);
