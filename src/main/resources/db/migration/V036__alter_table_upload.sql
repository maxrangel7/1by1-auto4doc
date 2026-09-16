ALTER TABLE `auto4doc`.`upload_tab`
ADD COLUMN `cnpj_prestador` VARCHAR(14) NULL AFTER `nome_arquivo`,
ADD COLUMN `cnpj_tomador` VARCHAR(14) NULL AFTER `cnpj_prestador`,
ADD INDEX `upload_prestador_fk_idx` (`cnpj_prestador` ASC) VISIBLE,
ADD INDEX `upload_tomador_fk_idx` (`cnpj_tomador` ASC) VISIBLE;

ALTER TABLE `auto4doc`.`upload_tab`
ADD CONSTRAINT `upload_prestador_fk`
  FOREIGN KEY (`cnpj_prestador`)
  REFERENCES `auto4doc`.`prestador_tab` (`cpf_cnpj`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION,
ADD CONSTRAINT `upload_tomador_fk`
  FOREIGN KEY (cnpj_tomador)
  REFERENCES `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;