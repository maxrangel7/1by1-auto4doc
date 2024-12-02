-- -----------------------------------------------------
-- table `auto4doc`.`nfse_carta_correcao_tab`
-- -----------------------------------------------------
CREATE TABLE `auto4doc`.`nfse_carta_correcao_tab` (
  `nfse_id` INT NOT NULL,
  `sequencia` INT NOT NULL,
  `dh_correcao` DATE NOT NULL,
  `dh_recepcao` DATE NOT NULL,
  `caminho_pdf` VARCHAR(255) NOT NULL,
  PRIMARY KEY (`nfse_id`, `sequencia`));