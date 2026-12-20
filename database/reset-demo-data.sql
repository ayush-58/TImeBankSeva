-- TimeBank Seva: Explicit Reset Demonstration Data Script
-- Run this script ONLY when you want to wipe all existing records and restore
-- the original demonstration dataset.
-- Note: Password for all demo accounts is: Seva@2026
-- (BCrypt hash below corresponds to "Seva@2026")

USE timebank_db;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE ratings;
TRUNCATE TABLE wallet_transactions;
TRUNCATE TABLE wallets;
TRUNCATE TABLE help_requests;
TRUNCATE TABLE member_skills;
TRUNCATE TABLE skills;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- Demo password: Seva@2026
INSERT INTO users (id, full_name, email, password_hash, role, area, bio, verified, phone) VALUES
(1, 'Meera Deshmukh', 'meera.senior@timebank.local', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'SENIOR', 'Indiranagar', 'Retired school principal who loves Marathi literature, classical music, and traditional recipes.', TRUE, '9845011111'),
(2, 'Raghavan Nair', 'raghavan.senior@timebank.local', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'SENIOR', 'Koramangala', 'Former civil engineer learning smartphone banking and eager to mentor young students in Malayalam and mathematics.', TRUE, '9845022222'),
(3, 'Aarav Kulkarni', 'aarav.student@timebank.local', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'STUDENT', 'Indiranagar', 'B.Tech Computer Science undergraduate passionate about digital literacy and community service.', TRUE, '9845033333'),
(4, 'Diya Menon', 'diya.student@timebank.local', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'STUDENT', 'Koramangala', 'Second-year undergraduate helping elders with video calls, UPI safety, and errands.', FALSE, '9845044444'),
(5, 'Ananya Sharma', 'coordinator@timebank.local', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'COORDINATOR', 'Indiranagar', 'TimeBank Seva neighbourhood coordinator overseeing trust, verification, and community credits.', TRUE, '9845055555');

INSERT INTO skills (id, name, category) VALUES
(1, 'Smartphone & WhatsApp Basics', 'DIGITAL_HELP'),
(2, 'UPI & Safe Digital Payments', 'DIGITAL_HELP'),
(3, 'Regional Language Mentoring', 'TUTORING'),
(4, 'Home-style Cooking & Recipes', 'TUTORING'),
(5, 'Pharmacy & Grocery Errands', 'ERRANDS'),
(6, 'Morning Walk & Reading Companion', 'COMPANIONSHIP');

INSERT INTO member_skills (user_id, skill_id, proficiency) VALUES
(1, 3, 'EXPERT'),
(1, 4, 'EXPERT'),
(2, 3, 'EXPERT'),
(3, 1, 'EXPERT'),
(3, 2, 'EXPERT'),
(3, 5, 'INTERMEDIATE'),
(4, 1, 'INTERMEDIATE'),
(4, 6, 'INTERMEDIATE');

INSERT INTO wallets (user_id, available_credits, held_credits) VALUES
(1, 6.00, 1.00),
(2, 5.00, 0.00),
(3, 4.50, 0.00),
(4, 2.00, 0.00),
(5, 25.00, 0.00);

INSERT INTO help_requests (id, requester_id, volunteer_id, title, description, category, area, scheduled_date, duration_hours, status, requester_confirmed, volunteer_confirmed) VALUES
(1, 1, NULL, 'Setting up UPI & checking bank passbook app', 'Need patient guidance to check transactions safely and spot scam messages.', 'DIGITAL_HELP', 'Indiranagar', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 1.00, 'OPEN', FALSE, FALSE),
(2, 2, 3, 'Organise family photo album onto Google Drive', 'Want to back up 200 old family photos and share them with grandchildren.', 'DIGITAL_HELP', 'Koramangala', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 1.50, 'ACCEPTED', FALSE, FALSE),
(3, 3, 1, 'Conversational Marathi & traditional Puran Poli recipe', 'Would love to learn everyday Marathi phrases and authentic festival cooking.', 'TUTORING', 'Indiranagar', DATE_SUB(CURDATE(), INTERVAL 3 DAY), 2.00, 'COMPLETED', TRUE, TRUE),
(4, 1, NULL, 'Evening pharmacy & fresh produce pickup', 'Looking for a verified volunteer near 12th Main to pick up monthly medicines.', 'ERRANDS', 'Indiranagar', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 1.00, 'OPEN', FALSE, FALSE),
(5, 2, NULL, 'Sunday afternoon park walk & newspaper reading', 'Enjoyable 1-hour stroll and discussion of current affairs.', 'COMPANIONSHIP', 'Koramangala', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 1.00, 'OPEN', FALSE, FALSE);

INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description) VALUES
(1, NULL, 'WELCOME_BONUS', 2.00, 2.00, 'Welcome time credits on joining TimeBank Seva'),
(1, NULL, 'EARN', 5.00, 7.00, 'Initial community seed credits'),
(1, 1, 'HOLD', -1.00, 6.00, 'Credits held for request: Setting up UPI & checking bank passbook app'),
(2, NULL, 'WELCOME_BONUS', 2.00, 2.00, 'Welcome time credits on joining TimeBank Seva'),
(2, NULL, 'EARN', 3.00, 5.00, 'Initial community seed credits'),
(3, NULL, 'WELCOME_BONUS', 2.00, 2.00, 'Welcome time credits on joining TimeBank Seva'),
(3, NULL, 'EARN', 2.50, 4.50, 'Earned from helping seniors in Indiranagar'),
(4, NULL, 'WELCOME_BONUS', 2.00, 2.00, 'Welcome time credits on joining TimeBank Seva'),
(5, NULL, 'POOL_GRANT', 25.00, 25.00, 'Community Time Pool reserve allocation');

INSERT INTO ratings (request_id, rater_id, ratee_id, score, comment) VALUES
(3, 3, 1, 5, 'Meera ji was so warm and patient—best Marathi lesson and Puran Poli tips ever!');
