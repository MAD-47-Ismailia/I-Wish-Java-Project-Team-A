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

-- 3. Wishes
CREATE TABLE Wishes (
    wish_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    item_id INT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',

    CONSTRAINT fk_wish_user
    FOREIGN KEY (user_id)
    REFERENCES Users(user_id),

    CONSTRAINT fk_wish_item
    FOREIGN KEY (item_id)
    REFERENCES Items(item_id)
);

-- 4. Friendships
CREATE TABLE Friendships (
    requester_id INT NOT NULL,
    receiver_id INT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (requester_id, receiver_id),

    FOREIGN KEY (requester_id)
    REFERENCES Users(user_id),

    FOREIGN KEY (receiver_id)
    REFERENCES Users(user_id),

    CHECK (requester_id <> receiver_id)
);

-- 5. Contributions
CREATE TABLE Contributions (
    contribution_id INT AUTO_INCREMENT PRIMARY KEY,
    contributor_id INT NOT NULL,
    wish_id INT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,

    CONSTRAINT fk_contribution_user
    FOREIGN KEY (contributor_id)
    REFERENCES Users(user_id),

    CONSTRAINT fk_contribution_wish
    FOREIGN KEY (wish_id)
    REFERENCES Wishes(wish_id)
    ON DELETE CASCADE,

    CONSTRAINT chk_contribution_amount
    CHECK (amount > 0)
);


-- 6. Gift Deliveries
CREATE TABLE Gift_Deliveries (
    delivery_id INT AUTO_INCREMENT PRIMARY KEY,
    delivered_by INT NOT NULL,
    wish_id INT NOT NULL UNIQUE,
    message TEXT,
    video_path VARCHAR(500),

    FOREIGN KEY (delivered_by)
    REFERENCES Users(user_id),

    FOREIGN KEY (wish_id)
    REFERENCES Wishes(wish_id)
    ON DELETE CASCADE
);

-- 7. Notifications
-- wish_id is NULL for notifications that are not about a wish (e.g. a friend request).
CREATE TABLE Notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    wish_id INT NULL,
    type VARCHAR(50) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id)
    REFERENCES Users(user_id),

    FOREIGN KEY (wish_id)
    REFERENCES Wishes(wish_id)
    ON DELETE CASCADE
);

-- 8. Conversations
CREATE TABLE Conversations (
    conversation_id INT AUTO_INCREMENT PRIMARY KEY,
    wish_id INT UNIQUE,
    type VARCHAR(20) NOT NULL,
    title VARCHAR(150),

    FOREIGN KEY (wish_id)
    REFERENCES Wishes(wish_id)
    ON DELETE CASCADE,

    CHECK (
        (type = 'GIFT' AND wish_id IS NOT NULL)
        OR
        (type = 'DIRECT' AND wish_id IS NULL)
    )
);
-- 9. Conversation Participants
CREATE TABLE Conversation_Participants (
    conversation_id INT NOT NULL,
    user_id INT NOT NULL,

    PRIMARY KEY (conversation_id, user_id),

    FOREIGN KEY (conversation_id)
    REFERENCES Conversations(conversation_id)
    ON DELETE CASCADE,

    FOREIGN KEY (user_id)
    REFERENCES Users(user_id)
);

-- 10. Messages
CREATE TABLE Messages (
    message_id INT AUTO_INCREMENT PRIMARY KEY,
    conversation_id INT NOT NULL,
    sender_id INT NOT NULL,
    content TEXT NOT NULL,
    sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (conversation_id)
    REFERENCES Conversations(conversation_id)
    ON DELETE CASCADE,

    FOREIGN KEY (sender_id)
    REFERENCES Users(user_id)
);
