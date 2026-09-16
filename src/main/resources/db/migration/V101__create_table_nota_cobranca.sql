-- -----------------------------------------------------
-- table `auto4doc`.`nota_cobranca_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`nota_cobranca_tab` (
  `id` int not null auto_increment,
  `fornecedor` varchar(14) null,
  `cliente` varchar(14) null,
  `numero_nota` varchar(32) null,
  `data_emissao` date null,
  `data_vencimento` date null,
  `data_upload` datetime null,
  `vlr_total` double null default 0.00,
  `status` varchar(20) null,
  `caminho_pdf` varchar(255) null default null,
  `upload_id` varchar(36) null,
  `codigo_mensagem` varchar(3) null,
  `protocolo_recepcao` varchar(30) null,
  `pedido_cliente` varchar(64) null,
  `periodo_inicial` date null,
  `periodo_final` date null,
  `numero_contrato` varchar(32) null,
  primary key (`id`),
  constraint `nota_cobranca_cliente_fk`
    foreign key (`cliente`)
    references `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `nota_cobranca_fornecedor_fk`
    foreign key (`fornecedor`)
    references `auto4doc`.`agente_tab` (`codigo`)
    on delete no action
    on update no action
) engine = innodb;

create index `nota_cobranca_cliente_fk_idx` on `auto4doc`.`nota_cobranca_tab` (`cliente` asc) invisible;

create unique index `nota_cobranca_chave_funcional_uk` on `auto4doc`.`nota_cobranca_tab` (`fornecedor` asc, `numero_nota` asc) visible;

-- -----------------------------------------------------
-- table `auto4doc`.`nota_cobranca_item_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`nota_cobranca_item_tab` (
  `id` int not null auto_increment,
  `nota_id` int not null,
  `numero_item` int not null,
  `descricao` varchar(500) null,
  `quantidade` double null default 0.00,
  `vlr_unitario` double null default 0.00,
  `vlr_total` double null default 0.00,
  primary key (`id`),
  constraint `nota_cobranca_item_nota_fk`
    foreign key (`nota_id`)
    references `auto4doc`.`nota_cobranca_tab` (`id`)
    on delete no action
    on update no action
) engine = innodb;

create index `nota_cobranca_item_nota_fk_idx` on `auto4doc`.`nota_cobranca_item_tab` (`nota_id` asc) invisible;

create unique index `nota_cobranca_item_uk` on `auto4doc`.`nota_cobranca_item_tab` (`nota_id` asc, `numero_item` asc) visible;

-- -----------------------------------------------------
-- table `auto4doc`.`nota_cobranca_historico_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`nota_cobranca_historico_tab` (
  `id` int not null auto_increment,
  `nota_id` int null,
  `historico` varchar(120) null,
  `fornecedor_origem` varchar(120) null,
  `fornecedor_origem_id` int null,
  `dh_historico` datetime null,
  primary key (`id`),
  constraint `nota_cobranca_historico_nota_fk`
    foreign key (`nota_id`)
    references `auto4doc`.`nota_cobranca_tab` (`id`)
    on delete no action
    on update no action,
  constraint `nota_cobranca_historico_usuario_fk`
    foreign key (`fornecedor_origem_id`)
    references `auto4doc`.`usuario_tab` (`id`)
    on delete no action
    on update no action
) engine = innodb;

create index `nota_cobranca_historico_nota_fk_idx` on `auto4doc`.`nota_cobranca_historico_tab` (`nota_id` asc) invisible;

create index `nota_cobranca_historico_usuario_fk_idx` on `auto4doc`.`nota_cobranca_historico_tab` (`fornecedor_origem_id` asc) invisible;
