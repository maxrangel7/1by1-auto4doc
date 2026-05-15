-- -----------------------------------------------------
-- table `auto4doc`.`upload_tab`
-- -----------------------------------------------------
ALTER TABLE `auto4doc`.`upload_tab`
RENAME COLUMN `cnpj_prestador` TO `agente`,
ADD INDEX `upload_agente_fk_idx` (`agente` ASC) VISIBLE;

ALTER TABLE `auto4doc`.`upload_tab`
RENAME COLUMN `cnpj_tomador` TO `cliente`,
ADD INDEX `upload_cliente_fk_idx` (`cliente` ASC) VISIBLE;

ALTER TABLE `auto4doc`.`upload_tab`
ADD CONSTRAINT `upload_agente_fk`
  FOREIGN KEY (`agente`)
  REFERENCES `auto4doc`.`agente_tab` (`codigo`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;

ALTER TABLE `auto4doc`.`upload_tab`
ADD CONSTRAINT `upload_cliente_fk`
  FOREIGN KEY (`cliente`)
  REFERENCES `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;

ALTER TABLE `auto4doc`.`nfse_tab`
ADD CONSTRAINT `nfse_prestador_fk`
  FOREIGN KEY (`prestador`)
  REFERENCES `auto4doc`.`agente_tab` (`codigo`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;

ALTER TABLE `auto4doc`.`boleto_tab`
ADD CONSTRAINT `boleto_beneficiario_fk`
  FOREIGN KEY (`beneficiario`)
  REFERENCES `auto4doc`.`agente_tab` (`codigo`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;