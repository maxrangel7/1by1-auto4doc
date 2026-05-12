ALTER TABLE `auto4doc`.`agente_tab`
CHANGE COLUMN `ind_prestador` `ind_prestador` VARCHAR(1) NULL DEFAULT 'N',
CHANGE COLUMN `ind_beneficiario` `ind_beneficiario` VARCHAR(1) NULL DEFAULT 'N',
CHANGE COLUMN `ind_arrecadador` `ind_arrecadador` VARCHAR(1) NULL DEFAULT 'N';