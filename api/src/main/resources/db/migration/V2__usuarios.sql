create table usuarios (
    login      varchar(50)  primary key,
    nome       varchar(100) not null,
    senha_hash varchar(100) not null,
    papel      varchar(20)  not null
);

-- Usuários de demonstração (senha: senha123)
insert into usuarios (login, nome, senha_hash, papel) values
    ('ana',   'Ana Souza',    '{bcrypt}$2a$10$d6Cwox.6gYwTtsqg/BCA5eQwn809zJSKfeL81SFjQgQ67EtrUi2l.', 'SOLICITANTE'),
    ('carla', 'Carla Lima',   '{bcrypt}$2a$10$d6Cwox.6gYwTtsqg/BCA5eQwn809zJSKfeL81SFjQgQ67EtrUi2l.', 'SOLICITANTE'),
    ('bruno', 'Bruno Rocha',  '{bcrypt}$2a$10$d6Cwox.6gYwTtsqg/BCA5eQwn809zJSKfeL81SFjQgQ67EtrUi2l.', 'TECNICO');

alter table chamados add constraint fk_chamados_solicitante foreign key (solicitante) references usuarios (login);
alter table comentarios add constraint fk_comentarios_autor foreign key (autor) references usuarios (login);
