ALTER TABLE `auto4doc`.`nfse_tab`
ADD COLUMN `dh_ultima_alteracao_prestador` DATETIME NULL AFTER `dh_previsao_pagamento`,
CHANGE COLUMN `serie` `serie` VARCHAR(10) NULL DEFAULT NULL ;