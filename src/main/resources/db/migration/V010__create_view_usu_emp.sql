-- -----------------------------------------------------
-- placeholder table for view `auto4doc`.`usuario_emp_view`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`usuario_emp_view` (`emp_id` int, `emp_nome` int);

-- -----------------------------------------------------
-- view `auto4doc`.`usuario_emp_view`
-- -----------------------------------------------------
drop table if exists `auto4doc`.`usuario_emp_view`;
use `auto4doc`;
create  or replace view `usuario_emp_view` as
    select distinct
        (a.emp_id), b.nome as emp_nome, a.usu_id as usu_id
    from
        usu_emp_est_tab as a
            inner join
        empresa_tab as b on a.emp_id = b.cpf_cnpj;
