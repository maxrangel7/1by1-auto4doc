-- -----------------------------------------------------
-- Table `AUTO4DOC`.`EMPRESA_TAB`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `AUTO4DOC`.`EMPRESA_TAB` (
  `CPF_CNPJ` VARCHAR(8) NOT NULL,
  `NOME` VARCHAR(120) NULL,
  PRIMARY KEY (`CPF_CNPJ`))
ENGINE = InnoDB;
