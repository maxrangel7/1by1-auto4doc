-- -----------------------------------------------------
-- table `auto4doc`.`usu_emp_est_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`usu_emp_est_tab` (
  `id` int not null auto_increment,
  `usu_id` int not null,
  `emp_id` varchar(8) not null,
  `est_id` varchar(14) null,
  primary key (`id`),
  constraint `usu_emp_est_usu_fk`
    foreign key (`usu_id`)
    references `auto4doc`.`usuario_tab` (`id`)
    on delete no action
    on update no action,
  constraint `usu_emp_est_emp_fk`
    foreign key (`emp_id`)
    references `auto4doc`.`empresa_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `usu_emp_est_est_fk`
    foreign key (`est_id`)
    references `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    on delete no action
    on update no action)
engine = innodb;

create unique index `usu_emp_est_uk` on `auto4doc`.`usu_emp_est_tab` (`usu_id` asc, `emp_id` asc, `est_id` asc) invisible;