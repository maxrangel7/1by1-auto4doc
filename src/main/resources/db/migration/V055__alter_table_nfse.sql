ALTER TABLE `auto4doc`.`nfse_tab`
ADD COLUMN `ind_baixado` VARCHAR(1) NULL DEFAULT 'N' AFTER `dh_ultima_alteracao_prestador`,
ADD COLUMN `ind_integrado` VARCHAR(1) NULL DEFAULT 'N' AFTER `ind_baixado`;