-- 自习室可选封面图 URL（Android Glide 网络加载）
ALTER TABLE study_rooms
    ADD COLUMN cover_image_url VARCHAR(512) NULL AFTER description;

UPDATE study_rooms SET cover_image_url = 'https://picsum.photos/seed/studyroom1/800/400' WHERE id = 1;
UPDATE study_rooms SET cover_image_url = 'https://picsum.photos/seed/studyroom2/800/400' WHERE id = 2;
UPDATE study_rooms SET cover_image_url = 'https://picsum.photos/seed/studyroom3/800/400' WHERE id = 3;
UPDATE study_rooms SET cover_image_url = 'https://picsum.photos/seed/studyroom4/800/400' WHERE id = 4;
UPDATE study_rooms SET cover_image_url = 'https://picsum.photos/seed/studyroom5/800/400' WHERE id = 5;
