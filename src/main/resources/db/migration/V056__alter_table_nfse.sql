ALTER TABLE `auto4doc`.`nfse_tab`
ADD COLUMN `ordem_servico_linha` VARCHAR(2) NULL AFTER `ordem_servico`,
CHANGE COLUMN `ordem_servico` `ordem_servico` VARCHAR(20) NULL DEFAULT NULL ;