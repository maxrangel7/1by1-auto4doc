-- -----------------------------------------------------
-- table `auto4doc`.`empresa_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`empresa_tab` (
  `cpf_cnpj` varchar(8) not null,
  `nome` varchar(120) null,
  primary key (`cpf_cnpj`))
engine = innodb;
