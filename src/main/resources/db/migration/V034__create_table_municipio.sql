-- -----------------------------------------------------
-- Table `rec4doc`.`municipio_tab`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `rec4doc`.`municipio_tab` (
  `codigo` VARCHAR(7) NOT NULL,
  `nome` VARCHAR(40) NOT NULL,
  PRIMARY KEY (`codigo`))
ENGINE = InnoDB;


-- -----------------------------------------------------
-- Table `rec4doc`.`emp_mun_tab`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `rec4doc`.`emp_mun_tab` (
  `cod_empresa` VARCHAR(8) NOT NULL,
  `cod_municipio` VARCHAR(7) NOT NULL,
  PRIMARY KEY (`cod_empresa`, `cod_municipio`),
  CONSTRAINT `emp_mun_tab_emp_fk`
    FOREIGN KEY (`cod_empresa`)
    REFERENCES `rec4doc`.`empresa_tab` (`cpf_cnpj`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
  CONSTRAINT `emp_mun_tab_mun_fk`
    FOREIGN KEY (`cod_municipio`)
    REFERENCES `rec4doc`.`municipio_tab` (`codigo`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB;

CREATE INDEX `emp_mun_tab_mun_fk_idx` ON `rec4doc`.`emp_mun_tab` (`cod_municipio` ASC) VISIBLE;
