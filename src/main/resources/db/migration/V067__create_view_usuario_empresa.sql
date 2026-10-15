-- -----------------------------------------------------
-- View `AUTO4DOC`.`usuario_empresa_view`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `auto4doc`.`usuario_empresa_view`;
USE `auto4doc`;
CREATE OR REPLACE VIEW `usuario_empresa_view` AS
SELECT
        row_number() OVER ()  AS `rownum`,
        `usu_emp`.`emp_id` AS `empresa`,
        -- `usu_emp`.`usu_id` AS `usu_id`,
        `usu`.`id` AS `id`,
        `usu`.`email` AS `email`,
        `usu`.`nome` AS `nome`,
        `usu`.`perfil` AS `perfil`,
        `usu`.`ativo` AS `ativo`,
        `usu`.`notifica` AS `notifica`
    FROM
        (`usu_emp_est_tab` `usu_emp`
        JOIN `usuario_tab` `usu`)
    WHERE
        (`usu_emp`.`usu_id` = `usu`.`id`)
    GROUP BY `usu_emp`.`emp_id`, `usu_emp`.`usu_id`;
