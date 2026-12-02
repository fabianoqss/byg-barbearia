INSERT INTO barber (name, email, phone, cpf, birth_date, password) VALUES
    ('Rafael Moreira', 'rafael.moreira@example.com', '11900000001', '52998224725', DATE '1988-03-14', '{bcrypt}$2a$10$yC.jHL5FrBOYMU3CNwCKl..NxUYy4Nx5GjN2EpQ4OSSw0b061T.4K'),
    ('Lucas Andrade', 'lucas.andrade@example.com', '11900000002', '11144477735', DATE '1992-07-22', '{bcrypt}$2a$10$yC.jHL5FrBOYMU3CNwCKl..NxUYy4Nx5GjN2EpQ4OSSw0b061T.4K'),
    ('Diego Carvalho', 'diego.carvalho@example.com', '11900000003', '39053344705', DATE '1995-11-05', '{bcrypt}$2a$10$yC.jHL5FrBOYMU3CNwCKl..NxUYy4Nx5GjN2EpQ4OSSw0b061T.4K')
ON CONFLICT DO NOTHING;
