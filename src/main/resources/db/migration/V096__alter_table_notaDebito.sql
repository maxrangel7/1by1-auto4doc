ALTER TABLE `auto4doc`.`nota_debito_tab`
ADD COLUMN data_upload datetime null AFTER `dh_emissao`,
ADD COLUMN data_vencimento date null AFTER `data_upload`,
ADD COLUMN status varchar(20) null AFTER `ind_aprovador`,
ADD COLUMN caminho_pdf varchar(255) null default null AFTER `status`,
ADD COLUMN upload_id varchar(36) null AFTER `caminho_pdf`,
ADD COLUMN codigo_mensagem varchar(3) null AFTER `upload_id`,
ADD COLUMN ind_baixado varchar(1) null default 'N' AFTER `codigo_mensagem`,
ADD COLUMN ind_integrado varchar(1) null default 'N' AFTER `ind_baixado`,
ADD COLUMN protocolo_recepcao varchar(30) null AFTER `ind_integrado`;

ALTER TABLE `auto4doc`.`nota_debito_tab`
ADD CONSTRAINT `nota_debito_fornecedor_fk`
  FOREIGN KEY (`fornecedor`)
  REFERENCES `auto4doc`.`agente_tab` (`codigo`)
  ON DELETE NO ACTION
  ON UPDATE NO ACTION;

ALTER TABLE `auto4doc`.`agente_tab`
ADD COLUMN ind_fornecedor VARCHAR(1) NULL DEFAULT 'N' AFTER `ind_arrecadador`;

ALTER TABLE `auto4doc`.`guias_tab`
ADD COLUMN imposto_info varchar(255) null AFTER `data_upload`;