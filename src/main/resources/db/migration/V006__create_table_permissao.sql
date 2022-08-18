-- -----------------------------------------------------
-- table `auto4doc`.`permissao_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`permissao_tab` (
  `id` int not null,
  `descricao` varchar(45) null,
  primary key (`id`))
engine = innodb;
