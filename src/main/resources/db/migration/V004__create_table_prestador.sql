-- -----------------------------------------------------
-- table `auto4doc`.`prestador_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`prestador_tab` (
  `cpf_cnpj` varchar(14) not null,
  `nome` varchar(120) null,
  primary key (`cpf_cnpj`))
engine = innodb;