CREATE DATABASE iwish_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE iwish_db;

-- 1. Users
CREATE TABLE Users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    birthdate DATE,
    bio TEXT,
    profile_picture VARCHAR(500)
);

-- 2. Items
-- created_by is NULL for catalog items added by the admin,
-- and holds the user id for a custom wish a user typed in.
CREATE TABLE Items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    created_by INT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    price DECIMAL(10,2) NOT NULL,
    image_path VARCHAR(500),
    product_url VARCHAR(1000),

    CONSTRAINT fk_item_user
    FOREIGN KEY (created_by)
    REFERENCES Users(user_id),

    CONSTRAINT chk_item_price
    CHECK (price >= 0)
);
