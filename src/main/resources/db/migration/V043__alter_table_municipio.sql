ALTER TABLE `auto4doc`.`municipio_tab`
ADD COLUMN `uf` VARCHAR(2) NOT NULL AFTER `nome`,
ADD COLUMN `textract_query` JSON NULL AFTER `uf`,
ADD INDEX `municipio_tab_uf_fk_idx` (`uf` ASC) VISIBLE;
;
ALTER TABLE `auto4doc`.`municipio_tab`
ADD CONSTRAINT `municipio_tab_uf_fk`
  FOREIGN KEY (`uf`)
  REFERENCES `auto4doc`.`uf_tab` (`codigo_ibge`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;
