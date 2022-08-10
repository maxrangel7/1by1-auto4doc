-- -----------------------------------------------------
-- View `AUTO4DOC`.`USUARIO_EMP_VIEW`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `AUTO4DOC`.`USUARIO_EMP_VIEW`;
USE `AUTO4DOC`;
CREATE  OR REPLACE VIEW `USUARIO_EMP_VIEW` AS
SELECT ROW_NUMBER() OVER () AS ID,  EMP_USU.*
    FROM
        (SELECT DISTINCT
        (A.EMP_ID), B.NOME AS EMP_NOME, A.USU_ID AS USU_ID
    FROM
        USU_EMP_EST_TAB AS A
            INNER JOIN
        EMPRESA_TAB AS B ON A.EMP_ID = B.CPF_CNPJ) EMP_USU;