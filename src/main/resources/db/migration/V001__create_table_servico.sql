-- -----------------------------------------------------
-- table `auto4doc`.`servico_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`servico_tab` (
  `codigo` varchar(15) not null,
  `descricao` varchar(240) null,
  primary key (`codigo`))
engine = innodb;