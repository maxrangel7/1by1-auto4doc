CREATE TABLE IF NOT EXISTS auto4doc.usuarios_permissoes(
  id INT NOT NULL AUTO_INCREMENT,
  id_usuario int NOT NULL,
  id_permissao int NOT NULL,
  PRIMARY KEY (id),
  INDEX usuario_idx (id ASC) VISIBLE,
  INDEX permissao_idx (id ASC) VISIBLE,
  CONSTRAINT usuario
    FOREIGN KEY (id_usuario)
    REFERENCES auto4doc.usuarios_tab (id)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
  CONSTRAINT permissao
    FOREIGN KEY (id_permissao)
    REFERENCES auto4doc.permissoes_tab (id_permissao)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8