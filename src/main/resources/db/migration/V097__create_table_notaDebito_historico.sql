-- -----------------------------------------------------
-- table `auto4doc`.`nota_debito_historico_tab`
-- -----------------------------------------------------
ALTER TABLE nota_debito_item_tab
DROP FOREIGN KEY nd_item_nd_fk;

ALTER TABLE `auto4doc`.`nota_debito_tab`
CHANGE COLUMN `id` `id` int not null auto_increment;

ALTER TABLE `auto4doc`.`nota_debito_item_tab`
CHANGE COLUMN `nd_id` `nd_id` int not null;

ALTER TABLE `auto4doc`.`nota_debito_item_tab`
ADD CONSTRAINT `nd_item_nd_fk`
  FOREIGN KEY (`nd_id`)
  REFERENCES `auto4doc`.`nota_debito_tab` (`id`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;

CREATE TABLE `auto4doc`.`nota_debito_historico_tab` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `nota_id` INT NULL,
  `historico` VARCHAR(120) NULL,
  `fornecedor_origem` VARCHAR(120) NULL,
  `dh_historico` DATETIME NULL,
  PRIMARY KEY (`id`),
  constraint `nota_debito_fk`
    foreign key (`nota_id`)
    references `auto4doc`.`nota_debito_tab` (`id`)
    on delete no action
    on update no action)
engine = innodb;

create index `nota_debito_fk_idx` on `auto4doc`.`nota_debito_historico_tab` (`nota_id` asc) invisible;

