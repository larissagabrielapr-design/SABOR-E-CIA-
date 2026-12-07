alter table usuario drop constraint usuario_perfil_check;
alter table usuario add constraint usuario_perfil_check
    check (perfil in ('ADMIN','GERENTE','COZINHEIRO','CLIENTE','ENTREGADOR'));
