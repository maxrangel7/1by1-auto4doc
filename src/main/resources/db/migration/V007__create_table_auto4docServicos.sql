CREATE TABLE IF NOT EXISTS auto4doc.servicos (
  codigo_servico DOUBLE NOT NULL,
  descricao VARCHAR(45) NULL,
  PRIMARY KEY (codigo_servico))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8