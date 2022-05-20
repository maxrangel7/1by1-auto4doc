ALTER TABLE auto4doc.Notas
CHANGE COLUMN cnpj_cpf_tomador cnpjcpf_est VARCHAR(14) NULL,
CHANGE COLUMN cnpj_cpf_prestador cnpjcpf_prest VARCHAR(14) NULL AFTER cnpjcpf_est,
CHANGE COLUMN serie serie VARCHAR(3) NULL,
CHANGE COLUMN deducao deducao DOUBLE DEFAULT '0.00',
DROP COLUMN valor,
DROP COLUMN forma_pagamento,
ADD cnpjcpf_emp VARCHAR(8) NULL AFTER id_nota,
ADD iss_retido VARCHAR(1),
ADD aliq_iss DOUBLE DEFAULT '0.00',
ADD valor_iss DOUBLE DEFAULT '0.00',
ADD valor_pis DOUBLE DEFAULT '0.00',
ADD valor_cofins DOUBLE DEFAULT '0.00',
ADD valor_csll DOUBLE DEFAULT '0.00',
ADD valor_irrf DOUBLE DEFAULT '0.00',
ADD valor_inss DOUBLE DEFAULT '0.00',
ADD serie_rps VARCHAR(3) NULL,
ADD rps INT DEFAULT '0',
ADD nome_pdf VARCHAR(45) NULL,
CHANGE COLUMN codigo_verificacao codigo_verificacao VARCHAR(15) NULL AFTER rps,
ADD INDEX prestador_idx (cnpjcpf_emp ASC, cnpjcpf_prest ASC) INVISIBLE,
ADD INDEX estabelecimento_idx (cnpjcpf_emp ASC, cnpjcpf_est ASC) INVISIBLE,
ADD INDEX numero_nota_idx (cnpjcpf_est ASC, numero_nota ASC) INVISIBLE,
ADD INDEX dh_emissao_idx (cnpjcpf_est ASC, dh_emissao ASC) VISIBLE,
ADD UNIQUE INDEX chave_funcional_uk (cnpjcpf_prest ASC, numero_nota ASC, serie ASC, dh_emissao ASC) VISIBLE,
ADD INDEX servico_idx (codigo_servico ASC) VISIBLE,
ADD CONSTRAINT estabelecimento
    FOREIGN KEY (cnpjcpf_emp , cnpjcpf_est)
    REFERENCES auto4doc.Empresa_Estabelecimento (cnpjcpf_emp , cnpjcpf_est)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
ADD CONSTRAINT prestador
    FOREIGN KEY (cnpjcpf_emp , cnpjcpf_prest)
    REFERENCES auto4doc.empresa_prestador (cnpjcpf_emp , cnpjcpf_pres)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
ADD CONSTRAINT servico
    FOREIGN KEY (codigo_servico)
    REFERENCES auto4doc.servicos (codigo_servico)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION;
