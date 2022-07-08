ALTER TABLE auto4doc.nfse_tab
ADD iss_retido VARCHAR(1),
ADD aliq_iss DOUBLE DEFAULT '0.00',
ADD vlr_iss DOUBLE DEFAULT '0.00',
ADD vlr_pis DOUBLE DEFAULT '0.00',
ADD vlr_cofins DOUBLE DEFAULT '0.00',
ADD vlr_csll DOUBLE DEFAULT '0.00',
ADD vlr_irrf DOUBLE DEFAULT '0.00',
ADD vlr_inss DOUBLE DEFAULT '0.00',
ADD serie_rps VARCHAR(3) NULL,
ADD rps INT DEFAULT '0',
ADD nome_pdf VARCHAR(45) NULL,
CHANGE COLUMN codigo_verificacao codigo_verificacao VARCHAR(15) NULL AFTER rps,
ADD INDEX estabelecimento_idx (tomador ASC) INVISIBLE,
ADD INDEX numero_nota_idx (tomador ASC, numero_nota ASC) INVISIBLE,
ADD INDEX dh_emissao_idx (tomador ASC, dh_emissao ASC) VISIBLE,
ADD UNIQUE INDEX chave_funcional_uk (prestador ASC, numero_nota ASC, serie ASC, dh_emissao ASC) VISIBLE,
ADD INDEX servico_idx (codigo_servico ASC) VISIBLE,
ADD CONSTRAINT estabelecimento_fk
    FOREIGN KEY (tomador)
    REFERENCES auto4doc.estabelecimentos_tab (cnpjcpf_est)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
ADD CONSTRAINT prestador_fk
    FOREIGN KEY (prestador)
    REFERENCES auto4doc.prestadores_tab (cnpjcpf_prest)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
ADD CONSTRAINT servico_fk
    FOREIGN KEY (codigo_servico)
    REFERENCES auto4doc.servicos_tab (codigo_servico)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION;
