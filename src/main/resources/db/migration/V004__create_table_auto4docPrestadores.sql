CREATE TABLE IF NOT EXISTS auto4doc.prestadores_tab (
  cnpjcpf_prest VARCHAR(14) NOT NULL,
  nome VARCHAR(45) NULL,
  PRIMARY KEY (cnpjcpf_prest))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8