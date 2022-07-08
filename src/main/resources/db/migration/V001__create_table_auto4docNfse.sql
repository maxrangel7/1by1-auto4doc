CREATE TABLE IF NOT EXISTS auto4doc.nfse_tab (
  id_nota INT NOT NULL AUTO_INCREMENT,
  prestador VARCHAR(14) NULL,
  tomador VARCHAR(14) NULL,
  numero_nota INT NULL,
  serie VARCHAR(5) NULL,
  vlr_nota DOUBLE NULL,
  deducao DOUBLE NULL,
  vlr_servico DOUBLE NULL,
  dh_emissao DATETIME NULL,
  forma_pagamento VARCHAR(25) NULL,
  descricao VARCHAR(255) NULL,
  codigo_servico VARCHAR(5) NULL,
  cancelada VARCHAR(1) NULL,
  codigo_verificacao VARCHAR(45) NULL,
  PRIMARY KEY (id_Nota))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8