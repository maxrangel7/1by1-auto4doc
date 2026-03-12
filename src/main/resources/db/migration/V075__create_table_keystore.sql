-- -----------------------------------------------------
-- Table `auto4doc`.`keystore_tab`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `auto4doc`.`keystore_tab` (
  `emp_id` VARCHAR(14) NOT NULL,
  `nome_arquivo` VARCHAR(45) NOT NULL,
  `senha` VARCHAR(45) NOT NULL,
  `caminho` VARCHAR(45) NOT NULL,
  `dh_ultima_atualizacao` DATETIME NULL,
  `dias_aviso` INT NOT NULL,
  `emails_notificacao` VARCHAR(200) NOT NULL,
  PRIMARY KEY (`emp_id`),
  INDEX `cert_empresa_fk_idx` (`emp_id` ASC) VISIBLE,
  CONSTRAINT `cert_empresa_fk`
    FOREIGN KEY (`emp_id`)
    REFERENCES `auto4doc`.`empresa_tab` (`cpf_cnpj`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB;
