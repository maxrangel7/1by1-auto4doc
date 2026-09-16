ALTER TABLE `auto4doc`.`fatura_tab`
DROP COLUMN vlr_bruto,
DROP COLUMN vlr_desconto,
ADD COLUMN vlr_bruto double null AFTER `vlr_total`,
ADD COLUMN vlr_desconto double null AFTER `vlr_bruto`,
ADD COLUMN ind_baixado varchar(1) null default 'N' AFTER `codigo_mensagem`,
ADD COLUMN ind_integrado varchar(1) null default 'N' AFTER `ind_baixado`;

ALTER TABLE `auto4doc`.`fatura_historico_tab`
DROP FOREIGN KEY fatura_historico_usuario_fk;

ALTER TABLE `auto4doc`.`fatura_historico_tab`
DROP COLUMN fornecedor_origem_id;