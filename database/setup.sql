-- Выполнить от имени postgres в служебной БД postgres.
-- CREATE DATABASE выполняется отдельно, без транзакции.
CREATE USER drycleaning WITH PASSWORD 'drycleaning';
CREATE DATABASE drycleaning OWNER drycleaning;
-- Таблицы users, services, orders создаёт Hibernate при первом запуске.
