ALTER TABLE `auto4doc`.`fatura_tab`
CHANGE COLUMN `vlr_bruto` `vlr_bruto` double null default 0.00,
CHANGE COLUMN `vlr_desconto` `vlr_desconto` double null default 0.00;
