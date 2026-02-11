-- -----------------------------------------------------
-- table `auto4doc`.`estabelecimento_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`estabelecimento_tab` (
  `cpf_cnpj` varchar(14) not null,
  `nome` varchar(120) null,
  `emp_id` varchar(8) null,
  primary key (`cpf_cnpj`),
  constraint `estabelecimento_emp_fk`
    foreign key (`emp_id`)
    references `auto4doc`.`empresa_tab` (`cpf_cnpj`)
    on delete no action
    on update no action)
engine = innodb;

create index `estabelecimento_emp_fk_idx` on `auto4doc`.`estabelecimento_tab` (`emp_id` asc) invisible;
