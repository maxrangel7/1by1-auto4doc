-- -----------------------------------------------------
-- table `auto4doc`.`fatura_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`fatura_tab` (
  `id` int not null auto_increment,
  `fornecedor` varchar(14) null,
  `cliente` varchar(14) null,
  `numero_fatura` varchar(32) null,
  `data_emissao` date null,
  `data_vencimento` date null,
  `data_upload` datetime null,
  `vlr_total` double null default 0.00,
  `status` varchar(20) null,
  `caminho_pdf` varchar(255) null default null,
  `upload_id` varchar(36) null,
  `codigo_mensagem` varchar(3) null,
  `protocolo_recepcao` varchar(30) null,
  primary key (`id`),
  constraint `fatura_cliente_fk`
    foreign key (`cliente`)
    references `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `fatura_fornecedor_fk`
    foreign key (`fornecedor`)
    references `auto4doc`.`agente_tab` (`codigo`)
    on delete no action
    on update no action
) engine = innodb;

create index `fatura_cliente_fk_idx` on `auto4doc`.`fatura_tab` (`cliente` asc) invisible;

create unique index `fatura_chave_funcional_uk` on `auto4doc`.`fatura_tab` (`fornecedor` asc, `numero_fatura` asc) visible;
