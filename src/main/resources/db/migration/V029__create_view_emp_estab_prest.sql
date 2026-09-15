-- -----------------------------------------------------
-- View `rec4doc`.`emp_estab_prest_view`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `rec4doc`.`emp_estab_prest_view`;
USE `rec4doc`;
CREATE  OR REPLACE VIEW `emp_estab_prest_view` AS
SELECT ROW_NUMBER() OVER () AS rownum, a.prest_id AS id, b.nome as nome, a.upload_bloqueado AS uploadbloqueado, a.emp_id AS empresa, a.estab_id AS estabelecimento
    FROM
        rec4doc.emp_estab_prest_tab AS a,
        rec4doc.prestador_tab AS b
    WHERE
        a.prest_id = b.cpf_cnpj