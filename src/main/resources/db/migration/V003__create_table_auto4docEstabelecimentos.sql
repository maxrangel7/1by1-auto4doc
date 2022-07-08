CREATE TABLE IF NOT EXISTS auto4doc.estabelecimentos_tab (
  cnpjcpf_est VARCHAR(14) NOT NULL,
  nome VARCHAR(45) NULL,
  dia DATE NULL,
  hora TIME NULL,
  PRIMARY KEY (cnpjcpf_est))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8
