ALTER TABLE `auto4doc`.`upload_tab`
ADD COLUMN `msg_cod` VARCHAR(3) NULL AFTER `observacao`,
ADD INDEX `upload_mensagem_fk_idx` (`msg_cod` ASC) VISIBLE;
;
ALTER TABLE `auto4doc`.`upload_tab`
ADD CONSTRAINT `upload_mensagem_fk`
  FOREIGN KEY (`msg_cod`)
  REFERENCES `auto4doc`.`mensagem_tab` (`codigo`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;
