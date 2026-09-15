-- -----------------------------------------------------
-- table `rec4doc`.`upload_tab`
-- -----------------------------------------------------
ALTER TABLE `rec4doc`.`upload_tab`
ADD COLUMN `cnpj_beneficiario` VARCHAR(14) NULL AFTER `cnpj_prestador`,
ADD INDEX `upload_beneficiario_fk_idx` (`cnpj_beneficiario` ASC) VISIBLE;

ALTER TABLE `rec4doc`.`upload_tab`
ADD CONSTRAINT `upload_beneficiario_fk`
  FOREIGN KEY (`cnpj_beneficiario`)
  REFERENCES `rec4doc`.`beneficiario_tab` (`cpf_cnpj`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;