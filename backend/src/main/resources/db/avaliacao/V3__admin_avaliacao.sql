-- Credencial pública exigida pela avaliação. Ative somente em banco descartável ou isolado.
create extension if not exists pgcrypto;
insert into usuario (nome, email, senha_hash, perfil)
values ('Administrador', 'admin@email.com', crypt('senha123', gen_salt('bf', 12)), 'ADMIN');
