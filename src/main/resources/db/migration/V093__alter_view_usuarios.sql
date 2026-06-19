CREATE OR REPLACE VIEW `empresa_usu_view` AS
SELECT DISTINCT
    `usu_emp`.`usu_id` AS `usu_id`,
    `usu_emp`.`emp_id` AS `emp_id`,
    `usu`.`id` AS `id`,
    `usu`.`email` AS `email`,
    `usu`.`nome` AS `nome`,
    `usu`.`senha` AS `senha`,
    `usu`.`perfil` AS `perfil`,
    `usu`.`ativo` AS `ativo`,
    `usu`.`notifica` AS `notifica`,
    `usu`.`deletado` AS `deletado`,
    `usu`.`criado_por` AS `criado_por`,
    `usu`.`criado_em` AS `criado_em`,
    `usu`.`modificado_por` AS `modificado_por`,
    `usu`.`modificado_em` AS `modificado_em`,
    `usu`.`externo` AS `externo`,
    `usu`.`empresa_usuario_externo` AS `empresa_usuario_externo`,
    `usu`.`termo_uso_aceito` AS `termo_uso_aceito`,
    `usu`.`dh_termo_uso_aceito` AS `dh_termo_uso_aceito`,
    `usu`.`primeiro_acesso` AS `primeiro_acesso`,
    `usu`.`foto_url` AS `foto_url`
FROM `usu_emp_est_tab` `usu_emp`
JOIN `usuario_tab` `usu`
    ON `usu_emp`.`usu_id` = `usu`.`id`;