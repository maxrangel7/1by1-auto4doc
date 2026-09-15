ALTER TABLE `rec4doc`.`nfse_tab` DROP FOREIGN KEY `nfse_servico_fk`;
ALTER TABLE `rec4doc`.`nfse_tab` DROP INDEX `nfse_servico_fk_idx` ;
ALTER TABLE `rec4doc`.`nfse_tab` CHANGE COLUMN `status` `status` VARCHAR(12) NULL DEFAULT NULL ;