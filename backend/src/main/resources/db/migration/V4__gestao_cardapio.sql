alter table prato add column destaque boolean not null default false;
update prato set destaque=true where nome in ('Picanha na Brasa','Lagosta Grelhada');
alter table ficha_tecnica_item add column ativo boolean not null default true;
alter table prato add constraint prato_status_valido check (status in ('ATIVO','INATIVO','PAUSADO'));
alter table categoria add constraint categoria_status_valido check (status in ('ATIVO','INATIVO'));
