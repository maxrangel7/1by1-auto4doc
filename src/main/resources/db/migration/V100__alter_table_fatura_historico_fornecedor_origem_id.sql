-- Identificador do usuario que registrou o historico (alem do nome em fornecedor_origem)
alter table `rec4doc`.`fatura_historico_tab`
  add column `fornecedor_origem_id` int null after `fornecedor_origem`,
  add constraint `fatura_historico_usuario_fk`
    foreign key (`fornecedor_origem_id`)
    references `rec4doc`.`usuario_tab` (`id`)
    on delete no action
    on update no action;

create index `fatura_historico_usuario_fk_idx`
  on `rec4doc`.`fatura_historico_tab` (`fornecedor_origem_id` asc) invisible;
