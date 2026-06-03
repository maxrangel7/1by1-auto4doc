-- -----------------------------------------------------
-- table `auto4doc`.`fatura_historico_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`fatura_historico_tab` (
  `id` int not null auto_increment,
  `fatura_id` int null,
  `historico` varchar(120) null,
  `fornecedor_origem` varchar(120) null,
  `dh_historico` datetime null,
  primary key (`id`),
  constraint `fatura_fk`
    foreign key (`fatura_id`)
    references `auto4doc`.`fatura_tab` (`id`)
    on delete no action
    on update no action
) engine = innodb;

create index `fatura_fk_idx` on `auto4doc`.`fatura_historico_tab` (`fatura_id` asc) invisible;
