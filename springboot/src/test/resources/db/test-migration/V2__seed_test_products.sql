INSERT INTO springboot.categories (id, name) VALUES
    (1, 'test category'),
    (2, 'another test category');

INSERT INTO springboot.products
    (id, title, price, description, image, rating_rate, rating_count, category_id)
VALUES
    (1, 'HSQL test product', 12.50, 'Seeded by Flyway', 'https://example.test/product-1.png', 4.5, 7, 1),
    (2, 'Second HSQL product', 25.00, 'Also seeded by Flyway', 'https://example.test/product-2.png', 5.0, 3, 2);

ALTER TABLE springboot.categories ALTER COLUMN id RESTART WITH 3;
ALTER TABLE springboot.products ALTER COLUMN id RESTART WITH 3;
