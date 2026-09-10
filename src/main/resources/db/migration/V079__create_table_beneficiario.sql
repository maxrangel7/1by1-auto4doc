-- -----------------------------------------------------
-- table `rec4doc`.`beneficiario_tab`
-- -----------------------------------------------------
create table if not exists `rec4doc`.`beneficiario_tab` (
  `cpf_cnpj` varchar(14) not null,
  `nome` varchar(120) null,
  primary key (`cpf_cnpj`))
engine = innodb;