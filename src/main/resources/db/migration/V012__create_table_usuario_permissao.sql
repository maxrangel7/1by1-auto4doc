-- -----------------------------------------------------
-- table `auto4doc`.`usuario_permissao_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`usuario_permissao_tab` (
  `usuario_id` int not null,
  `permissao_id` int not null,
  primary key (`usuario_id`, `permissao_id`),
  constraint `usuario_permissao_tab_usuario_fk`
    foreign key (`usuario_id`)
    references `auto4doc`.`usuario_tab` (`id`)
    on delete no action
    on update no action,
  constraint `usuario_permissao_tab_permissao_fk`
    foreign key (`permissao_id`)
    references `auto4doc`.`permissao_tab` (`id`)
    on delete no action
    on update no action)
engine = innodb;

create index `usuario_permissao_tab_usuario_fk_idx` on `auto4doc`.`usuario_permissao_tab` (`usuario_id` asc) invisible;

create index `usuario_permissao_tab_permissao_fk_idx` on `auto4doc`.`usuario_permissao_tab` (`permissao_id` asc) visible;