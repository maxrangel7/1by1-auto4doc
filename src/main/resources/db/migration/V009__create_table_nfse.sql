-- -----------------------------------------------------
-- table `auto4doc`.`nfse_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`nfse_tab` (
  `id` int not null auto_increment,
  `tomador` varchar(14) null,
  `prestador` varchar(14) null,
  `numero` varchar(10) null,
  `serie` varchar(5) null,
  `dh_emissao` datetime null,
  `dh_recepcao` datetime null,
  `vlr_deducao` double null default 0.00,
  `vlr_servico` double null default 0.00,
  `vlr_nota` double null default 0.00,
  `descricao` varchar(255) null,
  `forma_pagamento` varchar(25) null,
  `codigo_servico` varchar(15) null,
  `ind_cancelada` varchar(1) null,
  `iss_retido` varchar(1) null,
  `aliq_iss` double null,
  `vlr_iss` double null default 0.00,
  `vlr_pis` double null default 0.00,
  `vlr_cofins` double null default 0.00,
  `vlr_csll` double null default 0.00,
  `vlr_irrf` double null default 0.00,
  `vlr_inss` double null default 0.00,
  `rps_serie` varchar(5) null,
  `rps_numero` varchar(10) null,
  `codigo_verificacao` varchar(45) null,
  `caminho_pdf` varchar(45) null,
  primary key (`id`),
  constraint `nfse_est_fk`
    foreign key (`tomador`)
    references `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `nfse_pres_fk`
    foreign key (`prestador`)
    references `auto4doc`.`prestador_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `nfse_servico_fk`
    foreign key (`codigo_servico`)
    references `auto4doc`.`servico_tab` (`codigo`)
    on delete no action
    on update no action)
engine = innodb;

create index `nfse_est_fk_idx` on `auto4doc`.`nfse_tab` (`tomador` asc) invisible;

create index `nfse_dh_emissao_idx` on `auto4doc`.`nfse_tab` (`tomador` asc, `dh_emissao` asc) invisible;

create unique index `nfse_chave_funcional_uk` on `auto4doc`.`nfse_tab` (`prestador` asc, `numero` asc, `serie` asc, `dh_emissao` asc) visible;

create index `nfse_servico_fk_idx` on `auto4doc`.`nfse_tab` (`codigo_servico` asc) visible;

create index `nfse_dh_recepcao` on `auto4doc`.`nfse_tab` (`tomador` asc, `dh_recepcao` asc) invisible;
