-- -----------------------------------------------------
-- table `auto4doc`.`upload_tab`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`upload_tab` (
  `id` varchar(36) not null,
  `nome_arquivo` varchar(255) null,
  `data_envio` datetime null,
  `situacao` varchar(50) null,
  `razao_social` varchar(255) null,
  `numero_nota` varchar(100) null,
  `serie_nota` varchar(255) null,
  `data_emissao` datetime null,
  `observacao` varchar(255) null,
  `protocolo` varchar(50) null,
  `usuario_id` int null,
  primary key (`id`),
  CONSTRAINT `upload_usuario_fk`
      FOREIGN KEY (`usuario_id`)
      REFERENCES `auto4doc`.`usuario_tab` (`id`)
      ON DELETE NO ACTION
      ON UPDATE NO ACTION
  )
engine = innodb;