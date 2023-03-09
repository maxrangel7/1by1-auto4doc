ALTER TABLE `auto4doc`.`usuario_permissao_tab`
DROP FOREIGN KEY `usuario_permissao_tab_usuario_fk`;
ALTER TABLE `auto4doc`.`usuario_permissao_tab`
ADD CONSTRAINT `usuario_permissao_tab_usuario_fk`
  FOREIGN KEY (`usuario_id`)
  REFERENCES `auto4doc`.`usuario_tab` (`id`)
  ON DELETE CASCADE;


ALTER TABLE `auto4doc`.`refresh_token`
DROP FOREIGN KEY `refresh_token_tab_usuario_fk`;
ALTER TABLE `auto4doc`.`refresh_token`
ADD CONSTRAINT `refresh_token_tab_usuario_fk`
  FOREIGN KEY (`usuario_id`)
  REFERENCES `auto4doc`.`usuario_tab` (`id`)
  ON DELETE CASCADE;


ALTER TABLE `auto4doc`.`usu_emp_est_tab`
DROP FOREIGN KEY `usu_emp_est_usu_fk`;
ALTER TABLE `auto4doc`.`usu_emp_est_tab`
ADD CONSTRAINT `usu_emp_est_usu_fk`
  FOREIGN KEY (`usu_id`)
  REFERENCES `auto4doc`.`usuario_tab` (`id`)
  ON DELETE CASCADE;
