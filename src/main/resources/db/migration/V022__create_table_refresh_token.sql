-- -----------------------------------------------------
-- table `auto4doc`.`usuario_permissao_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`refresh_token` (
  `id` int not null auto_increment,
  `usuario_id` int not null,
  `token` varchar(255) not null,
  `expiry_date` timestamp not null,
  primary key (`id`),
  constraint `refresh_token_tab_usuario_fk`
    foreign key (`usuario_id`)
    references `auto4doc`.`usuario_tab` (`id`)
    on delete no action
    on update no action)
engine = innodb;

create index `refresh_token_tab_usuario_fk_idx` on `auto4doc`.`refresh_token` (`usuario_id` asc) invisible;