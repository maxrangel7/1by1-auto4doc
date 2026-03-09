-- -----------------------------------------------------
-- table `auto4doc`.`nfse_tab`
-- -----------------------------------------------------
ALTER TABLE `auto4doc`.`nfse_tab`
<<<<<<< HEAD
DROP COLUMN `vlr_ibs`,
DROP COLUMN `vlr_cbs`;
=======
ADD COLUMN `vlr_pcc` DOUBLE NULL DEFAULT '0' AFTER `vlr_ibs`;
>>>>>>> hml
