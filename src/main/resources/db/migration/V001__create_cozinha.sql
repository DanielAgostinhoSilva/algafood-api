-- O id é um UUID (v7, ordenado pelo tempo) gerado pela entidade de domínio, não
-- pelo banco, por isso não há auto_increment. Guardado em binary(16): metade do
-- espaço de char(36) e índice da PK mais leve. Para ler em consultas:
--   select BIN_TO_UUID(id) as id, nome from cozinha;
-- e para filtrar: where id = UUID_TO_BIN('<uuid>').
create table cozinha (
    id binary(16) not null,
    nome varchar(60) not null,

    primary key (id)
) engine=InnoDB default charset=utf8mb4;
