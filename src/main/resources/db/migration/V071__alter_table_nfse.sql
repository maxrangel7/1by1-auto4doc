-- -----------------------------------------------------
-- table `auto4doc`.`nfse_tab`
-- -----------------------------------------------------
ALTER TABLE `auto4doc`.`nfse_tab`
ADD COLUMN `ind_possui_cce` VARCHAR(1) NOT NULL DEFAULT 'N' AFTER `protocolo_recepcao`;
