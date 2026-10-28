-- NF-e: UF do estabelecimento (cUFAutor da Distribuição DFe).
-- O job de NF-e resolve o CNPJ completo (14) via estabelecimento_tab pelo emp_id e usa esta UF.
ALTER TABLE `estabelecimento_tab` ADD COLUMN `uf` VARCHAR(2) NULL;
