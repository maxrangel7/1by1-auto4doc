-- -----------------------------------------------------
-- table `auto4doc`.`guias_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`guias_tab` (
  `id` int not null auto_increment,
  `arrecadador` varchar(14) null,
  `contribuinte` varchar(14) null,
  `numero_guia` varchar(20) null,
  `data_documento` date null,
  `data_vencimento` date null,
  `data_upload` datetime null,
  `vlr_documento` double null default 0.00,
  `vlr_receita` double null default 0.00,
  `vlr_juros` double null default 0.00,
  `vlr_multa` double null default 0.00,
  `vlr_acrescimo` double null default 0.00,
  `status` varchar(20) null,
  `codigo_numerico` varchar(48) null default null,
  `caminho_pdf` varchar(255) null default null,
  `upload_id` varchar(36) null,
  `codigo_mensagem` varchar(3) null,
  `ind_baixado` varchar(1) null default 'N',
  `ind_integrado` varchar(1) null default 'N',
  `protocolo_recepcao` varchar(30) null,
  primary key (`id`),
  constraint `guia_contribuinte_fk`
    foreign key (`contribuinte`)
    references `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `guia_arrecadador_fk`
    foreign key (`arrecadador`)
    references `auto4doc`.`agente_tab` (`codigo`)
    on delete no action
    on update no action)
engine = innodb;

create index `guia_contribuinte_fk_idx` on `auto4doc`.`guias_tab` (`contribuinte` asc) invisible;

create unique index `guia_chave_funcional_uk` on `auto4doc`.`guias_tab` (`arrecadador` asc, `numero_guia` asc, `codigo_numerico` asc) visible;

create index `guia_data_vencimento` on `auto4doc`.`guias_tab` (`contribuinte` asc, `data_vencimento` asc) invisible;
