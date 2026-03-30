-- -----------------------------------------------------
-- table `auto4doc`.`boleto_historico_tab`
-- -----------------------------------------------------
CREATE TABLE `auto4doc`.`boleto_historico_tab` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `boleto_id` INT NULL,
  `historico` VARCHAR(120) NULL,
  `beneficiario_origem` VARCHAR(120) NULL,
  `dh_historico` DATETIME NULL,
  PRIMARY KEY (`id`),
  constraint `boleto_fk`
    foreign key (`boleto_id`)
    references `auto4doc`.`boleto_tab` (`id`)
    on delete no action
    on update no action)
engine = innodb;

create index `boleto_fk_idx` on `auto4doc`.`boleto_historico_tab` (`boleto_id` asc) invisible;
