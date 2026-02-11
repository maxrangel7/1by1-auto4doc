-- -----------------------------------------------------
-- table `auto4doc`.`usuario_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`usuario_tab` (
  `id` int not null auto_increment,
  `email` varchar(45) null,
  `nome` varchar(60) null,
  `senha` varchar(60) null,
  `ativo` varchar(1) null,
  `notifica_email` varchar(1) null,
  `ind_deletado` varchar(1) null,
  `criado_por` int null,
  `criado_em` datetime null,
  `modificado_por` int null,
  `modificado_em` datetime null,
  primary key (`id`))
engine = innodb;

create unique index `usuario_email_uk` on `auto4doc`.`usuario_tab` (`email` asc) invisible;