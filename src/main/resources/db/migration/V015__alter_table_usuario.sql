ALTER TABLE `auto4doc`.`usuario_tab`
CHANGE COLUMN `ativo` `ativo` TINYINT NULL DEFAULT 0 ,
CHANGE COLUMN `notifica_email` `notifica_email` TINYINT NULL DEFAULT 0 ,
CHANGE COLUMN `ind_deletado` `ind_deletado` TINYINT NULL DEFAULT 0 ;