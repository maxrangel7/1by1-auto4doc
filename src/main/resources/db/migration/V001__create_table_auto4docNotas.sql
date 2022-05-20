CREATE TABLE IF NOT EXISTS auto4doc.Notas (
  id_Nota INT NOT NULL AUTO_INCREMENT,
  cnpj_cpf_prestador VARCHAR(14) NULL,
  cnpj_cpf_tomador VARCHAR(14) NULL,
  numero_nota INT NULL,
  serie VARCHAR(5) NULL,
  valor DOUBLE NULL,
  deducao DOUBLE NULL,
  valor_servico DOUBLE NULL,
  dh_emissao DATETIME NULL,
  forma_pagamento VARCHAR(25) NULL,
  descricao VARCHAR(255) NULL,
  codigo_servico DOUBLE NULL,
  cancelada VARCHAR(1) NULL,
  codigo_verificacao VARCHAR(45) NULL,
  PRIMARY KEY (id_Nota))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8