ALTER TABLE `auto4doc`.`nfse_tab`
ADD COLUMN `observacao` VARCHAR(255) NULL AFTER `status`;

ALTER TABLE `auto4doc`.`nfse_tab`
ADD COLUMN `prefeitura` VARCHAR(255) NULL AFTER `upload_id`;