CREATE TABLE rooms (
    id            BIGINT      AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(50) NOT NULL,
    seat_rows     INT         NOT NULL,
    seats_per_row INT         NOT NULL,
    CONSTRAINT uk_rooms_name UNIQUE (name),
    CONSTRAINT ck_rooms_size CHECK (seat_rows > 0 AND seats_per_row > 0)
);
