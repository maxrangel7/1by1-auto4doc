ALTER TABLE `auto4doc`.`upload_tab`
ADD COLUMN `ind_editar` VARCHAR(1) NOT NULL DEFAULT 'N' AFTER `editable`,
ADD COLUMN `ind_excluir` VARCHAR(1) NOT NULL DEFAULT 'N' AFTER `ind_editar`,
CHANGE COLUMN `protocolo` `protocolo` VARCHAR(20) NULL ;