-- -----------------------------------------------------
-- placeholder table for view `auto4doc`.`usuario_estab_view`
-- -----------------------------------------------------
create table if not exists `auto4doc`.`usuario_estab_view` (`emp_id` int, `emp_nome` int, `est_id` int, `est_nome` int);

-- -----------------------------------------------------
-- view `auto4doc`.`usuario_estab_view`
-- -----------------------------------------------------
drop table if exists `auto4doc`.`usuario_estab_view`;
use `auto4doc`;
create  or replace view `usuario_estab_view` as
    select
        a.usu_id as usu_id, a.emp_id as emp_id, b.nome as emp_nome, a.est_id as est_id, c.nome as est_nome
    from
        usu_emp_est_tab as a
            inner join
        empresa_tab as b on a.emp_id = b.cpf_cnpj
            right join
        estabelecimento_tab as c on a.est_id = c.cpf_cnpj;
;
