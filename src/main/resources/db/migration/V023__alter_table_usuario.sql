ALTER TABLE `auto4doc`.`usuario_tab`
ADD COLUMN `perfil` INT NULL DEFAULT NULL AFTER `senha`,
CHANGE COLUMN `email` `email` VARCHAR(60) NULL DEFAULT NULL ,
CHANGE COLUMN `notifica_email` `notifica` TINYINT NULL DEFAULT '0' ,
CHANGE COLUMN `ind_deletado` `deletado` TINYINT NULL DEFAULT '0' ;