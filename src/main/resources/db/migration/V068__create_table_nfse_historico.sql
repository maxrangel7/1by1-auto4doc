-- -----------------------------------------------------
-- table `auto4doc`.`nfse_historico_tab`
-- -----------------------------------------------------
CREATE TABLE `auto4doc`.`nfse_historico_tab` (
  `id` INT NOT NULL,
  `nfse_id` INT NULL,
  `historico` VARCHAR(120) NULL,
  `executante_origem` VARCHAR(120) NULL,
  `dh_historico` DATETIME NULL,
  PRIMARY KEY (`id`),
  constraint `nfse_fk`
    foreign key (`nfse_id`)
    references `auto4doc`.`nfse_tab` (`id`)
    on delete no action
    on update no action)
engine = innodb;

create index `nfse_fk_idx` on `auto4doc`.`nfse_historico_tab` (`nfse_id` asc) invisible;
