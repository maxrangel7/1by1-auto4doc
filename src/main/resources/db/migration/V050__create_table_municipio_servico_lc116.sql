-- -----------------------------------------------------
-- Table `auto4doc`.`municipio_service_lc116_tab`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `auto4doc`.`municipio_service_lc116_tab`;

CREATE TABLE IF NOT EXISTS `auto4doc`.`municipio_servico_lc116_tab` (
  `municipio_codigo` VARCHAR(7) NOT NULL,
  `servico_codigo` VARCHAR(15) NOT NULL,
  `servico_lc116_codigo` VARCHAR(15) NOT NULL,
  PRIMARY KEY (`municipio_codigo`, `servico_codigo`),
  CONSTRAINT `municipio_servico_lc116_mun_fk`
    FOREIGN KEY (`municipio_codigo`)
    REFERENCES `auto4doc`.`municipio_tab` (`codigo`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB;