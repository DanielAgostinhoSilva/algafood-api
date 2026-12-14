-- Transforma o nome_estado (texto) de cidade na tabela estado, referenciada por
-- cidade.estado_id. Os dados existentes são migrados: um estado por nome distinto.
create table estado
(
    id   binary(16)  not null,
    nome varchar(80) not null,

    primary key (id),
    constraint uk_estado_nome unique (nome)
) engine = InnoDB
  default charset = utf8mb4;

-- O id normalmente é um UUID v7 gerado pela entidade de domínio. Nesta carga em SQL
-- puro não há domínio, e o MySQL não tem função nativa de v7, então usa o UUID()
-- nativo (v1). É único e a aplicação o lê como qualquer UUID; a ordem no índice não
-- importa numa carga única de poucas linhas. Sem o swap_flag do UUID_TO_BIN: ele
-- reordenaria os bytes e o Hibernate leria um UUID diferente do gerado.
insert into estado (id, nome)
select uuid_to_bin(uuid()), t.nome_estado
from (select distinct nome_estado from cidade) t;

-- Começa nullable para receber o valor no update; só depois vira not null.
alter table cidade add column estado_id binary(16) null;

update cidade c
set c.estado_id = (select e.id from estado e where e.nome = c.nome_estado);

alter table cidade modify estado_id binary(16) not null;

alter table cidade
    add constraint fk_cidade_estado foreign key (estado_id) references estado (id);

alter table cidade drop column nome_estado;

alter table cidade change nome_cidade nome varchar(80) not null;
