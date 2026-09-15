ALTER TABLE `rec4doc`.`nfse_tab`
ADD INDEX `nfse_cod_municipio_fk_idx` (`cod_municipio` ASC) VISIBLE;
;
ALTER TABLE `rec4doc`.`nfse_tab`
ADD CONSTRAINT `nfse_cod_municipio_fk`
  FOREIGN KEY (`cod_municipio`)
  REFERENCES `rec4doc`.`municipio_tab` (`codigo`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;