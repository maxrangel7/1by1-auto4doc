-- -----------------------------------------------------
-- table `auto4doc`.`estab_pres_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`estab_pres_tab` (
  `est_id` varchar(14) not null,
  `pres_id` varchar(14) not null,
  primary key (`est_id`, `pres_id`),
  constraint `estab_pres_est_fk`
    foreign key (`est_id`)
    references `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    on delete no action
    on update no action,
  constraint `estab_pres_pres_fk`
    foreign key (`pres_id`)
    references `auto4doc`.`prestador_tab` (`cpf_cnpj`)
    on delete no action
    on update no action)
engine = innodb;

create index `estab_pres_pres_fk_idx` on `auto4doc`.`estab_pres_tab` (`pres_id` asc) invisible;
