-- -----------------------------------------------------
-- table `auto4doc`.`mensagem_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`mensagem_tab` (
  `codigo` varchar(3) not null,
  `descricao` varchar(120) null,
  primary key (`codigo`))
engine = innodb;