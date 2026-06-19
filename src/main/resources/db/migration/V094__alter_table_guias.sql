-- -----------------------------------------------------
-- table `auto4doc`.`guias_tab`
-- -----------------------------------------------------
ALTER TABLE `auto4doc`.`guias_tab`
ADD COLUMN `cadastro` varchar(20) null AFTER `numero_guia`,
ADD COLUMN `vlr_deducoes` double null default 0.00 AFTER `vlr_acrescimo`,
ADD COLUMN `vlr_cobrado` double null default 0.00 AFTER `vlr_deducoes`;