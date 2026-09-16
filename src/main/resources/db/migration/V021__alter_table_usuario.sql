ALTER TABLE `auto4doc`.`usuario_tab`
ADD COLUMN `externo` TINYINT NULL DEFAULT 0 AFTER `modificado_em`,
ADD COLUMN `empresa_usuario_externo` VARCHAR(120) NULL AFTER `externo`,
ADD COLUMN `termo_uso_aceito` TINYINT NULL DEFAULT 0 AFTER `empresa_usuario_externo`,
ADD COLUMN `dh_termo_uso_aceito` DATETIME NULL AFTER `termo_uso_aceito`;