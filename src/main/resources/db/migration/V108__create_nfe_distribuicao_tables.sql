-- NF-e: tabelas da distribuição DF-e (busca no mesmo molde da NFS-e)

CREATE TABLE IF NOT EXISTS `nfe_tab` (
  `id` VARCHAR(36) NOT NULL,
  `uf` VARCHAR(2) NULL,
  `modelo` VARCHAR(2) NULL,
  `serie` VARCHAR(3) NULL,
  `numero` VARCHAR(9) NULL,
  `dh_emissao` DATETIME NULL,
  `tipo_emissao` VARCHAR(1) NULL,
  `finalidade` VARCHAR(1) NULL,
  `emitente` VARCHAR(14) NULL,
  `emitente_nome` VARCHAR(120) NULL,
  `destinatario` VARCHAR(14) NULL,
  `vlr_total` DECIMAL(13,2) NULL,
  `dh_recepcao` DATETIME NULL,
  `situacao` VARCHAR(3) NULL,
  `status` VARCHAR(30) NULL,
  `manifestacao` VARCHAR(40) NULL,
  `chave_nfe` VARCHAR(44) NOT NULL,
  `caminho_xml` VARCHAR(255) NULL,
  `caminho_pdf` VARCHAR(255) NULL,
  `protocolo_autorizacao_numero` VARCHAR(15) NULL,
  `protocolo_autorizacao_dh_recbto` DATETIME NULL,
  `protocolo_cancelamento_numero` VARCHAR(15) NULL,
  `protocolo_cancelamento_dh_recbto` DATETIME NULL,
  `indicador_integrado` VARCHAR(1) NULL,
  `observacao` VARCHAR(255) NULL,
  `nsu` VARCHAR(15) NULL,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_nfe_chave` (`chave_nfe` ASC),
  INDEX `idx_nfe_destinatario` (`destinatario` ASC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `nfe_evento_tab` (
  `id` VARCHAR(36) NOT NULL,
  `chave_nfe` VARCHAR(44) NOT NULL,
  `tipo_evento` VARCHAR(6) NULL,
  `descricao_evento` VARCHAR(120) NULL,
  `protocolo` VARCHAR(20) NULL,
  `dh_evento` DATETIME NULL,
  `caminho_xml` VARCHAR(255) NULL,
  `nsu` VARCHAR(15) NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_nfe_evento_chave` (`chave_nfe` ASC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `nfe_nsu_controle` (
  `empresa_id` VARCHAR(14) NOT NULL,
  `uf` VARCHAR(2) NULL,
  `ult_nsu` VARCHAR(15) NULL DEFAULT '000000000000000',
  `max_nsu` VARCHAR(15) NULL,
  `dh_ultima_consulta` DATETIME NULL,
  `ativo` VARCHAR(1) NULL DEFAULT 'S',
  PRIMARY KEY (`empresa_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
