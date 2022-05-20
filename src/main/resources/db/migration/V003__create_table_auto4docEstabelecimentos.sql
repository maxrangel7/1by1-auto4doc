CREATE TABLE IF NOT EXISTS auto4doc.Estabelecimentos (
  cnpjcpf_est VARCHAR(14) NOT NULL,
  nome VARCHAR(45) NULL,
  PRIMARY KEY (cnpjcpf_est))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8
