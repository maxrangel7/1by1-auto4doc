-- -----------------------------------------------------
-- View `auto4doc`.`empresa_usu_view`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `auto4doc`.`empresa_usu_view`;
USE `auto4doc`;
CREATE  OR REPLACE VIEW `empresa_usu_view` AS
    SELECT DISTINCT
        usu_emp.usu_id, usu_emp.emp_id, usu.*
    FROM
        usu_emp_est_tab AS usu_emp,
        usuario_tab AS usu
    WHERE
        usu_emp.usu_id = usu.id;
