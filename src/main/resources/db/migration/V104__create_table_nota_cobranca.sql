ALTER TABLE `auto4doc`.`nota_cobranca_tab`
ADD COLUMN ind_baixado varchar(1) null default 'N' AFTER `numero_contrato`,
ADD COLUMN ind_integrado varchar(1) null default 'N' AFTER `ind_baixado`;

ALTER TABLE `auto4doc`.`nota_cobranca_historico_tab`
DROP FOREIGN KEY nota_cobranca_historico_usuario_fk;

ALTER TABLE `auto4doc`.`nota_cobranca_historico_tab`
DROP COLUMN fornecedor_origem_id;