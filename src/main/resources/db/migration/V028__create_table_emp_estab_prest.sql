-- -----------------------------------------------------
-- table `auto4doc`.`emp_estab_prest_tab`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `auto4doc`.`emp_estab_prest_tab` (
  `emp_id` VARCHAR(8) NOT NULL,
  `estab_id` VARCHAR(14) NOT NULL,
  `prest_id` VARCHAR(14) NOT NULL,
  `upload_bloqueado` TINYINT NULL DEFAULT 0,
  PRIMARY KEY (`emp_id`, `estab_id`, `prest_id`),
  INDEX `emp_estab_prest_estab_fk_idx` (`estab_id` ASC) VISIBLE,
  INDEX `emp_estab_prest_prest_fk_idx` (`prest_id` ASC) VISIBLE,
  CONSTRAINT `emp_estab_prest_emp_fk`
    FOREIGN KEY (`emp_id`)
    REFERENCES `auto4doc`.`empresa_tab` (`cpf_cnpj`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
  CONSTRAINT `emp_estab_prest_estab_fk`
    FOREIGN KEY (`estab_id`)
    REFERENCES `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
  CONSTRAINT `emp_estab_prest_prest_fk`
    FOREIGN KEY (`prest_id`)
    REFERENCES `auto4doc`.`prestador_tab` (`cpf_cnpj`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB