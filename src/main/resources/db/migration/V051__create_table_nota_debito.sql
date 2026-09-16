-- -----------------------------------------------------
-- Table `auto4doc`.`nota_debito_tab`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `auto4doc`.`nota_debito_item_tab`;
DROP TABLE IF EXISTS `auto4doc`.`nota_debito_tab`;

CREATE TABLE `auto4doc`.`nota_debito_tab` (
  `id` VARCHAR(36) NOT NULL,
  `estabelecimento` VARCHAR(14) NOT NULL,
  `fornecedor` VARCHAR(14) NOT NULL,
  `numero` VARCHAR(15) NOT NULL,
  `dh_emissao` DATETIME NOT NULL,
  `vlr_nd` DOUBLE NOT NULL,
  `ind_requisitante` VARCHAR(1) NULL,
  `ind_aprovador` VARCHAR(1) NULL,
  PRIMARY KEY (`id`),
  INDEX `nd_est_fk_idx` (`estabelecimento` ASC) INVISIBLE,
  CONSTRAINT nd_chave_funcional_uk UNIQUE (`estabelecimento`, `fornecedor`, `numero`),
  CONSTRAINT `nd_est_fk`
    FOREIGN KEY (`estabelecimento`)
    REFERENCES `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB;

CREATE TABLE `auto4doc`.`nota_debito_item_tab` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `nd_id` VARCHAR(36) NOT NULL,
  `item` INT NOT NULL,
  `site` VARCHAR(15) NULL,
  `dh_despesa` DATETIME NOT NULL,
  `descricao` VARCHAR(255) NOT NULL,
  `po` VARCHAR(15) NULL,
  `vlr_item` DOUBLE NOT NULL,
  PRIMARY KEY (`id`),
  INDEX `nd_item_nd_fk_idx` (`nd_id` ASC) INVISIBLE,
  CONSTRAINT nd_item_uk UNIQUE (`nd_id`, `item`),
  CONSTRAINT `nd_item_nd_fk`
    FOREIGN KEY (`nd_id`)
    REFERENCES `auto4doc`.`nota_debito_tab` (`id`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB;