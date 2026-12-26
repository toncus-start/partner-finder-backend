-- ============================================================
-- data.sql - seed data for the partners table (idempotent).
-- ON CONFLICT DO NOTHING means re-running never duplicates rows.
-- Note the doubled quote in 'it''s raaj' - that is how a single
-- quote is escaped in SQL.
-- ============================================================

INSERT INTO partners (private_no, name, gender) VALUES
    (7800, 'Raj', 'Male'),
    (7801, 'Tamil', 'Male'),
    (7802, 'Afroja Akter', 'Female'),
    (7803, 'Sana', 'Female'),
    (7804, 'Kevin', 'Male'),
    (7805, 'g', 'Unknown'),
    (7806, 'Md Sarwar', 'Male'),
    (7807, 'Sam', 'Male'),
    (7808, 'meni', 'Male'),
    (7809, 'RAHUL', 'Male'),
    (7810, 'Roshni', 'Female'),
    (7811, 'Abhi', 'Male'),
    (7812, 'Omar Essam', 'Male'),
    (7813, 'Sachin', 'Male'),
    (7814, 'Ritik Singh Rajput', 'Male'),
    (7815, 'Ruhi', 'Male'),
    (7816, 'Krishna', 'Male'),
    (7817, 'Anil Jekhariya', 'Male'),
    (7818, 'Govind Sharma', 'Male'),
    (7819, 'Aniket', 'Male'),
    (7820, 'Tamanna Tithi', 'Female'),
    (7821, 'Arun', 'Male'),
    (7822, 'subho', 'Unknown'),
    (7823, 'Manish Dubey', 'Male'),
    (7824, 'Omor Taskin', 'Male'),
    (7826, 'Sonaly', 'Unknown'),
    (7828, 'hidjdhdkhskjhsjdj', 'Unknown'),
    (7830, 'Siddharth', 'Male'),
    (7831, 'Ashii', 'Unknown'),
    (7832, 'vineeth', 'Unknown'),
    (7833, 'Aaru', 'Unknown'),
    (7834, 'Khan roghani', 'Male'),
    (7835, 'Jevan Jevan', 'Unknown'),
    (7836, 'it''s raaj', 'Male'),
    (7837, 'Shakil Ahmed', 'Male'),
    (7838, 'Alok Ranjan', 'Male'),
    (7839, 'Mohit', 'Male'),
    (7840, 'shaktiman', 'Unknown'),
    (7841, 'Rohan', 'Male'),
    (7842, 'Good', 'Unknown'),
    (7843, 'rinku dip', 'Male'),
    (7844, 'riyad samy', 'Male'),
    (7845, 'Raiyan', 'Male'),
    (7846, '✨', 'Unknown'),
    (7847, 'Rup mondal', 'Male'),
    (7848, 'rohit', 'Male'),
    (7849, 'Aniket Pagi', 'Male'),
    (7850, 'siya', 'Female')
ON CONFLICT (private_no) DO NOTHING;

-- ---- Backfill demo age + interests for seed partners ----
-- Idempotent: COALESCE only fills NULLs, so re-running never overwrites
-- values that already exist in a live (Neon) database.

UPDATE partners SET age = COALESCE(age, 19), interests = COALESCE(interests, 'music, travel, photography') WHERE private_no = 7800;
UPDATE partners SET age = COALESCE(age, 26), interests = COALESCE(interests, 'sports, fitness') WHERE private_no = 7801;
UPDATE partners SET age = COALESCE(age, 33), interests = COALESCE(interests, 'reading, tech') WHERE private_no = 7802;
UPDATE partners SET age = COALESCE(age, 40), interests = COALESCE(interests, 'cooking, movies') WHERE private_no = 7803;
UPDATE partners SET age = COALESCE(age, 47), interests = COALESCE(interests, 'dancing, art') WHERE private_no = 7804;
UPDATE partners SET age = COALESCE(age, 24), interests = COALESCE(interests, 'gaming, music') WHERE private_no = 7805;
UPDATE partners SET age = COALESCE(age, 31), interests = COALESCE(interests, 'travel, food') WHERE private_no = 7806;
UPDATE partners SET age = COALESCE(age, 38), interests = COALESCE(interests, 'fitness, sports') WHERE private_no = 7807;
UPDATE partners SET age = COALESCE(age, 45), interests = COALESCE(interests, 'photography, art') WHERE private_no = 7808;
UPDATE partners SET age = COALESCE(age, 22), interests = COALESCE(interests, 'tech, gaming') WHERE private_no = 7809;
UPDATE partners SET age = COALESCE(age, 29), interests = COALESCE(interests, 'music, travel, photography') WHERE private_no = 7810;
UPDATE partners SET age = COALESCE(age, 36), interests = COALESCE(interests, 'sports, fitness') WHERE private_no = 7811;
UPDATE partners SET age = COALESCE(age, 43), interests = COALESCE(interests, 'reading, tech') WHERE private_no = 7812;
UPDATE partners SET age = COALESCE(age, 20), interests = COALESCE(interests, 'cooking, movies') WHERE private_no = 7813;
UPDATE partners SET age = COALESCE(age, 27), interests = COALESCE(interests, 'dancing, art') WHERE private_no = 7814;
UPDATE partners SET age = COALESCE(age, 34), interests = COALESCE(interests, 'gaming, music') WHERE private_no = 7815;
UPDATE partners SET age = COALESCE(age, 41), interests = COALESCE(interests, 'travel, food') WHERE private_no = 7816;
UPDATE partners SET age = COALESCE(age, 48), interests = COALESCE(interests, 'fitness, sports') WHERE private_no = 7817;
UPDATE partners SET age = COALESCE(age, 25), interests = COALESCE(interests, 'photography, art') WHERE private_no = 7818;
UPDATE partners SET age = COALESCE(age, 32), interests = COALESCE(interests, 'tech, gaming') WHERE private_no = 7819;
UPDATE partners SET age = COALESCE(age, 39), interests = COALESCE(interests, 'music, travel, photography') WHERE private_no = 7820;
UPDATE partners SET age = COALESCE(age, 46), interests = COALESCE(interests, 'sports, fitness') WHERE private_no = 7821;
UPDATE partners SET age = COALESCE(age, 23), interests = COALESCE(interests, 'reading, tech') WHERE private_no = 7822;
UPDATE partners SET age = COALESCE(age, 30), interests = COALESCE(interests, 'cooking, movies') WHERE private_no = 7823;
UPDATE partners SET age = COALESCE(age, 37), interests = COALESCE(interests, 'dancing, art') WHERE private_no = 7824;
UPDATE partners SET age = COALESCE(age, 21), interests = COALESCE(interests, 'gaming, music') WHERE private_no = 7826;
UPDATE partners SET age = COALESCE(age, 35), interests = COALESCE(interests, 'travel, food') WHERE private_no = 7828;
UPDATE partners SET age = COALESCE(age, 19), interests = COALESCE(interests, 'fitness, sports') WHERE private_no = 7830;
UPDATE partners SET age = COALESCE(age, 26), interests = COALESCE(interests, 'photography, art') WHERE private_no = 7831;
UPDATE partners SET age = COALESCE(age, 33), interests = COALESCE(interests, 'tech, gaming') WHERE private_no = 7832;
UPDATE partners SET age = COALESCE(age, 40), interests = COALESCE(interests, 'music, travel, photography') WHERE private_no = 7833;
UPDATE partners SET age = COALESCE(age, 47), interests = COALESCE(interests, 'sports, fitness') WHERE private_no = 7834;
UPDATE partners SET age = COALESCE(age, 24), interests = COALESCE(interests, 'reading, tech') WHERE private_no = 7835;
UPDATE partners SET age = COALESCE(age, 31), interests = COALESCE(interests, 'cooking, movies') WHERE private_no = 7836;
UPDATE partners SET age = COALESCE(age, 38), interests = COALESCE(interests, 'dancing, art') WHERE private_no = 7837;
UPDATE partners SET age = COALESCE(age, 45), interests = COALESCE(interests, 'gaming, music') WHERE private_no = 7838;
UPDATE partners SET age = COALESCE(age, 22), interests = COALESCE(interests, 'travel, food') WHERE private_no = 7839;
UPDATE partners SET age = COALESCE(age, 29), interests = COALESCE(interests, 'fitness, sports') WHERE private_no = 7840;
UPDATE partners SET age = COALESCE(age, 36), interests = COALESCE(interests, 'photography, art') WHERE private_no = 7841;
UPDATE partners SET age = COALESCE(age, 43), interests = COALESCE(interests, 'tech, gaming') WHERE private_no = 7842;
UPDATE partners SET age = COALESCE(age, 20), interests = COALESCE(interests, 'music, travel, photography') WHERE private_no = 7843;
UPDATE partners SET age = COALESCE(age, 27), interests = COALESCE(interests, 'sports, fitness') WHERE private_no = 7844;
UPDATE partners SET age = COALESCE(age, 34), interests = COALESCE(interests, 'reading, tech') WHERE private_no = 7845;
UPDATE partners SET age = COALESCE(age, 41), interests = COALESCE(interests, 'cooking, movies') WHERE private_no = 7846;
UPDATE partners SET age = COALESCE(age, 48), interests = COALESCE(interests, 'dancing, art') WHERE private_no = 7847;
UPDATE partners SET age = COALESCE(age, 25), interests = COALESCE(interests, 'gaming, music') WHERE private_no = 7848;
UPDATE partners SET age = COALESCE(age, 32), interests = COALESCE(interests, 'travel, food') WHERE private_no = 7849;
UPDATE partners SET age = COALESCE(age, 39), interests = COALESCE(interests, 'fitness, sports') WHERE private_no = 7850;
