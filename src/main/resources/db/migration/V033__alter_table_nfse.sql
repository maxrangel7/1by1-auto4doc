ALTER TABLE `rec4doc`.`nfse_tab`
ADD COLUMN `observacao` VARCHAR(255) NULL AFTER `status`;

ALTER TABLE `rec4doc`.`nfse_tab`
ADD COLUMN `cod_municipio` VARCHAR(7) NULL AFTER `upload_id`;