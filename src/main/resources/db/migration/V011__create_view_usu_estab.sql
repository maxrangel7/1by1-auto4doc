-- -----------------------------------------------------
-- Placeholder table for view `AUTO4DOC`.`USUARIO_ESTAB_VIEW`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `AUTO4DOC`.`USUARIO_ESTAB_VIEW` (`EMP_ID` INT, `EMP_NOME` INT, `EST_ID` INT, `EST_NOME` INT);

-- -----------------------------------------------------
-- View `AUTO4DOC`.`USUARIO_ESTAB_VIEW`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `AUTO4DOC`.`USUARIO_ESTAB_VIEW`;
USE `AUTO4DOC`;
CREATE  OR REPLACE VIEW `USUARIO_ESTAB_VIEW` AS
    SELECT
        A.USU_ID AS USU_ID, A.EMP_ID AS EMP_ID, B.NOME AS EMP_NOME, A.EST_ID AS EST_ID, C.NOME AS EST_NOME
    FROM
        USU_EMP_EST_TAB AS A
            INNER JOIN
        EMPRESA_TAB AS B ON A.EMP_ID = B.CPF_CNPJ
            RIGHT JOIN
        ESTABELECIMENTO_TAB AS C ON A.EST_ID = C.CPF_CNPJ;
;
