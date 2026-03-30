-- -----------------------------------------------------
-- table `auto4doc`.`boleto_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`boleto_tab` (
  `id` int not null auto_increment,
  `beneficiario` varchar(14) null,
  `pagador` varchar(14) null,
  `numero` varchar(20) null,
  `especie_documento` varchar(2) null,
  `especie_moeda` varchar(2) null,
  `data_documento` datetime null,
  `data_vencimento` datetime null,
  `vlr_documento` double null default 0.00,
  `vlr_cobrado` double null default 0.00,
  `vlr_desconto` double null default 0.00,
  `vlr_deducao` double null default 0.00,
  `vlr_multa` double null default 0.00,
  `vlr_acrescimo` double null default 0.00,
  `status` varchar(20) null,
  `codigo_barras` varchar(44) null,
  `aceite` varchar(1) null,
  `carteira` varchar(15) null,
  `caminho_pdf` varchar(255) null default null,
  `upload_id` varchar(36) null,
  `codigo_mensagem` varchar(3) null,
  primary key (`id`),
  constraint `boleto_pag_fk`
    foreign key (`pagador`)
    references `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `boleto_bene_fk`
    foreign key (`beneficiario`)
    references `auto4doc`.`beneficiario_tab` (`cpf_cnpj`)
    on delete no action
    on update no action)
engine = innodb;

create index `boleto_pag_fk_idx` on `auto4doc`.`boleto_tab` (`pagador` asc) invisible;

create index `boleto_data_documento_idx` on `auto4doc`.`boleto_tab` (`pagador` asc, `data_documento` asc) invisible;

create unique index `boleto_chave_funcional_uk` on `auto4doc`.`boleto_tab` (`beneficiario` asc, `numero` asc, `codigo_barras` asc, `data_documento` asc) visible;

create index `boleto_data_vencimento` on `auto4doc`.`boleto_tab` (`pagador` asc, `data_vencimento` asc) invisible;
