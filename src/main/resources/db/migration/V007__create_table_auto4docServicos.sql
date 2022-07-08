CREATE TABLE IF NOT EXISTS auto4doc.servicos_tab (
  codigo_servico VARCHAR(5) NOT NULL,
  descricao VARCHAR(45) NULL,
  PRIMARY KEY (codigo_servico))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8