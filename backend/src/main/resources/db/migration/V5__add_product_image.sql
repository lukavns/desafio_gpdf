ALTER TABLE products ADD COLUMN image_url VARCHAR(255);

UPDATE products SET image_url = '/products/cookie-chocolate.jpg' WHERE name = 'Cookie de chocolate';
UPDATE products SET image_url = '/products/cookie-red-velvet.jpg' WHERE name = 'Cookie red velvet';
UPDATE products SET image_url = '/products/brownie.jpg' WHERE name = 'Brownie tradicional';
UPDATE products SET image_url = '/products/cafe-coado.jpg' WHERE name = 'Café coado 300ml';
UPDATE products SET image_url = '/products/caixa-presente.jpg' WHERE name = 'Caixa presente';
UPDATE products SET image_url = '/products/cookie-pistache.jpg' WHERE name = 'Cookie de pistache';
UPDATE products SET image_url = '/products/torta-limao.jpg' WHERE name = 'Torta de limão';
