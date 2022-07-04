ALTER TABLE auto4doc.usuarios
  DROP FOREIGN KEY empresa,
  DROP COLUMN cnpjcpf_emp,
  CHANGE COLUMN email email VARCHAR(45) NOT NULL,
  CHANGE COLUMN nome nome VARCHAR(45) NULL AFTER email,
  ADD cnpjcpf_est VARCHAR(14) NULL,
  ADD ativo VARCHAR(1),
  ADD notifica_email VARCHAR(1),
  ADD created_by VARCHAR(45) NULL,
  ADD created_date DATETIME NULL,
  ADD modified_by VARCHAR(45) NULL,
  ADD modified_date DATETIME NULL,
  ADD UNIQUE INDEX email_UNIQUE (email ASC) VISIBLE,
  ADD INDEX estabelecimento_idx (cnpjcpf_est ASC) VISIBLE,
  ADD CONSTRAINT user_est
      FOREIGN KEY (cnpjcpf_est)
      REFERENCES auto4doc.estabelecimentos (cnpjcpf_est)
      ON DELETE NO ACTION
      ON UPDATE NO ACTION;
