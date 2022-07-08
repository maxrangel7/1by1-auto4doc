CREATE TABLE IF NOT EXISTS auto4doc.empresa_prestador (
  cnpjcpf_emp VARCHAR(8) NOT NULL,
  cnpjcpf_pres VARCHAR(14) NOT NULL,
  PRIMARY KEY (cnpjcpf_emp, cnpjcpf_pres),
  INDEX prestador_idx (cnpjcpf_pres ASC) VISIBLE,
  CONSTRAINT emp_pres_emp
    FOREIGN KEY (cnpjcpf_emp)
    REFERENCES auto4doc.empresas_tab (cnpjcpf_emp)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
  CONSTRAINT emp_pres_prest
    FOREIGN KEY (cnpjcpf_pres)
    REFERENCES auto4doc.prestadores_tab (cnpjcpf_prest)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8