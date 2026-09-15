-- -----------------------------------------------------
-- table `rec4doc`.`nfse_tab`
-- -----------------------------------------------------
ALTER TABLE `rec4doc`.`nfse_tab`
ADD COLUMN `vlr_cbs` DOUBLE NULL DEFAULT '0' AFTER `vlr_inss`,
ADD COLUMN `vlr_ibs` DOUBLE NULL DEFAULT '0' AFTER `vlr_cbs`;