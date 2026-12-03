-- admin / admin123, maria e joao / cliente123
INSERT INTO users (name, username, password, role) VALUES
    ('Administrador', 'admin', '$2a$10$fM9of9KGP9qBUwDhVsHp.eQ/vrFcDdY0e706kmF7mjhsHctDxI8Fe', 'ADMIN'),
    ('Maria Souza', 'maria', '$2a$10$gbWkFskYOq9/HQb/Owd/8e9ASmVKC1ygnn6wf15U8XlxU9jHYv092', 'CLIENT'),
    ('João Lima', 'joao', '$2a$10$gbWkFskYOq9/HQb/Owd/8e9ASmVKC1ygnn6wf15U8XlxU9jHYv092', 'CLIENT');

INSERT INTO products (name, description, price, stock, active, created_at) VALUES
    ('Cookie de chocolate', 'Massa amanteigada com gotas de chocolate meio amargo.', 8.50, 40, TRUE, NOW(6)),
    ('Cookie red velvet', 'Recheado com cream cheese.', 10.00, 25, TRUE, NOW(6)),
    ('Brownie tradicional', 'Casquinha crocante e miolo molhadinho.', 12.00, 18, TRUE, NOW(6)),
    ('Café coado 300ml', 'Grãos do sul de Minas, torra média.', 7.00, 60, TRUE, NOW(6)),
    ('Caixa presente', 'Seis cookies sortidos em caixa kraft.', 45.90, 8, TRUE, NOW(6)),
    ('Cookie de pistache', 'Edição limitada.', 14.00, 3, TRUE, NOW(6)),
    ('Torta de limão', 'Fora de linha por enquanto.', 22.00, 0, FALSE, NOW(6));
