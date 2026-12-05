alter table pedido_compra_item add column ativo boolean not null default true;
alter table fornecedor add constraint fornecedor_status_valido check (status in ('ATIVO','INATIVO'));
alter table ingrediente add constraint ingrediente_status_valido check (status in ('ATIVO','INATIVO'));
