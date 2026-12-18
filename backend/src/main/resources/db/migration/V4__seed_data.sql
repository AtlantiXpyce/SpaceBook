CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO users (email, password_hash, role) VALUES
  ('admin@spacebook.dev', crypt('Admin1234!', gen_salt('bf', 10)), 'ROLE_ADMIN'),
  ('user@spacebook.dev',  crypt('User1234!',  gen_salt('bf', 10)), 'ROLE_USER');

INSERT INTO resources (name, type, capacity, hourly_rate) VALUES
  ('Sala Atlas',          'ROOM',      8,  25.00),
  ('Sala Bóveda',         'ROOM',      4,  15.00),
  ('Puesto flex',         'COWORKING', 1,   5.00),
  ('Pista de pádel 1',    'COURT',     4,  12.00),
  ('Pista de tenis',      'COURT',     4,  10.00);