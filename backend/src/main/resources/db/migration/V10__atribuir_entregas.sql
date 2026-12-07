alter table pedido add column entregador_id bigint references usuario(id);
create index pedido_fila_entrega_idx on pedido (entregador_id, created_at, id)
    where status in ('PRONTO', 'SAIU_ENTREGA');
