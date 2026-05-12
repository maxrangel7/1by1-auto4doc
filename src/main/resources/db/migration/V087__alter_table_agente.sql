-- -----------------------------------------------------
-- table `auto4doc`.`prestador_tab`
-- -----------------------------------------------------
ALTER TABLE upload_tab
DROP FOREIGN KEY upload_beneficiario_fk;

ALTER TABLE upload_tab
DROP FOREIGN KEY upload_prestador_fk;

ALTER TABLE upload_tab
DROP FOREIGN KEY upload_tomador_fk;

ALTER TABLE boleto_tab
DROP FOREIGN KEY boleto_bene_fk;

ALTER TABLE nfse_tab
DROP FOREIGN KEY nfse_pres_fk;

ALTER TABLE upload_tab
DROP INDEX upload_prestador_fk_idx;

ALTER TABLE upload_tab
DROP INDEX upload_beneficiario_fk_idx;

ALTER TABLE upload_tab
DROP INDEX upload_tomador_fk_idx;

ALTER TABLE upload_tab
DROP COLUMN cnpj_beneficiario;

ALTER TABLE prestador_tab
RENAME TO agente_tab;

ALTER TABLE agente_tab
RENAME COLUMN `cpf_cnpj` TO `codigo`;

ALTER TABLE agente_tab
ADD COLUMN ind_prestador CHAR(1) DEFAULT 'N' AFTER `nome`,
ADD COLUMN ind_beneficiario CHAR(1) DEFAULT 'N' AFTER `ind_prestador`,
ADD COLUMN ind_arrecadador CHAR(1) DEFAULT 'N' AFTER `ind_beneficiario`;

UPDATE agente_tab
SET ind_prestador = 'S';

DROP TABLE IF EXISTS beneficiario_tab;