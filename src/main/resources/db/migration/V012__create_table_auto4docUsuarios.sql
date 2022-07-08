CREATE TABLE IF NOT EXISTS auto4doc.usuarios_tab (
  id INT NOT NULL AUTO_INCREMENT,
  nome VARCHAR(45) NULL,
  email VARCHAR(45) NULL,
  senha VARCHAR(255) NULL,
  
  cnpjcpf_emp VARCHAR(8) NULL,
  PRIMARY KEY (id),
  INDEX empresa_idx (cnpjcpf_emp ASC) VISIBLE,
  CONSTRAINT empresa
    FOREIGN KEY (cnpjcpf_emp)
    REFERENCES auto4doc.Empresas (cnpjcpf_emp)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8