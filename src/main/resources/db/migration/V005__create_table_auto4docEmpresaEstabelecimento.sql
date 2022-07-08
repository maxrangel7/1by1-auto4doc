CREATE TABLE IF NOT EXISTS auto4doc.empresa_Estabelecimento (
  cnpjcpf_emp VARCHAR(8) NOT NULL,
  cnpjcpf_est VARCHAR(14) NOT NULL,
  PRIMARY KEY (cnpjcpf_emp, cnpjcpf_est),
  INDEX estabelecimento_idx (cnpjcpf_est ASC) VISIBLE,
  CONSTRAINT emp_est_emp
    FOREIGN KEY (cnpjcpf_emp)
    REFERENCES auto4doc.empresas_tab (cnpjcpf_emp)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
  CONSTRAINT emp_est_est
    FOREIGN KEY (cnpjcpf_est)
    REFERENCES auto4doc.estabelecimentos_tab (cnpjcpf_est)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8