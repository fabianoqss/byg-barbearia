INSERT INTO customer (name, email, phone, password) VALUES
    ('Ana Beatriz Lima', 'ana.lima@example.com', '11910000001', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Bruno Teixeira', 'bruno.teixeira@example.com', '11910000002', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Carlos Eduardo Rocha', 'carlos.rocha@example.com', '11910000003', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Daniela Freitas', 'daniela.freitas@example.com', '11910000004', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Eduardo Martins', 'eduardo.martins@example.com', '11910000005', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Felipe Santos', 'felipe.santos@example.com', '11910000006', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Gabriel Nunes', 'gabriel.nunes@example.com', '11910000007', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Henrique Barros', 'henrique.barros@example.com', '11910000008', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Igor Pacheco', 'igor.pacheco@example.com', '11910000009', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e'),
    ('Juliana Costa', 'juliana.costa@example.com', '11910000010', '{bcrypt}$2a$10$40yXqrvpxAe0L8tXPvmCGOip2tMS.HE9aSSlTR3I9/hK0yb2lCP0e')
ON CONFLICT DO NOTHING;
