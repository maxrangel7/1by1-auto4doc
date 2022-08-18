ALTER TABLE `auto4doc`.`estabelecimento_tab`
ADD COLUMN `dia` VARCHAR(2) NULL AFTER `emp_id`,
ADD COLUMN `hora` VARCHAR(8) NULL AFTER `dia`;