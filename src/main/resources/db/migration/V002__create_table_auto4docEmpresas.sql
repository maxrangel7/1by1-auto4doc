CREATE TABLE IF NOT EXISTS auto4doc.empresas_tab (
  cnpjcpf_emp VARCHAR(8) NOT NULL,
  nome VARCHAR(45) NULL,
  PRIMARY KEY (cnpjcpf_emp))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8