-- -----------------------------------------------------
-- table `auto4doc`.`boleto_tab`
-- -----------------------------------------------------
ALTER TABLE `auto4doc`.`boleto_tab`
CHANGE COLUMN `codigo_barras` `codigo_barras` VARCHAR(48) NULL DEFAULT NULL,
CHANGE COLUMN `numero` `nosso_numero` VARCHAR(20) NULL DEFAULT NULL,
ADD COLUMN `numero_documento` VARCHAR(20) NULL AFTER `nosso_numero`,
CHANGE COLUMN `data_documento` `data_documento` date NULL,
CHANGE COLUMN `data_vencimento` `data_vencimento` date NULL,
ADD COLUMN `data_processamento` date NULL AFTER `data_vencimento`,
ADD COLUMN `ind_baixado` VARCHAR(1) NULL DEFAULT 'N' AFTER `codigo_mensagem`,
ADD COLUMN `ind_integrado` VARCHAR(1) NULL DEFAULT 'N' AFTER `ind_baixado`,
ADD COLUMN `protocolo_recepcao` VARCHAR(20) NULL AFTER `ind_integrado`;