INSERT INTO category (name, slug, description, sort_order, enabled, created_at, updated_at)
SELECT '随笔', 'essay', '个人记录与日常思考', 0, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM category WHERE slug = 'essay');
