ALTER TABLE `auto4doc`.`emp_estab_prest_tab` 
ADD COLUMN `id` VARCHAR(50) NOT NULL FIRST,
DROP PRIMARY KEY,
ADD PRIMARY KEY (`id`),
ADD INDEX `emp_estab_prest_emp_fk_idx` (`emp_id` ASC) INVISIBLE,
ADD UNIQUE INDEX `emp_estab_prest_uk_idx` (`emp_id` ASC, `estab_id` ASC, `prest_id` ASC) INVISIBLE;
ALTER TABLE `auto4doc`.`emp_estab_prest_tab` ALTER INDEX `emp_estab_prest_estab_fk_idx` INVISIBLE;