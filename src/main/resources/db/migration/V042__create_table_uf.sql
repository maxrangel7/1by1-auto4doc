-- -----------------------------------------------------
-- Table `auto4doc`.`uf_tab`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `auto4doc`.`uf_tab` (
  `codigo_ibge` VARCHAR(2) NOT NULL,
  `nome` VARCHAR(25) NULL,
  `sigla` VARCHAR(2) NULL,
  PRIMARY KEY (`codigo_ibge`),
  UNIQUE INDEX `uf_tab_sigla_uk` (`sigla` ASC) VISIBLE);