CREATE TABLE IF NOT EXISTS auto4doc.usuarios_tab (
  id INT NOT NULL AUTO_INCREMENT,
  email VARCHAR(45) NULL,
  nome VARCHAR(45) NULL,
  senha VARCHAR(255) NULL,
  ativo VARCHAR(1) NULL,
  notifica_email VARCHAR(1) NULL,
  created_by VARCHAR(45) NULL,
  created_date DATETIME NULL,
  modified_by VARCHAR(45) NULL,
  modified_date DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE INDEX email_UNIQUE (email ASC) VISIBLE)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8