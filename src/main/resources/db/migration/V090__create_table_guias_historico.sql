-- -----------------------------------------------------
-- table `auto4doc`.`guias_historico_tab`
-- -----------------------------------------------------
CREATE TABLE `auto4doc`.`guias_historico_tab` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `guias_id` INT NULL,
  `historico` VARCHAR(120) NULL,
  `arrecadador_origem` VARCHAR(120) NULL,
  `dh_historico` DATETIME NULL,
  PRIMARY KEY (`id`),
  constraint `guia_fk`
    foreign key (`guias_id`)
    references `auto4doc`.`guias_tab` (`id`)
    on delete no action
    on update no action)
engine = innodb;

create index `guia_fk_idx` on `auto4doc`.`guias_historico_tab` (`guias_id` asc) invisible;
