-- -----------------------------------------------------
-- Table `AUTO4DOC`.`PRESTADOR_TAB`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `AUTO4DOC`.`PRESTADOR_TAB` (
  `CPF_CNPJ` VARCHAR(14) NOT NULL,
  `NOME` VARCHAR(120) NULL,
  PRIMARY KEY (`CPF_CNPJ`))
ENGINE = InnoDB;